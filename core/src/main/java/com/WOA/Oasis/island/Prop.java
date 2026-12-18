package com.WOA.Oasis.island;

/** 地表实体（树、建筑、装饰）。tx,ty = 占地左下角格；y 排序以 ty*TILE 为基线。纯数据，不含贴图。 */
public final class Prop {
    public final PropType type;
    public final int tx, ty;

    public Prop(PropType type, int tx, int ty) {
        this.type = type;
        this.tx = tx;
        this.ty = ty;
    }

    /** y 排序基线（世界像素）：值越大越靠后，先画。 */
    public float sortY() {
        return ty * IslandMap.TILE;
    }
}
