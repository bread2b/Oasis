package com.WOA.Oasis.island;

/**
 * 玩家当前拥有的“移动能力”，碰撞查询按它放行门控地形。
 * 批1 恒用 {@link #NONE}（GameScreen#abilities 是唯一接入点）；批3 改成按 ToolBelt 返回
 * （DIVING_GEAR → canDive，CLIMBING_ROPE → canClimb）。
 */
public final class MoveAbilities {

    public static final MoveAbilities NONE = new MoveAbilities(false, false);
    public static final MoveAbilities ALL = new MoveAbilities(true, true);

    public final boolean canDive;
    public final boolean canClimb;

    public MoveAbilities(boolean canDive, boolean canClimb) {
        this.canDive = canDive;
        this.canClimb = canClimb;
    }
}
