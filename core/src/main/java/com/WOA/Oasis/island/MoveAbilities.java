package com.WOA.Oasis.island;

/**
 * 玩家当前拥有的“移动能力”，碰撞查询与跨场景可达性都按它放行门控地形 / 传送点。
 * GameScreen#abilities 是唯一接入点（按 ToolBelt + 收藏状态 + 手推车返回，见 ToolSystem#abilities）：
 * DIVING_GEAR → canDive，CLIMBING_ROPE → canClimb，HEADLAMP → canSeeDark，3 张线索照片 → canOpenVault（批4），
 * 挂着手推车 → hauling（批4：推车不能下水、不能攀爬、不能进洞，见 {@link #allows} 与 IslandMap#isWalkable）。
 * 实例不可变，{@link #of} 返回缓存实例，每帧调用不分配。
 */
public final class MoveAbilities {

    private static final MoveAbilities[] CACHE = new MoveAbilities[32];
    static {
        for (int i = 0; i < 32; i++) {
            CACHE[i] = new MoveAbilities((i & 1) != 0, (i & 2) != 0, (i & 4) != 0, (i & 8) != 0, (i & 16) != 0);
        }
    }

    public static final MoveAbilities NONE = CACHE[0];
    /** 全部道具能力 + 宝库已揭示，不拖推车 */
    public static final MoveAbilities ALL = CACHE[15];

    /** 潜水装备：深水 */
    public final boolean canDive;
    /** 攀爬绳：悬崖锚点 */
    public final boolean canClimb;
    /** 头灯：漆黑区域（沉船暗舱）与洞穴入口 */
    public final boolean canSeeDark;
    /** 3 张线索照片拍齐：电台站宝库门（Gate.CLUES） */
    public final boolean canOpenVault;
    /** 正拖着手推车：不能涉水/潜水/攀爬/进洞（宝库门可以，推车能推进去） */
    public final boolean hauling;

    public MoveAbilities(boolean canDive, boolean canClimb) {
        this(canDive, canClimb, false, false, false);
    }

    public MoveAbilities(boolean canDive, boolean canClimb, boolean canSeeDark) {
        this(canDive, canClimb, canSeeDark, false, false);
    }

    public MoveAbilities(boolean canDive, boolean canClimb, boolean canSeeDark, boolean canOpenVault, boolean hauling) {
        this.canDive = canDive;
        this.canClimb = canClimb;
        this.canSeeDark = canSeeDark;
        this.canOpenVault = canOpenVault;
        this.hauling = hauling;
    }

    public static MoveAbilities of(boolean canDive, boolean canClimb, boolean canSeeDark) {
        return of(canDive, canClimb, canSeeDark, false, false);
    }

    public static MoveAbilities of(boolean canDive, boolean canClimb, boolean canSeeDark, boolean canOpenVault, boolean hauling) {
        return CACHE[(canDive ? 1 : 0) | (canClimb ? 2 : 0) | (canSeeDark ? 4 : 0) | (canOpenVault ? 8 : 0) | (hauling ? 16 : 0)];
    }

    /** 同样的道具能力，但拖着手推车 */
    public MoveAbilities withCart() {
        return of(canDive, canClimb, canSeeDark, canOpenVault, true);
    }

    /** 此能力组合能否通过某种门控（拖推车时潜水/攀爬/进洞都不行） */
    public boolean allows(Gate gate) {
        return switch (gate) {
            case NONE -> true;
            case DIVE -> canDive && !hauling;
            case CLIMB -> canClimb && !hauling;
            case LIGHT -> canSeeDark && !hauling;
            case CLUES -> canOpenVault;
        };
    }

    @Override
    public String toString() {
        return "MoveAbilities{dive=" + canDive + ", climb=" + canClimb + ", light=" + canSeeDark
                + ", vault=" + canOpenVault + ", cart=" + hauling + "}";
    }
}
