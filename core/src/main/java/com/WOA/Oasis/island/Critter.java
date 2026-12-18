package com.WOA.Oasis.island;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

/**
 * 岛上的小动物（批3，照相机的自由拍摄目标；占位色块，批6 换精灵）。位置是时间的确定性函数，
 * headless 测试可直接算。不占地、不挡路。
 */
public final class Critter implements YSorted {

    public enum Kind {
        /** 南岸沙滩上横着走的螃蟹 */
        CRAB,
        /** 停在丛林小径边树冠上的鹦鹉 */
        PARROT
    }

    public final Kind kind;
    public final String id;
    private final float baseX, baseY, range;
    private final Texture pixel;
    private float time;

    /** @param pixel 1x1 白纹理；headless 下可为 null（只用位置） */
    public Critter(Kind kind, String id, float baseX, float baseY, float range, Texture pixel) {
        this.kind = kind;
        this.id = id;
        this.baseX = baseX;
        this.baseY = baseY;
        this.range = range;
        this.pixel = pixel;
    }

    /** 默认的两只：螃蟹在南岸 (53..62, 12) 来回横走，鹦鹉在 (56,23) 那棵树的树冠上。 */
    public static Critter[] defaults(Texture pixel) {
        int T = IslandMap.TILE;
        return new Critter[] {
            new Critter(Kind.CRAB, "crab", 53 * T, 12 * T + 4, 9 * T, pixel),
            new Critter(Kind.PARROT, "parrot", 56 * T + 14, 23 * T + 44, 0, pixel),   // 棕榈贴图 48x64，停在右侧叶片上
        };
    }

    public void update(float time) {
        this.time = time;
    }

    /** 中心位置（世界像素） */
    public float xAt(float t) {
        if (kind == Kind.CRAB) return baseX + (1f - MathUtils.cos(t * 0.35f)) * 0.5f * range;
        return baseX;
    }

    public float yAt(float t) {
        if (kind == Kind.PARROT) return baseY + (MathUtils.sin(t * 3f) > 0.6f ? 1f : 0f);
        return baseY;
    }

    public float getX() { return xAt(time); }
    public float getY() { return yAt(time); }

    @Override
    public float sortY() {
        // 鹦鹉在树冠上：排在树（基线在其下方很多）之后画；螃蟹按自身位置
        return kind == Kind.PARROT ? baseY - 46f : yAt(time);
    }

    @Override
    public void draw(SpriteBatch b) {
        if (pixel == null) return;
        float x = Math.round(getX()), y = Math.round(getY());
        switch (kind) {
            case CRAB -> {
                boolean step = ((int) (time * 8f) & 1) == 0;
                b.setColor(0.35f, 0.12f, 0.08f, 0.35f);
                b.draw(pixel, x - 5, y - 1, 10, 2);                   // 影子
                b.setColor(0.86f, 0.30f, 0.18f, 1f);
                b.draw(pixel, x - 4, y, 8, 4);                        // 壳
                b.draw(pixel, x - 6, y + (step ? 3 : 2), 2, 2);       // 钳
                b.draw(pixel, x + 4, y + (step ? 2 : 3), 2, 2);
                b.draw(pixel, x - 5, y - 1, 1, 1);                    // 腿
                b.draw(pixel, x + 4, y - 1, 1, 1);
                b.setColor(0.1f, 0.1f, 0.1f, 1f);
                b.draw(pixel, x - 2, y + 4, 1, 1);                    // 眼
                b.draw(pixel, x + 1, y + 4, 1, 1);
            }
            case PARROT -> {
                b.setColor(0.85f, 0.15f, 0.15f, 1f);
                b.draw(pixel, x - 2, y, 4, 6);                        // 身
                b.draw(pixel, x - 2, y + 6, 4, 3);                    // 头
                b.setColor(0.15f, 0.45f, 0.85f, 1f);
                b.draw(pixel, x - 3, y + 1, 1, 4);                    // 翅
                b.setColor(0.95f, 0.80f, 0.20f, 1f);
                b.draw(pixel, x + 2, y + 6, 2, 1);                    // 喙
                b.draw(pixel, x - 1, y - 3, 2, 3);                    // 尾
                b.setColor(0f, 0f, 0f, 1f);
                b.draw(pixel, x + 1, y + 7, 1, 1);
            }
        }
        b.setColor(1f, 1f, 1f, 1f);
    }
}
