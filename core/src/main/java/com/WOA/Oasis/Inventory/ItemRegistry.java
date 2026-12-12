package com.WOA.Oasis.Inventory;

import java.util.HashMap;
import java.util.Map;

import com.WOA.Oasis.Inventory.Items.Wooditem;
import com.WOA.Oasis.Inventory.Items.crops.BananaItem;
import com.WOA.Oasis.Inventory.Items.crops.Coconutitem;
import com.WOA.Oasis.Inventory.Items.crops.CornItem;
import com.WOA.Oasis.Inventory.Items.crops.Mangoitem;
import com.WOA.Oasis.Inventory.Items.crops.WheatItem;
import com.WOA.Oasis.Inventory.Items.tool.Axeitem;
import com.WOA.Oasis.Inventory.Items.tool.Pickitem;
import com.WOA.Oasis.Inventory.Items.seed.CornSeed;
import com.WOA.Oasis.Inventory.Items.seed.WheatSeed;

public final class ItemRegistry {

    // ===== 资源 =====
    public static final Item Mango    = new Mangoitem();
    public static final Item Banana   = new BananaItem();
    public static final Item Coconut  = new Coconutitem();
    public static final Item Wood     = new Wooditem();
    public static final Item Corn    = new CornItem();
    public static final Item Wheat   = new WheatItem();


    // ===== 种子 =====
    public static final Item CornSeed = new CornSeed();
    public static final Item WheatSeed = new WheatSeed();

    // ===== 工具 =====
    public static final Item Axe = new Axeitem();
    public static final Item Pick = new Pickitem();

    /** 全部物品，同时也是「整理背包」的排序顺序：工具 → 种子 → 作物/水果 → 材料 */
    public static final Item[] ALL = {
        Axe, Pick, WheatSeed, CornSeed, Wheat, Corn, Banana, Mango, Coconut, Wood
    };

    // id → {显示名, 用途}（存档只存 id，读档时按 id 还原；这里的文案不进存档）
    private static final Map<String, String[]> INFO = new HashMap<>();
    static {
        INFO.put("axe",       new String[]{"Axe", "Chop trees [Space]."});
        INFO.put("pick",      new String[]{"Pickaxe", "Clear tree stumps [Space]."});
        INFO.put("wheatseed", new String[]{"Wheat Seed", "Plant on farmland [Left Click]. Needs water [Q]."});
        INFO.put("cornseed",  new String[]{"Corn Seed", "Plant on farmland [Left Click]. Needs water [Q]."});
        INFO.put("wheat",     new String[]{"Wheat", "Crop. Sell [F] or use for orders [R]."});
        INFO.put("corn",      new String[]{"Corn", "Crop. Sell [F] or use for orders [R]."});
        INFO.put("banana",    new String[]{"Banana", "Fruit. Eat [C] for energy, sell [F], or orders [R]."});
        INFO.put("mango",     new String[]{"Mango", "Fruit. Eat [C] for energy, sell [F], or orders [R]."});
        INFO.put("coconut",   new String[]{"Coconut", "Fruit. Eat [C] for energy, sell [F], or orders [R]."});
        INFO.put("wood",      new String[]{"Wood", "Material from chopping trees. Sell [F]."});
    }

    /** 可读名字（找不到时退回内部 Id） */
    public static String displayName(Item item) {
        if (item == null) return "";
        String[] info = INFO.get(item.Id);
        return info == null ? item.Id : info[0];
    }

    /** 用途说明 */
    public static String description(Item item) {
        if (item == null) return "";
        String[] info = INFO.get(item.Id);
        return info == null ? "" : info[1];
    }

    /** 按 Id 还原物品（读档用）；未知 Id 返回 null */
    public static Item byId(String id) {
        if (id == null) return null;
        for (Item item : ALL) {
            if (item.Id.equals(id)) return item;
        }
        return null;
    }

    /** 在 ALL 中的下标；不在表内返回 -1 */
    public static int indexOf(Item item) {
        for (int i = 0; i < ALL.length; i++) {
            if (ALL[i] == item) return i;
        }
        return -1;
    }

    private ItemRegistry() {}
}
