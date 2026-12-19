package com.WOA.Oasis.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;

import com.WOA.Oasis.Player;
import com.WOA.Oasis.collect.AcquisitionRecord;
import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.DisplayLayout;
import com.WOA.Oasis.collect.PhotoRecord;
import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.GameClock;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.MoveAbilities;
import com.WOA.Oasis.island.World;
import com.WOA.Oasis.tools.ExplorationState;
import com.WOA.Oasis.tools.ToolBelt;
import com.WOA.Oasis.tools.ToolType;
import com.WOA.Oasis.transport.HandCart;

import java.util.ArrayList;
import java.util.List;

/**
 * collectathon 存档：单个 JSON 文件 ~/.oasis/collectathon-save.json（Gdx.files.external）。
 *
 * 与旧农场存档 ~/.oasis/save.json 完全独立：不读、不写、不删它。
 * 沿用旧 SaveManager 的做法：带 version；先写 .tmp 再覆盖，避免写一半崩溃；
 * 解析失败或版本过高时把原文件备份为 .bad 并按新开局处理。
 */
public final class SaveManager {

    /**
     * 存档格式版本。改格式时 +1，并在 load() 里补旧版本迁移。
     * v2（批2）：AcquisitionRecord 增加 order（获得序号）。v1 存档没有 order（读成 0），load 时按顺序补。
     * v3（批3）：area（所在场景）、headlampOn、photoLog（照片 + 拍摄时间）、dugSites（已挖埋藏点）、flags（世界旗标）。
     * v1/v2 存档：area 缺省为 ISLAND，照片只有 id（时间记为未知），没有挖过的点与旗标。
     * v4（批4）：手推车 cartArea/cartX/cartY/cartHitched/cartLoad；area 可为 VAULT。
     * v1–v3 存档：推车放回房子旁（空车、未挂）；批3 已挖过的埋藏点因为新加了收藏品会重新有信号（ToolSystem#isExhausted）。
     * v5（批5）：收藏室展示布局（display：展位 id → 收藏品 id，展位目录见 DisplaySlots）；area 可为 HOUSE。
     * v1–v4 存档：没有有效展示布局（v1 批0 骨架的 "pedestal_1" 之类展位 id 在新目录里不存在，读档时丢弃）。
     * 读档校验：展位不存在、没拥有、类型不匹配（大件上了小展位）、展位重复、同一件摆两处的条目一律丢弃。
     */
    public static final int VERSION = 5;
    public static final String PATH = ".oasis/collectathon-save.json";

    private SaveManager() {}

    private static FileHandle file() { return Gdx.files.external(PATH); }

    private static Json newJson() {
        Json json = new Json(JsonWriter.OutputType.json);
        json.setUsePrototypes(false);   // 默认值字段也写出，文件自描述
        json.setIgnoreUnknownFields(true);
        return json;
    }

    public static boolean exists() {
        return file().exists();
    }

    /** @return 是否写入成功 */
    public static boolean save(Player player, AreaId area, GameClock clock, ToolBelt tools, CollectionState collection,
                               ExplorationState exploration, HandCart cart) {
        try {
            SaveData d = new SaveData();
            d.version = VERSION;
            d.area = (area == null ? AreaId.ISLAND : area).name();
            d.playerX = player.getX();
            d.playerY = player.getY();
            d.day = clock.getDay();
            d.timeOfDay = clock.getTimeOfDay();

            captureProgress(d, tools, collection, exploration);
            captureCart(d, cart);

            String text = toJson(d);
            FileHandle tmp = Gdx.files.external(PATH + ".tmp");
            tmp.writeString(text, false, "UTF-8");
            tmp.moveTo(file());
            return true;
        } catch (Exception e) {
            Gdx.app.error("Save", "save failed", e);
            return false;
        }
    }

    /**
     * 读档并写入各系统。先完整解析 + 校验版本，通过后才开始改状态。
     * @return 所在场景；失败返回 null（原文件备份为 collectathon-save.json.bad，调用方按新开局处理）。
     */
    public static AreaId load(Player player, World world, GameClock clock, ToolBelt tools, CollectionState collection,
                              ExplorationState exploration, HandCart cart) {
        SaveData d;
        try {
            d = fromJson(file().readString("UTF-8"));
        } catch (Exception e) {
            Gdx.app.error("Save", "load failed, backing up", e);
            backupBad();
            return null;
        }

        try {
            AreaId area = areaOf(d);
            player.setPosition(d.playerX, d.playerY, world.map(area));
            clock.restore(d.day, d.timeOfDay);
            applyProgress(d, tools, collection, exploration);
            applyCart(d, cart, world, collection, area);
            return area;
        } catch (Exception e) {
            Gdx.app.error("Save", "apply failed", e);
            backupBad();
            return null;
        }
    }

    // ---- 与 libGDX 文件系统/玩家无关的纯数据部分（headless 测试直接调用）----

    /** 存档里的场景；v1/v2（没有该字段）或未知名字 → ISLAND */
    static AreaId areaOf(SaveData d) {
        AreaId a = AreaId.byName(d.area);
        return a == null ? AreaId.ISLAND : a;
    }

    /** 道具 + 收藏 + 照片 + 探索进度 → 存档数据 */
    static void captureProgress(SaveData d, ToolBelt tools, CollectionState collection, ExplorationState exploration) {
        List<String> toolNames = new ArrayList<>();
        for (ToolType t : tools.getOwned()) toolNames.add(t.name());
        d.tools = toolNames.toArray(new String[0]);
        d.selectedTool = tools.getSelected() == null ? null : tools.getSelected().name();
        d.headlampOn = tools.isHeadlampOn();
        captureCollection(d, collection);
        d.dugSites = exploration.getDug().toArray(new String[0]);
        d.flags = exploration.getFlags().toArray(new String[0]);
    }

    /** 清空并按存档重建道具 / 收藏 / 照片 / 探索进度。未知道具名、未知埋藏点 id 照样保留或忽略，不报错。 */
    static void applyProgress(SaveData d, ToolBelt tools, CollectionState collection, ExplorationState exploration) {
        tools.clear();
        if (d.tools != null) {
            for (String name : d.tools) tools.grant(ToolType.byName(name));
        }
        tools.select(ToolType.byName(d.selectedTool));
        tools.setHeadlampOn(d.headlampOn);

        applyCollection(d, collection);

        exploration.clear();
        if (d.dugSites != null) for (String id : d.dugSites) exploration.markDug(id);
        if (d.flags != null) for (String f : d.flags) exploration.setFlag(f);
    }

    static void captureCart(SaveData d, HandCart cart) {
        d.cartArea = cart.getArea().name();
        d.cartX = cart.getX();
        d.cartY = cart.getY();
        d.cartHitched = cart.isHitched();
        d.cartLoad = cart.getLoad();
    }

    /**
     * 按存档恢复推车，并做校验：
     * - v1–v3（没有 cartArea）→ 放回房子旁（空车、未挂）；
     * - 车上的东西不是大型收藏品或已经入藏 → 卸空；
     * - 挂着 → 放在玩家所在场景（读档后 GameScreen 会把它拉到玩家身后）；
     * - 没挂、但停在推车进不去的场景（洞穴/沉船）或推车不能停的格 → 放回房子旁（货保留）。
     */
    static void applyCart(SaveData d, HandCart cart, World world, CollectionState collection, AreaId playerArea) {
        cart.reset(world.island().marker("cart_home"));
        AreaId a = AreaId.byName(d.cartArea);
        if (a == null) return;
        String load = d.cartLoad;
        CollectibleDef def = CollectibleCatalog.get(load);
        if (def == null || !def.large || collection.isOwned(load)) load = null;
        boolean hitched = d.cartHitched;
        if (hitched) a = playerArea;
        IslandMap m = world.map(a);
        boolean okArea = a == AreaId.ISLAND || a == AreaId.VAULT;
        boolean okTile = m != null && m.isWalkable(IslandMap.toTile(d.cartX), IslandMap.toTile(d.cartY), MoveAbilities.NONE.withCart());
        if (!okArea || (!hitched && !okTile)) {
            cart.restore(AreaId.ISLAND, cart.getX(), cart.getY(), false, load);   // 停放点 + 保留货物
            return;
        }
        cart.restore(a, d.cartX, d.cartY, hitched, load);
    }

    static void captureCollection(SaveData d, CollectionState collection) {
        d.collectibles = collection.getRecords().toArray(new AcquisitionRecord[0]);
        d.photos = collection.getPhotos().toArray(new String[0]);
        d.photoLog = collection.getPhotoRecords().toArray(new PhotoRecord[0]);
        d.display = collection.getDisplay().toPlacements().toArray(new DisplayLayout.Placement[0]);
    }

    /**
     * 清空并按存档重建收藏状态。v1 → v2：order 缺省为 0，由 add() 按读入顺序补；目录里没有的 id 丢弃。
     * 照片：有 photoLog（v3）就用它；否则从 photos（v1/v2，只有 id）迁移，拍摄时间记为未知。
     */
    static void applyCollection(SaveData d, CollectionState collection) {
        collection.clear();
        if (d.collectibles != null) {
            for (AcquisitionRecord r : d.collectibles) {
                if (!collection.add(r) && Gdx.app != null) {
                    Gdx.app.log("Save", "skipped collectible record: " + (r == null ? "null" : r.collectibleId));
                }
            }
        }
        if (d.photoLog != null) {
            for (PhotoRecord p : d.photoLog) collection.addPhoto(p);
        }
        if (d.photos != null) {
            for (String p : d.photos) collection.addPhoto(p);   // v3 下都已在 photoLog 里，addPhoto 去重
        }
        if (d.display != null) {
            for (DisplayLayout.Placement p : d.display) {
                if (p == null) continue;
                // 统一走 DisplayLayout 的校验：展位存在、已拥有、类型匹配、不重复占用
                DisplayLayout.Result res = collection.getDisplay().tryPlace(p.slotId, p.collectibleId, collection::isOwned);
                if (res != DisplayLayout.Result.OK && Gdx.app != null) {
                    Gdx.app.log("Save", "dropped display entry " + p.slotId + " -> " + p.collectibleId + ": " + res);
                }
            }
        }
    }

    static String toJson(SaveData d) {
        Json json = newJson();
        return json.prettyPrint(json.toJson(d, SaveData.class));
    }

    /** 解析并校验版本；失败抛异常 */
    static SaveData fromJson(String text) {
        SaveData d = newJson().fromJson(SaveData.class, text);
        if (d == null) throw new IllegalStateException("empty save");
        if (d.version < 1 || d.version > VERSION) {
            throw new IllegalStateException("unsupported save version " + d.version);
        }
        return d;
    }

    private static void backupBad() {
        try {
            FileHandle f = file();
            if (f.exists()) f.copyTo(Gdx.files.external(PATH + ".bad"));
        } catch (Exception ignored) { }
    }
}
