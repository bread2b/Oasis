package com.WOA.Oasis;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;

import com.WOA.Oasis.Economy.CurrencyType;
import com.WOA.Oasis.Economy.DailyOrders;
import com.WOA.Oasis.Inventory.Bag;
import com.WOA.Oasis.Inventory.Item;
import com.WOA.Oasis.Inventory.ItemRegistry;
import com.WOA.Oasis.Inventory.ItemStack;
import com.WOA.Oasis.Quest.QuestManager;
import com.WOA.Oasis.World.Crop.CornCrop;
import com.WOA.Oasis.World.Crop.Crop;
import com.WOA.Oasis.World.Crop.CropManager;
import com.WOA.Oasis.World.Crop.CropType;
import com.WOA.Oasis.World.Crop.WheatCrop;
import com.WOA.Oasis.World.Drop.WorldDropManager;
import com.WOA.Oasis.World.Tree.TreeBase;
import com.WOA.Oasis.World.WorldManager;

/**
 * 本地存档：单个 JSON 文本文件（libGDX Json），位置 = 用户目录下 ~/.oasis/save.json
 * （Gdx.files.external，不依赖工作目录，也不会混进 assets）。
 *
 * 只存「数据」：物品只存 id，作物只存类型名，树只存坐标 + 状态；贴图等运行时资源一律不进存档，
 * 读档时按 ItemRegistry.byId / CropType 重新构造。
 * 格式带 version；高于当前版本的存档拒绝读取（并备份），避免旧程序误读新格式。
 */
public final class SaveManager {

    /** 存档格式版本。改格式时 +1，并在 load() 里补旧版本迁移。 */
    public static final int VERSION = 1;
    private static final String PATH = ".oasis/save.json";

    private SaveManager() {}

    // ===== 存档数据结构（public 字段 + 无参构造，供 libGDX Json 反射）=====
    public static class SlotData { public String id; public int amount; }
    public static class CropData { public String type; public float x, y; public int stage; public float timer; public boolean watered; }
    public static class TreeData { public float x, y; public String state; public int hp; public float timer; }

    public static class SaveData {
        public int version;
        // 玩家
        public int gold, totalEarnedGold, stamina, playerX, playerY;
        public int selectedSlot;
        public SlotData[] bag;             // 长度 = Bag.TOTAL_SLOTS；空格为 id=null
        // 时间 / 经济
        public int day;
        public float dayTimer;
        public String[] priceIds;          // 当天价格倍数：priceIds[i] ↔ priceMults[i]
        public float[] priceMults;
        public String orderItem;
        public int orderAmount, orderUnitPrice;
        // 世界
        public CropData[] crops;
        public TreeData[] trees;
        // 任务
        public int tutorialStep, chopHits, goalIndex;
    }

    private static FileHandle file() { return Gdx.files.external(PATH); }

    private static Json newJson() {
        Json json = new Json(JsonWriter.OutputType.json);
        json.setUsePrototypes(false);   // 默认值字段也写出，文件自描述
        return json;
    }

    public static boolean exists() {
        return file().exists();
    }

    /** 删除存档（新开局用） */
    public static void delete() {
        try {
            if (file().exists()) file().delete();
        } catch (Exception e) {
            Gdx.app.error("Save", "delete failed", e);
        }
    }

    // =====================================================
    // 存档
    // =====================================================
    /** @return 是否写入成功 */
    public static boolean save(Player player, WorldManager world, DailyOrders orders, QuestManager quests) {
        try {
            SaveData d = new SaveData();
            d.version = VERSION;

            d.gold = player.Getwallet().get(CurrencyType.GOLD);
            d.totalEarnedGold = player.Getwallet().getTotalEarnedGold();
            d.stamina = player.getStamina().getCurrent();
            d.playerX = player.getX();
            d.playerY = player.getY();

            Bag bag = player.Getbag();
            d.selectedSlot = bag.getSelectedHotbarIndex();
            d.bag = new SlotData[Bag.TOTAL_SLOTS];
            for (int i = 0; i < Bag.TOTAL_SLOTS; i++) {
                SlotData s = new SlotData();
                ItemStack st = bag.get(i);
                if (st != null && !st.Isempty()) {
                    s.id = st.Item.Id;
                    s.amount = st.Amount;
                }
                d.bag[i] = s;
            }

            d.day = orders.getDay();
            d.dayTimer = orders.getDayTimer();
            var mults = orders.getMarket().getMultipliers();
            d.priceIds = new String[mults.size()];
            d.priceMults = new float[mults.size()];
            int pi = 0;
            for (var en : mults.entrySet()) {
                d.priceIds[pi] = en.getKey().Id;
                d.priceMults[pi] = en.getValue();
                pi++;
            }
            d.orderItem = orders.getOrderItem() == null ? null : orders.getOrderItem().Id;
            d.orderAmount = orders.getOrderAmount();
            d.orderUnitPrice = orders.getOrderUnitPrice();

            var crops = world.getCropManager().getCrops();
            d.crops = new CropData[crops.size];
            for (int i = 0; i < crops.size; i++) {
                Crop c = crops.get(i);
                CropData cd = new CropData();
                cd.type = c.getType().name();
                cd.x = c.getX();
                cd.y = c.getY();
                cd.stage = c.getStage();
                cd.timer = c.getTimer();
                cd.watered = c.isWatered();
                d.crops[i] = cd;
            }

            var trees = world.getTrees();
            d.trees = new TreeData[trees.size];
            for (int i = 0; i < trees.size; i++) {
                TreeBase t = trees.get(i);
                TreeData td = new TreeData();
                td.x = t.getX();
                td.y = t.getY();
                td.state = t.getState().name();
                td.hp = t.getHp();
                td.timer = t.getRegrowTimer();
                d.trees[i] = td;
            }

            d.tutorialStep = quests.getStep();
            d.chopHits = quests.getChopHits();
            d.goalIndex = quests.getGoalIndex();

            // 先写临时文件再覆盖，避免写到一半崩溃留下半截存档
            String text = newJson().prettyPrint(newJson().toJson(d, SaveData.class));
            FileHandle tmp = Gdx.files.external(PATH + ".tmp");
            tmp.writeString(text, false, "UTF-8");
            tmp.moveTo(file());
            return true;
        } catch (Exception e) {
            Gdx.app.error("Save", "save failed", e);
            return false;
        }
    }

    // =====================================================
    // 读档
    // =====================================================
    /**
     * 读档并写入各系统。先完整解析 + 校验版本，通过后才开始改状态。
     * @return 是否成功；失败时存档文件被备份为 save.json.bad，调用方按新开局处理。
     */
    public static boolean load(Player player, WorldManager world, DailyOrders orders, QuestManager quests) {
        SaveData d;
        try {
            d = newJson().fromJson(SaveData.class, file().readString("UTF-8"));
            if (d == null || d.bag == null) throw new IllegalStateException("empty save");
            if (d.version < 1 || d.version > VERSION) {
                throw new IllegalStateException("unsupported save version " + d.version);
            }
        } catch (Exception e) {
            Gdx.app.error("Save", "load failed, backing up", e);
            backupBad();
            return false;
        }

        try {
            // 世界里的临时掉落物不进存档，读档时清掉
            WorldDropManager.getInstance().clear();

            player.Getwallet().set(CurrencyType.GOLD, d.gold);
            player.Getwallet().setTotalEarnedGold(d.totalEarnedGold);
            player.getStamina().setCurrent(d.stamina);
            player.setPosition(d.playerX, d.playerY);

            Bag bag = player.Getbag();
            bag.clearAll();
            for (int i = 0; i < d.bag.length && i < Bag.TOTAL_SLOTS; i++) {
                SlotData s = d.bag[i];
                Item item = s == null ? null : ItemRegistry.byId(s.id);
                if (item != null && s.amount > 0) {
                    bag.get(i).Set(item, Math.min(s.amount, item.Maxstack));
                }
            }
            bag.Selecthotbar(d.selectedSlot);

            if (d.priceIds != null && d.priceMults != null) {
                for (int i = 0; i < d.priceIds.length && i < d.priceMults.length; i++) {
                    Item item = ItemRegistry.byId(d.priceIds[i]);
                    if (item != null) orders.getMarket().setMultiplier(item, d.priceMults[i]);
                }
            }
            orders.restore(d.day, d.dayTimer, ItemRegistry.byId(d.orderItem), d.orderAmount, d.orderUnitPrice);

            CropManager cm = world.getCropManager();
            cm.getCrops().clear();
            if (d.crops != null) {
                for (CropData cd : d.crops) {
                    if (cd == null || cd.type == null) continue;
                    CropType type;
                    try { type = CropType.valueOf(cd.type); } catch (IllegalArgumentException ex) { continue; }
                    Crop c = switch (type) {
                        case CORN -> new CornCrop(cd.x, cd.y, 0);
                        case WHEAT -> new WheatCrop(cd.x, cd.y, 0);
                    };
                    c.restoreState(cd.stage, cd.timer, cd.watered);
                    cm.addCrop(c);
                }
            }

            // 树由地图决定位置；按坐标匹配后还原状态（地图里没有的坐标忽略）
            if (d.trees != null) {
                for (TreeData td : d.trees) {
                    if (td == null || td.state == null) continue;
                    TreeBase.State st;
                    try { st = TreeBase.State.valueOf(td.state); } catch (IllegalArgumentException ex) { continue; }
                    for (TreeBase t : world.getTrees()) {
                        if (Math.abs(t.getX() - td.x) < 0.5f && Math.abs(t.getY() - td.y) < 0.5f) {
                            t.restore(st, td.hp, td.timer);
                            break;
                        }
                    }
                }
            }

            quests.restore(d.tutorialStep, d.chopHits, d.goalIndex);
            return true;
        } catch (Exception e) {
            Gdx.app.error("Save", "apply failed", e);
            backupBad();
            return false;
        }
    }

    private static void backupBad() {
        try {
            FileHandle f = file();
            if (f.exists()) f.copyTo(Gdx.files.external(PATH + ".bad"));
        } catch (Exception ignored) { }
    }
}
