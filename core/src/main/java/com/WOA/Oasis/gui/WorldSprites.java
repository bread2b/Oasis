package com.WOA.Oasis.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.CollectibleSpot;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.YSorted;
import com.WOA.Oasis.transport.HandCart;

/**
 * 世界里的收藏品与手推车（批4，占位绘制，批6 换正式像素图）。都实现 YSorted，和玩家/树/建筑一起按 y 排序。
 * - 小件：地上一个“类别色块 + 稀有度描边”的小物件 + 一闪一闪的高光，一眼能看出“这里有东西”；
 * - 藏在容器里的（房子旁木箱里的唱片）：只在容器上方画闪光；
 * - 稀有蝴蝶：夜里发蓝光、扇翅膀；
 * - 大型 5 件：各自的色块剪影（踏板车 / 街机柜 / 螺旋桨 / 摩托艇 / 雕像），装上推车后画在车斗里；
 * - 手推车：复用 buildings_c/cart.png（32x20）。
 * 批6：有正式图（{@link Art}：collectibles/world/&lt;id&gt;.png 16x16、collectibles/large/&lt;id&gt;.png）就画图，
 * 保留影子/上下浮动/闪光；图缺失时退回下面的色块占位。
 */
public final class WorldSprites {

    private static final int T = IslandMap.TILE;
    private static final Color TMP = new Color();

    private WorldSprites() {}

    /** 一件摆在世界里的收藏品（GameScreen 只把“此刻可见且未获得”的放进实体列表） */
    public static final class ItemSprite implements YSorted {
        public final CollectibleSpot spot;
        private final CollectibleDef def;
        private final Texture px;
        private float time;

        public ItemSprite(CollectibleSpot spot, Texture px) {
            this.spot = spot;
            this.def = CollectibleCatalog.get(spot.collectibleId);
            this.px = px;
        }

        public void setTime(float t) { time = t; }

        @Override
        public float sortY() {
            // 塔顶的东西画在塔之后（塔的基线 = 梯子脚那一行）
            return spot.kind == CollectibleSpot.Kind.LADDER ? spot.stand.y * T - 4f : spot.tile.y * T;
        }

        @Override
        public void draw(SpriteBatch b) {
            float x = spot.tile.x * T, y = spot.tile.y * T;
            switch (spot.kind) {
                case LARGE -> drawLarge(b, px, def.id, x + T / 2f, y + 2, 1f, time);
                case LADDER -> drawWeatherDevice(b, px, x, y, time);
                default -> {
                    if (spot.hidden) sparkle(b, px, x + 8, y + 18, time, 1f);
                    else if ("rare_butterfly".equals(def.id)) drawButterfly(b, px, x + 8, y + 10, time);
                    else drawSmall(b, px, def, x + 8, y + 4, time);
                }
            }
            b.setColor(Color.WHITE);
        }
    }

    /** 手推车（停着或挂在玩家身后），车斗里画装着的大件 */
    public static final class CartSprite implements YSorted {
        private final HandCart cart;
        private final Texture tex;
        private final Texture px;
        private float time;

        public CartSprite(HandCart cart, Texture tex, Texture px) {
            this.cart = cart;
            this.tex = tex;
            this.px = px;
        }

        public void setTime(float t) { time = t; }

        @Override
        public float sortY() {
            return cart.getY() - 6f;
        }

        @Override
        public void draw(SpriteBatch b) {
            float x = Math.round(cart.getX() - 16f), y = Math.round(cart.getY() - 6f);
            b.setColor(0f, 0f, 0f, 0.25f);
            b.draw(px, x + 2, y - 1, 28, 3);
            b.setColor(Color.WHITE);
            if (tex != null) b.draw(tex, x, y);
            else {
                b.setColor(0.55f, 0.38f, 0.22f, 1f);
                b.draw(px, x + 2, y + 6, 28, 10);
            }
            if (cart.isLoaded()) drawLarge(b, px, cart.getLoad(), x + 16, y + 10, 0.6f, time);
            if (cart.isHitched()) {                                   // 挂着：车把上的橙黄提示
                b.setColor(0.95f, 0.7f, 0.2f, 1f);
                b.draw(px, x + 14, y + 19, 4, 2);
            }
            b.setColor(Color.WHITE);
        }
    }

    // ===================== 绘制 =====================

    private static void c(SpriteBatch b, int rgba) {
        b.setColor(TMP.set(rgba));
    }

    private static void r(SpriteBatch b, Texture px, float x, float y, float w, float h) {
        b.draw(px, Math.round(x), Math.round(y), Math.max(1, Math.round(w)), Math.max(1, Math.round(h)));
    }

    /** 四角星闪光 */
    static void sparkle(SpriteBatch b, Texture px, float cx, float cy, float time, float strength) {
        float p = MathUtils.sin(time * 3.1f + cx * 0.05f);
        if (p < -0.2f) return;
        float a = (0.45f + 0.55f * Math.max(0f, p)) * strength;
        int len = p > 0.6f ? 3 : 2;
        b.setColor(1f, 0.97f, 0.75f, a);
        r(b, px, cx - len, cy, len * 2 + 1, 1);
        r(b, px, cx, cy - len, 1, len * 2 + 1);
    }

    /** 小件：影子 + 16x16 正式图标（上下浮动）+ 闪光；没有图标时：稀有度描边 + 类别色块 + 高光 */
    static void drawSmall(SpriteBatch b, Texture px, CollectibleDef d, float cx, float by, float time) {
        float bob = MathUtils.sin(time * 2.4f + cx) > 0.7f ? 1f : 0f;
        Texture icon = Art.get().world(d.id);
        if (icon != null) {
            b.setColor(0f, 0f, 0f, 0.28f);
            r(b, px, cx - 5, by - 1, 10, 2);
            b.setColor(Color.WHITE);
            b.draw(icon, Math.round(cx - 8), Math.round(by - 1 + bob));
            sparkle(b, px, cx + 5, by + 13, time, 1f);
            return;
        }
        b.setColor(0f, 0f, 0f, 0.28f);
        r(b, px, cx - 5, by - 1, 10, 2);
        b.setColor(CodexPanel.rarityColor(d.rarity));
        r(b, px, cx - 5, by + bob, 10, 9);
        b.setColor(CodexPanel.categoryColor(d.category));
        r(b, px, cx - 4, by + 1 + bob, 8, 7);
        b.setColor(1f, 1f, 1f, 0.55f);
        r(b, px, cx - 3, by + 6 + bob, 3, 1);
        sparkle(b, px, cx + 4, by + 10, time, 1f);
    }

    /** 稀有蝴蝶（夜间）：蓝色光晕 + 扇动的翅膀，绕着一点小幅飞舞 */
    static void drawButterfly(SpriteBatch b, Texture px, float cx, float cy, float time) {
        float x = cx + MathUtils.sin(time * 1.3f) * 6f, y = cy + MathUtils.sin(time * 2.1f) * 3f + 6f;
        b.setColor(0.35f, 0.65f, 1f, 0.18f + 0.08f * MathUtils.sin(time * 5f));
        r(b, px, x - 8, y - 6, 16, 12);
        boolean open = ((int) (time * 9f) & 1) == 0;
        b.setColor(0.25f, 0.55f, 1f, 1f);
        if (open) {
            r(b, px, x - 6, y - 1, 5, 5);
            r(b, px, x + 2, y - 1, 5, 5);
            b.setColor(0.6f, 0.9f, 1f, 1f);
            r(b, px, x - 5, y + 2, 2, 1);
            r(b, px, x + 4, y + 2, 2, 1);
        } else {
            r(b, px, x - 3, y, 2, 5);
            r(b, px, x + 2, y, 2, 5);
        }
        b.setColor(0.1f, 0.1f, 0.15f, 1f);
        r(b, px, x - 1, y - 1, 2, 6);
    }

    /** 塔顶平台上的实验性气象装置：风速杯 + 碟形天线 + 闪灯 */
    static void drawWeatherDevice(SpriteBatch b, Texture px, float x, float y, float time) {
        Texture icon = Art.get().world("weather_device");
        if (icon != null) {
            b.setColor(Color.WHITE);
            b.draw(icon, x, y);
            boolean blink = ((int) (time * 2f) & 1) == 0;
            if (blink) { b.setColor(1f, 0.3f, 0.2f, 1f); r(b, px, x + 9, y + 12, 1, 1); }
            sparkle(b, px, x + 14, y + 12, time, 1f);
            return;
        }
        c(b, 0x6F6D66FF); r(b, px, x + 7, y, 2, 12);
        c(b, 0xD9D6CAFF); r(b, px, x + 2, y + 4, 8, 5);
        float spin = MathUtils.sin(time * 8f);
        c(b, 0xF2B233FF); r(b, px, x + 8 - 5 * spin, y + 12, 3, 2); r(b, px, x + 8 + 5 * spin, y + 13, 3, 2);
        boolean blink = ((int) (time * 2f) & 1) == 0;
        b.setColor(blink ? 1f : 0.4f, 0.2f, 0.15f, 1f); r(b, px, x + 7, y + 16, 2, 2);
        sparkle(b, px, x + 13, y + 10, time, 1f);
    }

    /**
     * 大型物品剪影（在地上 scale=1；在推车车斗里 scale≈0.6）。(cx, by) = 底边中点。
     */
    static void drawLarge(SpriteBatch b, Texture px, String id, float cx, float by, float s, float time) {
        if (id == null) return;
        // 正式图：原尺寸画大件精灵（地上 / 大件地台）；缩小场合（推车车斗）画 16x16 版本，避免非整数缩放
        Texture tex = s >= 0.95f ? Art.get().large(id) : Art.get().world(id);
        if (tex != null) {
            float bob = "motorboat".equals(id) && s >= 1f ? Math.round(MathUtils.sin(time * 1.6f)) : 0f;
            b.setColor(Color.WHITE);
            b.draw(tex, Math.round(cx - tex.getWidth() / 2f), Math.round(by - (s >= 0.95f ? 3 : 0) + bob));
            if ("motorboat".equals(id) && s >= 1f) { b.setColor(1f, 1f, 1f, 0.5f); r(b, px, cx - 22, by + 1 + bob, 42, 1); }
            if (s >= 1f) sparkle(b, px, cx + 10, by + 18, time, 0.9f);
            return;
        }
        b.setColor(0f, 0f, 0f, 0.25f);
        r(b, px, cx - 14 * s, by - 2 * s, 28 * s, 3 * s);
        switch (id) {
            case "vintage_scooter" -> {
                c(b, 0x2B2B2BFF); r(b, px, cx - 11 * s, by, 6 * s, 6 * s); r(b, px, cx + 5 * s, by, 6 * s, 6 * s);   // 轮子
                c(b, 0x5FB3A8FF); r(b, px, cx - 10 * s, by + 4 * s, 20 * s, 7 * s);                         // 车身（青）
                c(b, 0xF0E6CCFF); r(b, px, cx - 9 * s, by + 9 * s, 10 * s, 3 * s);                          // 奶油色座垫
                c(b, 0x5FB3A8FF); r(b, px, cx + 6 * s, by + 8 * s, 3 * s, 10 * s);                          // 车头
                c(b, 0xC0C0C0FF); r(b, px, cx + 3 * s, by + 17 * s, 9 * s, 2 * s);                         // 把手
            }
            case "arcade_cabinet" -> {
                c(b, 0x2A2238FF); r(b, px, cx - 8 * s, by, 16 * s, 30 * s);                                 // 柜体
                c(b, 0x6A3FA0FF); r(b, px, cx - 8 * s, by + 26 * s, 16 * s, 4 * s);                         // 灯箱
                float g = 0.6f + 0.4f * MathUtils.sin(time * 6f);
                b.setColor(0.3f * g, 0.9f * g, 0.6f * g, 1f); r(b, px, cx - 6 * s, by + 15 * s, 12 * s, 9 * s);   // 屏幕
                c(b, 0xE04030FF); r(b, px, cx - 4 * s, by + 11 * s, 2 * s, 2 * s);                         // 摇杆
                c(b, 0xF2B233FF); r(b, px, cx + 1 * s, by + 11 * s, 2 * s, 2 * s); r(b, px, cx + 4 * s, by + 11 * s, 2 * s, 2 * s);
            }
            case "plane_propeller" -> {
                c(b, 0x8A5A30FF); r(b, px, cx - 15 * s, by + 3 * s, 30 * s, 4 * s);                         // 木桨叶
                c(b, 0xC9A24AFF); r(b, px, cx - 15 * s, by + 3 * s, 3 * s, 4 * s); r(b, px, cx + 12 * s, by + 3 * s, 3 * s, 4 * s);   // 黄铜包边
                c(b, 0x5A5A5AFF); r(b, px, cx - 3 * s, by + 1 * s, 6 * s, 8 * s);                           // 桨毂
            }
            case "motorboat" -> {
                float bob = s >= 1f ? MathUtils.sin(time * 1.6f) * 1f : 0f;
                c(b, 0xF2F0E6FF); r(b, px, cx - 20 * s, by + 2 * s + bob, 36 * s, 8 * s);                  // 船身
                r(b, px, cx + 16 * s, by + 4 * s + bob, 4 * s, 5 * s);                                     // 船头
                c(b, 0xC0392BFF); r(b, px, cx - 20 * s, by + 4 * s + bob, 38 * s, 2 * s);                  // 红色腰线
                c(b, 0x5FA8D8FF); r(b, px, cx - 2 * s, by + 10 * s + bob, 8 * s, 4 * s);                   // 挡风玻璃
                c(b, 0x2B2B2BFF); r(b, px, cx - 24 * s, by + 3 * s + bob, 4 * s, 9 * s);                   // 舷外机
                if (s >= 1f) { b.setColor(1f, 1f, 1f, 0.5f); r(b, px, cx - 22, by + 1 + bob, 42, 1); }     // 水线
            }
            case "bronze_statue" -> {
                c(b, 0x5A5A60FF); r(b, px, cx - 6 * s, by, 12 * s, 4 * s);                                  // 底座
                c(b, 0x4E8A6AFF); r(b, px, cx - 3 * s, by + 4 * s, 6 * s, 16 * s);                         // 身体（铜绿）
                r(b, px, cx - 2 * s, by + 20 * s, 4 * s, 5 * s);                                           // 头
                r(b, px, cx + 2 * s, by + 21 * s, 5 * s, 2 * s);                                           // 手搭凉棚
                c(b, 0x8FBF8AFF); r(b, px, cx - 2 * s, by + 8 * s, 1 * s, 10 * s);                         // 高光
            }
            default -> {
                c(b, 0x8A6A4AFF); r(b, px, cx - 10 * s, by, 20 * s, 14 * s);
            }
        }
        if (s >= 1f) sparkle(b, px, cx + 10, by + 18, time, 0.9f);
    }
}
