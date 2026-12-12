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

    // ===== 昼夜（占一天进度 0~1 的分界点；0 = 清晨开始）=====
    public static final float DAWN_END = 0.12f;   // 清晨 [0, DAWN_END)
    public static final float DAY_END = 0.60f;    // 白天 [DAWN_END, DAY_END)
    public static final float DUSK_END = 0.78f;   // 黄昏 [DAY_END, DUSK_END)，之后是夜晚直到一天结束

    // ===== 浇水 / 种子 =====
    /** 作物收获时掉落对应种子的概率 */
    public static final float SEED_DROP_CHANCE = 0.6f;
    /** 掉种子时数量在 1~该值 之间 */
    public static final int SEED_DROP_MAX = 2;

    // ===== 价格波动 =====
    /** 每天出售价相对基础价的最大浮动比例（0.3 = ±30%） */
    public static final float PRICE_FLUCTUATION = 0.3f;

    // ===== 体力 =====
    public static final int ENERGY_MAX = 50;
    public static final int ENERGY_COST_CHOP = 4;
    public static final int ENERGY_COST_PLANT = 1;
    public static final int ENERGY_COST_WATER = 1;
    public static final int ENERGY_COST_HARVEST = 1;   // 收作物 / 摘果
    /** 自然跨天（夜晚结束）后恢复到最大体力的比例 */
    public static final float ENERGY_NEW_DAY_RATIO = 0.8f;
    /** 主动睡觉（N）后恢复比例 */
    public static final float ENERGY_SLEEP_RATIO = 1.0f;
    /** 体力耗尽晕倒后第二天的体力比例 */
    public static final float ENERGY_PASSOUT_RATIO = 0.5f;
    /** 晕倒损失的金币比例 */
    public static final float PASSOUT_GOLD_PENALTY = 0.1f;

    // ===== 背包 / 丢弃 =====
    /** 「背包已满」飘字的最短间隔（秒），避免站在掉落物旁边刷屏 */
    public static final float BAG_FULL_WARN_COOLDOWN = 1.5f;
    /** 主动丢弃的物品落在玩家面前多少像素 */
    public static final float DROP_THROW_DISTANCE = 24f;
    /** 主动丢弃的物品多少秒内不能被拾取（让玩家有时间走开） */
    public static final float DROP_PICKUP_DELAY = 2f;

    // ===== 动作反馈 =====
    /** 玩家挥动 / 前冲动画时长与幅度 */
    public static final float ACTION_ANIM_SECONDS = 0.18f;
    public static final float ACTION_LUNGE_PX = 4f;
    /** 树被砍 / 摘果时的抖动 */
    public static final float TREE_SHAKE_SECONDS = 0.25f;
    public static final float TREE_SHAKE_PX = 2f;

    // ===== 存档 =====
    /** 新开局需在该秒数内再按一次确认键 */
    public static final float NEW_GAME_CONFIRM_SECONDS = 3f;

    // ===== 新手任务链（砍树 → 种地 → 浇水 → 收获或卖货）=====
    /** 「砍一棵树」需要的砍击次数（= TreeBase 成树 hp 3） */
    public static final int TUTORIAL_CHOP_HITS = 3;
    /** 每步完成奖励的金币；数组长度 = 任务步数（需与 QuestManager.TUTORIAL_TEXT 等长） */
    public static final int[] TUTORIAL_REWARDS = { 10, 10, 10, 25 };
    /** 全部完成后「任务完成」横幅显示秒数，之后消失 */
    public static final float TUTORIAL_DONE_BANNER_SECONDS = 6f;

    // ===== 长期目标（累计赚到的金币，达成后换下一个）=====
    public static final int[] LONG_GOALS = { 100, 500, 2000 };

    /** 吃水果恢复的体力；0 = 不能吃 */
    public static int fruitEnergy(Item item) {
        if (item == ItemRegistry.Banana) return 10;
        if (item == ItemRegistry.Mango) return 15;
        if (item == ItemRegistry.Coconut) return 20;
        return 0;
    }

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

    /** 基础出售单价（不含每日波动，见 Market）；0 = 不可出售 */
    public static int sellPrice(Item item) {
        Integer p = SELL_PRICES.get(item);
        return p == null ? 0 : p;
    }

    /** HUD 价格板显示的物品 */
    public static final Item[] PRICE_BOARD_ITEMS = {
        ItemRegistry.Wheat, ItemRegistry.Corn, ItemRegistry.Banana,
        ItemRegistry.Mango, ItemRegistry.Coconut, ItemRegistry.Wood
    };

    /** 可作为订单目标的物品（农作物 / 水果） */
    public static final Item[] ORDER_ITEMS = {
        ItemRegistry.Wheat, ItemRegistry.Corn, ItemRegistry.Banana,
        ItemRegistry.Mango, ItemRegistry.Coconut
    };
}
