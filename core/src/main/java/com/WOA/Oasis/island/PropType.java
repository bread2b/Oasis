package com.WOA.Oasis.island;

/**
 * 地表实体类型。前几种用复用贴图（trees_c / buildings_c），后几种是占位绘制（批6 换正式美术）。
 * footW/footH = 碰撞占地格数（从 prop 的 tx,ty 向右/向上）。
 */
public enum PropType {
    PALM(1, 1),
    MANGO(1, 1),
    HOUSE(5, 3),
    CRATE(1, 1),
    BARREL(1, 1),
    SACKS(1, 1),
    BUCKET(1, 1),
    WOODPILE(2, 1),
    // —— 占位绘制 ——
    SHED(3, 2),
    WATCHTOWER(3, 2),
    SHIPWRECK(6, 3),
    RADIO_MAST(1, 1),
    /** 批4：坠机点的机身残骸（占位绘制） */
    PLANE_WRECK(4, 1);

    public final int footW, footH;

    PropType(int footW, int footH) {
        this.footW = footW;
        this.footH = footH;
    }
}
