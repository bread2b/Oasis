package com.WOA.Oasis.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.Landmark;
import com.WOA.Oasis.island.TileType;

/**
 * 小地图：每格 1 像素的岛屿轮廓贴图（启动时一次性生成），放大 3 倍画在屏幕右上角；
 * 叠加主要地标的字母点（H 房子 S 工具棚 A 锚点 T 瞭望塔 W 沉船 C 洞穴 R 电台）与闪烁的玩家点；
 * 批3：拍齐 3 张线索照片后在电台站里加一个闪烁的 V（宝库）。
 */
public class Minimap {

    private static final int SCALE = 3;
    private static final int MARGIN = 12;

    private final IslandMap map;
    private final Texture texture;

    public Minimap(IslandMap map) {
        this.map = map;
        int mw = map.getWidthTiles(), mh = map.getHeightTiles();
        Pixmap pm = new Pixmap(mw, mh, Pixmap.Format.RGBA8888);
        Color c = new Color();
        for (int x = 0; x < mw; x++) {
            for (int y = 0; y < mh; y++) {
                TileType t = map.tileAt(x, y);
                c.set(t.rgba);
                if (t == TileType.CLIFF_ANCHOR) c.set(0xF0A030FF);
                pm.setColor(c);
                pm.drawPixel(x, mh - 1 - y);   // Pixmap 原点在左上，地图原点在左下
            }
        }
        texture = new Texture(pm);
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        pm.dispose();
    }

    /** @param cartX 手推车世界像素坐标；NaN = 不在主岛上（不画） */
    public void render(SpriteBatch batch, BitmapFont font, Texture px, int screenW, int screenH,
                       float playerX, float playerY, float time, boolean vaultRevealed, float cartX, float cartY) {
        float w = map.getWidthTiles() * SCALE, h = map.getHeightTiles() * SCALE;
        float x0 = screenW - w - MARGIN, y0 = screenH - h - MARGIN - 44;   // 让出左上角以外的位置，不压时钟

        batch.setColor(0f, 0f, 0f, 0.65f);
        batch.draw(px, x0 - 4, y0 - 4, w + 8, h + 8);
        batch.setColor(Color.WHITE);
        batch.draw(texture, x0, y0, w, h);

        font.setColor(Color.WHITE);
        for (Landmark l : Landmark.values()) {
            if (!l.onMinimap) continue;
            float lx = x0 + (map.landmarkTile(l).x + 0.5f) * SCALE;
            float ly = y0 + (map.landmarkTile(l).y + 0.5f) * SCALE;
            batch.setColor(0.1f, 0.1f, 0.1f, 1f);
            batch.draw(px, lx - 3, ly - 3, 6, 6);
            batch.setColor(1f, 0.85f, 0.2f, 1f);
            batch.draw(px, lx - 2, ly - 2, 4, 4);
            font.draw(batch, String.valueOf(l.letter), lx + 4, ly + 12);
        }

        // 宝库（3 张线索照片拍齐后）：闪烁的 V
        com.badlogic.gdx.math.GridPoint2 vault = map.marker("vault");
        if (vaultRevealed && vault != null) {
            float vx = x0 + (vault.x + 0.5f) * SCALE, vy = y0 + (vault.y + 0.5f) * SCALE;
            boolean blink = ((int) (time * 2f) & 1) == 0;
            batch.setColor(0.1f, 0.1f, 0.1f, 1f);
            batch.draw(px, vx - 4, vy - 4, 8, 8);
            batch.setColor(blink ? 1f : 0.6f, blink ? 0.3f : 0.2f, 0.2f, 1f);
            batch.draw(px, vx - 3, vy - 3, 6, 6);
            batch.setColor(Color.WHITE);
            font.setColor(1f, 0.5f, 0.4f, 1f);
            font.draw(batch, "V", vx - 14, vy + 12);
            font.setColor(Color.WHITE);
        }

        // 手推车（批4）：棕色小方块
        if (!Float.isNaN(cartX)) {
            float cxm = x0 + cartX / IslandMap.TILE * SCALE, cym = y0 + cartY / IslandMap.TILE * SCALE;
            batch.setColor(0f, 0f, 0f, 1f);
            batch.draw(px, cxm - 3, cym - 3, 6, 6);
            batch.setColor(0.85f, 0.6f, 0.3f, 1f);
            batch.draw(px, cxm - 2, cym - 2, 4, 4);
            batch.setColor(Color.WHITE);
        }

        // 玩家：红白闪烁
        float pxm = x0 + playerX / IslandMap.TILE * SCALE;
        float pym = y0 + playerY / IslandMap.TILE * SCALE;
        boolean on = ((int) (time * 3f) & 1) == 0;
        batch.setColor(0f, 0f, 0f, 1f);
        batch.draw(px, pxm - 4, pym - 4, 8, 8);
        batch.setColor(on ? Color.WHITE : Color.RED);
        batch.draw(px, pxm - 3, pym - 3, 6, 6);
        batch.setColor(Color.WHITE);

        font.draw(batch, "M: close", x0, y0 - 8);
    }

    public void dispose() {
        texture.dispose();
    }
}
