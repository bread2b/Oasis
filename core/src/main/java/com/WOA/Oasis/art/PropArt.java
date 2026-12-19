package com.WOA.Oasis.art;

import com.WOA.Oasis.island.Prop;
import com.WOA.Oasis.island.PropType;

/**
 * 地表实体用哪张图、画在哪里（批6，GL 无关；IslandRenderer 与预览工具共用）。
 * 偏移 = 贴图左下角相对占地左下角格原点（像素，y 向上）。{@code centerX} 为 true 时水平居中在占地第一格上（树）。
 */
public final class PropArt {

    private PropArt() {}

    public static final class Placement {
        public final String path;
        public final int dx, dy;
        public final boolean centerX;

        Placement(String path, int dx, int dy, boolean centerX) {
            this.path = path;
            this.dx = dx;
            this.dy = dy;
            this.centerX = centerX;
        }
    }

    /** 丛林里一部分“芒果树”位置画成香蕉树（纯视觉变体，碰撞不变） */
    public static boolean isBanana(Prop p) {
        return p.type == PropType.MANGO && TileArt.hash(p.tx, p.ty, 90) < 0.4f;
    }

    public static Placement of(Prop p, boolean night) {
        return switch (p.type) {
            case PALM -> new Placement(ArtPaths.PALM, 0, 0, true);
            case MANGO -> new Placement(isBanana(p) ? ArtPaths.BANANA : ArtPaths.MANGO, 0, 0, true);
            case HOUSE -> new Placement(night ? ArtPaths.HOUSE_NIGHT : ArtPaths.HOUSE_DAY, 0, 0, false);
            case CRATE -> new Placement(ArtPaths.CRATE, 0, 0, false);
            case BARREL -> new Placement(ArtPaths.BARREL, 0, 0, false);
            case SACKS -> new Placement(ArtPaths.SACKS, 0, 0, false);
            case BUCKET -> new Placement(ArtPaths.BUCKET, 0, 0, false);
            case WOODPILE -> new Placement(ArtPaths.WOODPILE, 0, 0, false);
            case SHED -> new Placement(ArtPaths.SHED, 0, 0, false);
            case WATCHTOWER -> new Placement(ArtPaths.WATCHTOWER, -16, 0, false);   // 梯子在塔西侧（贴图 x 3..12）
            case RADIO_MAST -> new Placement(ArtPaths.RADIO_MAST, -4, 0, false);
            case SHIPWRECK -> new Placement(ArtPaths.SHIPWRECK, -4, -2, false);
            case PLANE_WRECK -> new Placement(ArtPaths.PLANE_WRECK, -6, -4, false);
        };
    }
}
