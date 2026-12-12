package com.WOA.Oasis;

import java.util.HashMap;
import java.util.Map;

import com.WOA.Oasis.Inventory.Item;
import com.WOA.Oasis.Inventory.ItemRegistry;

/**
 * 集中放置时间 / 价格 / 碰撞等可调常量（单位：秒、像素、金币）。
 */
public final class Balance {

    private Balance() {}

    // ===== 树木再生 =====
    /** 果树采摘后，多少秒重新结果 */
    public static final float FRUIT_REGROW_SECONDS = 60f;
    /** 树桩被清理后，多少秒在原地重新长出一棵同类树 */
    public static final float STUMP_REGROW_SECONDS = 180f;

    // ===== 碰撞 / 交互 =====
    /** 树干碰撞盒：贴树贴图底部居中 */
    public static final float TRUNK_WIDTH = 12f;
    public static final float TRUNK_HEIGHT = 8f;
    /** 玩家脚底碰撞盒（相对玩家左下角） */
    public static final int PLAYER_BOX_OFFSET_X = 8;
    public static final int PLAYER_BOX_WIDTH = 16;
    public static final int PLAYER_BOX_HEIGHT = 10;
    /** 玩家中心到树干底部中心的交互半径 */
    public static final float TREE_INTERACT_RADIUS = 36f;
    /** 玩家中心到作物地块中心的交互半径 */
    public static final float CROP_INTERACT_RADIUS = 24f;

    // ===== 日 / 订单 =====
    /** 一天的真实秒数 */
    public static final float DAY_LENGTH_SECONDS = 120f;
    public static final int ORDER_MIN_AMOUNT = 2;
    public static final int ORDER_MAX_AMOUNT = 5;
    /** 订单单价 = 基础售价 * 该倍数 */
    public static final int ORDER_PRICE_MULTIPLIER = 2;

    // ===== 价格表（出售单价）=====
    private static final Map<Item, Integer> SELL_PRICES = new HashMap<>();
    static {
        SELL_PRICES.put(ItemRegistry.Wheat, 5);
        SELL_PRICES.put(ItemRegistry.Corn, 8);
        SELL_PRICES.put(ItemRegistry.Banana, 8);
        SELL_PRICES.put(ItemRegistry.Mango, 10);
        SELL_PRICES.put(ItemRegistry.Coconut, 12);
        SELL_PRICES.put(ItemRegistry.Wood, 2);
    }

    // ===== 价格表（购买单价，种子）=====
    private static final Map<Item, Integer> BUY_PRICES = new HashMap<>();
    static {
        BUY_PRICES.put(ItemRegistry.WheatSeed, 2);
        BUY_PRICES.put(ItemRegistry.CornSeed, 3);
    }

    /** 购买单价；0 = 不可购买 */
    public static int buyPrice(Item item) {
        Integer p = BUY_PRICES.get(item);
        return p == null ? 0 : p;
    }

    /** 出售单价；0 = 不可出售 */
    public static int sellPrice(Item item) {
        Integer p = SELL_PRICES.get(item);
        return p == null ? 0 : p;
    }

    /** 可作为订单目标的物品（农作物 / 水果） */
    public static final Item[] ORDER_ITEMS = {
        ItemRegistry.Wheat, ItemRegistry.Corn, ItemRegistry.Banana,
        ItemRegistry.Mango, ItemRegistry.Coconut
    };
}
