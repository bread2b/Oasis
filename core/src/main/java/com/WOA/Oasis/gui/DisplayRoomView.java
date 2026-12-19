package com.WOA.Oasis.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;

import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.DisplayLayout;
import com.WOA.Oasis.collect.DisplaySlot;
import com.WOA.Oasis.collect.DisplaySlots;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.YSorted;

import java.util.List;

/**
 * 收藏室的展位与摆件（批5，占位绘制，批6 换正式图）：
 * 每个展位一个 y 排序实体——墙面挂位（画在墙上，永远在玩家后面）、小件展台、大件地台；空位是淡淡的底座/框，
 * 摆了东西就画类别色块 + 稀有度描边（小件）或大件剪影（复用 {@link WorldSprites}），名称标签由 {@link #drawLabels} 统一画。
 * 批6：摆件换成正式像素图（墙面画框里 16x16 图标、展台上 16x16、地台上大件原尺寸精灵），画框按稀有度描边。
 */
public final class DisplayRoomView {

    private static final int T = IslandMap.TILE;
    private static final Color TMP = new Color();

    private final Texture px;
    private final BitmapFont labelFont = new BitmapFont();
    private final GlyphLayout layout = new GlyphLayout();
    private final DisplayLayout display;
    private final java.util.ArrayList<YSorted> sprites = new java.util.ArrayList<>();
    private float time;

    public DisplayRoomView(Texture px, DisplayLayout display) {
        this.px = px;
        this.display = display;
        for (DisplaySlot s : DisplaySlots.all()) sprites.add(new SlotSprite(s));
        labelFont.getData().setScale(0.5f);
        labelFont.setUseIntegerPositions(false);
    }

    public void update(float t) {
        time = t;
    }

    /** 把所有展位加入 y 排序实体列表 */
    public void addEntities(List<YSorted> out) {
        out.addAll(sprites);
    }

    private final class SlotSprite implements YSorted {
        private final DisplaySlot slot;

        SlotSprite(DisplaySlot slot) {
            this.slot = slot;
        }

        @Override
        public float sortY() {
            return slot.type == DisplaySlot.Type.WALL ? 10_000f : slot.ty * T;
        }

        @Override
        public void draw(SpriteBatch b) {
            CollectibleDef def = CollectibleCatalog.get(display.get(slot.id));
            float x = slot.tx * T, y = slot.ty * T;
            switch (slot.type) {
                case WALL -> drawWall(b, def, x, y);
                case SMALL -> drawStand(b, def, x, y);
                case LARGE -> drawPlinth(b, def, x, y);
            }
            b.setColor(Color.WHITE);
        }

        private void drawWall(SpriteBatch b, CollectibleDef def, float x, float y) {
            c(b, 0x3A2A1CFF); r(b, x + 1, y + 1, 14, 14);                  // 木框
            c(b, def == null ? 0x4A4048FF : 0x2A2230FF); r(b, x + 2, y + 2, 12, 12);   // 衬底
            if (def == null) {
                b.setColor(1f, 0.82f, 0.48f, 0.35f);                         // 空位：淡淡的 “+”
                r(b, x + 5, y + 8, 6, 1);
                r(b, x + 8, y + 5, 1, 7);
                return;
            }
            Texture icon = Art.get().world(def.id);
            if (icon != null) {
                b.setColor(CodexPanel.rarityColor(def.rarity)); r(b, x, y, 16, 1); r(b, x, y + 15, 16, 1);   // 稀有度色画框
                r(b, x, y, 1, 16); r(b, x + 15, y, 1, 16);
                b.setColor(Color.WHITE);
                b.draw(icon, x, y + 1);
                WorldSprites.sparkle(b, px, x + 13, y + 13, time, 0.8f);
                return;
            }
            b.setColor(CodexPanel.rarityColor(def.rarity)); r(b, x + 3, y + 3, 10, 10);
            b.setColor(CodexPanel.categoryColor(def.category)); r(b, x + 4, y + 4, 8, 8);
            b.setColor(1f, 1f, 1f, 0.55f); r(b, x + 5, y + 10, 3, 1);
            WorldSprites.sparkle(b, px, x + 13, y + 13, time, 0.8f);
        }

        private void drawStand(SpriteBatch b, CollectibleDef def, float x, float y) {
            b.setColor(0f, 0f, 0f, 0.28f); r(b, x, y - 1, 16, 3);
            c(b, 0x5A4636FF); r(b, x + 2, y, 12, 9);                          // 柜身
            c(b, 0x7A5E46FF); r(b, x + 1, y + 8, 14, 3);                      // 台面
            c(b, 0x3A2A1CFF); r(b, x + 2, y, 12, 2);
            if (def == null) {
                b.setColor(1f, 0.82f, 0.48f, 0.35f + 0.15f * MathUtils.sin(time * 3f + x));
                r(b, x + 5, y + 12, 6, 1);                                    // 空位提示线
                return;
            }
            WorldSprites.drawSmall(b, px, def, x + 8, y + 11, time);
        }

        private void drawPlinth(SpriteBatch b, CollectibleDef def, float x, float y) {
            b.setColor(0f, 0f, 0f, 0.3f); r(b, x - 1, y - 1, 34, 3);
            c(b, 0x6A5A44FF); r(b, x, y, 32, 9);                              // 台座
            c(b, 0xC9A24AFF); r(b, x, y + 8, 32, 2);                          // 黄铜包边
            c(b, 0x3A2A1CFF); r(b, x, y, 32, 2);
            c(b, 0xF2B233FF); for (int i = 0; i < 4; i++) r(b, x + 3 + i * 8, y + 3, 4, 2);   // 警示条
            if (def == null) {
                b.setColor(1f, 0.82f, 0.48f, 0.3f + 0.15f * MathUtils.sin(time * 3f + x));
                r(b, x + 8, y + 12, 16, 1);
                return;
            }
            float s = Art.get().large(def.id) != null ? 1f : 0.75f;   // 正式精灵原尺寸，占位剪影缩小
            WorldSprites.drawLarge(b, px, def.id, x + 16, y + 10, s, time);
        }
    }

    /** 摆件名称标签（世界坐标，在实体之后画；墙面标签错开两行避免相邻重叠）。 */
    public void drawLabels(SpriteBatch b) {
        int wallIdx = 0;
        for (DisplaySlot s : DisplaySlots.all()) {
            boolean wall = s.type == DisplaySlot.Type.WALL;
            int idx = wall ? wallIdx++ : 0;
            CollectibleDef def = CollectibleCatalog.get(display.get(s.id));
            if (def == null) continue;
            String name = def.name.length() > 13 ? def.name.substring(0, 11) + ".." : def.name;
            layout.setText(labelFont, name);
            float cx = s.centerX();
            float y = switch (s.type) {
                case WALL -> (s.ty + 1) * T + (idx % 2 == 0 ? 11f : 4f) + layout.height;
                case SMALL -> (s.ty + 1) * T + 26f + layout.height;
                case LARGE -> (s.ty + s.h) * T + 24f + layout.height;
            };
            float x = Math.round(cx - layout.width / 2f);
            b.setColor(0.05f, 0.04f, 0.07f, 0.6f);
            b.draw(px, x - 2, y - layout.height - 1, layout.width + 4, layout.height + 3);
            labelFont.setColor(CodexPanel.rarityColor(def.rarity));
            labelFont.draw(b, name, x, y);
        }
        labelFont.setColor(Color.WHITE);
        b.setColor(Color.WHITE);
    }

    public void dispose() {
        labelFont.dispose();
    }

    private static void c(SpriteBatch b, int rgba) {
        b.setColor(TMP.set(rgba));
    }

    private void r(SpriteBatch b, float x, float y, float w, float h) {
        b.draw(px, Math.round(x), Math.round(y), Math.max(1, Math.round(w)), Math.max(1, Math.round(h)));
    }
}
