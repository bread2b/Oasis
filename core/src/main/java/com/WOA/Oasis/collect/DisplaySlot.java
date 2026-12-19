package com.WOA.Oasis.collect;

import com.WOA.Oasis.island.IslandMap;

/**
 * 收藏室里的一个展位（纯数据）。格坐标 (tx,ty) 是展位占地的西南角格，w x h 格。
 * 墙面展位占一格墙；小件展台占一格（实心，玩家绕着走）；大件地台 2x2（实心）。
 */
public final class DisplaySlot {

    /** 展位类型：大件只能放 LARGE，其余收藏品放 SMALL 或 WALL。 */
    public enum Type {
        SMALL("Stand", 26f),
        WALL("Wall mount", 24f),
        LARGE("Floor plinth", 40f);

        public final String label;
        /** E 交互半径（世界像素） */
        public final float radius;

        Type(String label, float radius) {
            this.label = label;
            this.radius = radius;
        }

        public boolean accepts(CollectibleDef d) {
            return d != null && (this == LARGE) == d.large;
        }
    }

    public final String id;
    public final Type type;
    public final int tx, ty, w, h;

    DisplaySlot(String id, Type type, int tx, int ty, int w, int h) {
        this.id = id;
        this.type = type;
        this.tx = tx;
        this.ty = ty;
        this.w = w;
        this.h = h;
    }

    /** 展位中心（世界像素），交互点与摆件都以它为准 */
    public float centerX() { return (tx + w / 2f) * IslandMap.TILE; }

    public float centerY() { return (ty + h / 2f) * IslandMap.TILE; }

    public boolean accepts(CollectibleDef d) {
        return type.accepts(d);
    }
}
