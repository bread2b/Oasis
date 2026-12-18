package com.WOA.Oasis.island;

/**
 * 玩家当前拥有的“移动能力”，碰撞查询按它放行门控地形。
 * GameScreen#abilities 是唯一接入点（批3 起按 ToolBelt 返回：DIVING_GEAR → canDive，CLIMBING_ROPE → canClimb，
 * HEADLAMP → canSeeDark）。实例不可变，{@link #of} 返回缓存实例，每帧调用不分配。
 */
public final class MoveAbilities {

    private static final MoveAbilities[] CACHE = new MoveAbilities[8];
    static {
        for (int i = 0; i < 8; i++) CACHE[i] = new MoveAbilities((i & 1) != 0, (i & 2) != 0, (i & 4) != 0);
    }

    public static final MoveAbilities NONE = CACHE[0];
    public static final MoveAbilities ALL = CACHE[7];

    /** 潜水装备：深水 */
    public final boolean canDive;
    /** 攀爬绳：悬崖锚点 */
    public final boolean canClimb;
    /** 头灯：漆黑区域（沉船暗舱）与洞穴入口 */
    public final boolean canSeeDark;

    public MoveAbilities(boolean canDive, boolean canClimb) {
        this(canDive, canClimb, false);
    }

    public MoveAbilities(boolean canDive, boolean canClimb, boolean canSeeDark) {
        this.canDive = canDive;
        this.canClimb = canClimb;
        this.canSeeDark = canSeeDark;
    }

    public static MoveAbilities of(boolean canDive, boolean canClimb, boolean canSeeDark) {
        return CACHE[(canDive ? 1 : 0) | (canClimb ? 2 : 0) | (canSeeDark ? 4 : 0)];
    }

    /** 此能力组合能否通过某种门控 */
    public boolean allows(Gate gate) {
        return switch (gate) {
            case NONE -> true;
            case DIVE -> canDive;
            case CLIMB -> canClimb;
            case LIGHT -> canSeeDark;
        };
    }

    @Override
    public String toString() {
        return "MoveAbilities{dive=" + canDive + ", climb=" + canClimb + ", light=" + canSeeDark + "}";
    }
}
