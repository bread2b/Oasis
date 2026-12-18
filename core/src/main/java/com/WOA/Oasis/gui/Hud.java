package com.WOA.Oasis.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import com.WOA.Oasis.collect.CollectibleCategory;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.island.GameClock;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.tools.ToolBelt;
import com.WOA.Oasis.tools.ToolType;

/**
 * 屏幕空间 UI（批0 占位版）。
 *
 * 复用旧 Hud 的骨架：独立的屏幕坐标相机、先画昼夜色调再画 UI（UI 不被染色）、像素对齐、底部提示消息。
 * 内容全部是色块 + 默认字体：左上角时钟/收藏计数，底部 5 格道具栏（未获得=暗、手持=高亮），
 * Tab/I 打开的收藏图鉴面板目前只是一个占位框。批2/批3/批6 换成 ui_c 贴图与正式布局。
 */
public class Hud {

    /** 面板种类；NONE = 没有打开任何面板（玩家可移动） */
    public enum Panel { NONE, COLLECTION }

    private static final float MESSAGE_SECONDS = 2.5f;
    private static final float SLOT_SIZE = 44f;
    private static final float SLOT_GAP = 6f;

    private static final Color PANEL_BG = new Color(0.10f, 0.08f, 0.12f, 0.85f);
    private static final Color SLOT_LOCKED = new Color(0.15f, 0.13f, 0.16f, 0.75f);
    private static final Color SLOT_OWNED = new Color(0.35f, 0.55f, 0.60f, 0.90f);
    private static final Color SLOT_SELECTED = new Color(1.00f, 0.82f, 0.48f, 1.00f);

    private final OrthographicCamera camera = new OrthographicCamera();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout layout = new GlyphLayout();
    private final Color tint = new Color();
    private int screenWidth, screenHeight;

    private Panel panel = Panel.NONE;
    private String message;
    private float messageTimer;

    // 交互提示（头顶，屏幕坐标）与小地图
    private String promptText;
    private float promptX, promptY;
    private Minimap minimap;
    private boolean minimapVisible;
    private float playerWorldX, playerWorldY;
    private float uiTime;

    public Hud(int screenWidth, int screenHeight) {
        font.setUseIntegerPositions(true);
        resize(screenWidth, screenHeight);
    }

    public void resize(int width, int height) {
        screenWidth = width;
        screenHeight = height;
        camera.setToOrtho(false, width, height);
    }

    public void update(float delta) {
        uiTime += delta;
        if (messageTimer > 0f) messageTimer -= delta;
    }

    /** 交互提示：text 为 null 则不显示；(screenX, screenY) 是文字底边中点（屏幕像素，y 向上）。 */
    public void setPrompt(String text, float screenX, float screenY) {
        promptText = text;
        promptX = screenX;
        promptY = screenY;
    }

    /** 小地图需要地图数据（建一次贴图）；玩家位置每帧更新。 */
    public void setMap(IslandMap map) {
        if (minimap != null) minimap.dispose();
        minimap = new Minimap(map);
    }

    public void setPlayerWorldPos(float x, float y) {
        playerWorldX = x;
        playerWorldY = y;
    }

    public boolean isMinimapVisible() { return minimapVisible; }
    public void toggleMinimap() { minimapVisible = !minimapVisible; }
    public void closeMinimap() { minimapVisible = false; }

    /** 底部提示消息（覆盖上一条） */
    public void showMessage(String text) {
        message = text;
        messageTimer = MESSAGE_SECONDS;
    }

    public Panel getPanel() { return panel; }
    public boolean isPanelOpen() { return panel != Panel.NONE; }
    public void openPanel(Panel p) { panel = p == null ? Panel.NONE : p; }
    public void closePanel() { panel = Panel.NONE; }
    public void togglePanel(Panel p) { panel = panel == p ? Panel.NONE : p; }

    public void render(SpriteBatch batch, GameClock clock, ToolBelt tools, CollectionState collection) {
        Texture px = Pixel.get();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        // 1) 昼夜色调（全屏），先画，后面的 UI 不受影响
        clock.getTint(tint);
        if (tint.a > 0.001f) {
            batch.setColor(tint);
            batch.draw(px, 0, 0, screenWidth, screenHeight);
        }

        // 2) 左上角信息
        batch.setColor(Color.WHITE);
        font.setColor(Color.WHITE);
        font.draw(batch, clock.format(), 12, screenHeight - 12);
        font.draw(batch, "Collection " + collection.getOwnedCount() + "/" + CollectibleCategory.totalPlanned()
                + "   Photos " + collection.getPhotos().size(), 12, screenHeight - 32);

        // 3) 底部道具栏
        drawToolbar(batch, px, tools);

        // 4) 面板
        if (panel == Panel.COLLECTION) drawCollectionPanel(batch, px, collection);

        // 4b) 小地图（不阻挡移动）
        if (minimapVisible && minimap != null) {
            minimap.render(batch, font, px, screenWidth, screenHeight, playerWorldX, playerWorldY, uiTime);
        }

        // 4c) 头顶交互提示 "E: ..."
        if (promptText != null) drawPrompt(batch, px);

        // 5) 提示消息
        if (message != null && messageTimer > 0f) {
            float a = Math.min(1f, messageTimer / 0.5f);
            font.setColor(1f, 1f, 1f, a);
            layout.setText(font, message);
            font.draw(batch, message, snap((screenWidth - layout.width) / 2f), SLOT_SIZE + 44f);
            font.setColor(Color.WHITE);
        }

        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void drawPrompt(SpriteBatch batch, Texture px) {
        String text = "E: " + promptText;
        layout.setText(font, text);
        float w = layout.width + 12f, h = layout.height + 10f;
        float x = Math.max(8f, Math.min(screenWidth - w - 8f, snap(promptX - w / 2f)));
        float y = Math.max(SLOT_SIZE + 80f, Math.min(screenHeight - h - 8f, snap(promptY)));
        batch.setColor(0.08f, 0.07f, 0.10f, 0.85f);
        batch.draw(px, x, y, w, h);
        batch.setColor(1f, 0.82f, 0.48f, 1f);
        batch.draw(px, x, y, w, 2f);   // 底部橙黄警示线
        batch.setColor(Color.WHITE);
        font.setColor(Color.WHITE);
        font.draw(batch, text, x + 6f, y + h - 5f);
    }

    private void drawToolbar(SpriteBatch batch, Texture px, ToolBelt tools) {
        ToolType[] all = ToolType.values();
        float totalW = all.length * SLOT_SIZE + (all.length - 1) * SLOT_GAP;
        float x0 = snap((screenWidth - totalW) / 2f);
        float y0 = 12f;
        for (int i = 0; i < all.length; i++) {
            ToolType t = all[i];
            float x = x0 + i * (SLOT_SIZE + SLOT_GAP);
            boolean owned = tools.has(t);
            if (t == tools.getSelected()) {
                batch.setColor(SLOT_SELECTED);
                batch.draw(px, x - 2, y0 - 2, SLOT_SIZE + 4, SLOT_SIZE + 4);
            }
            batch.setColor(owned ? SLOT_OWNED : SLOT_LOCKED);
            batch.draw(px, x, y0, SLOT_SIZE, SLOT_SIZE);
            batch.setColor(Color.WHITE);
            font.setColor(owned ? Color.WHITE : Color.GRAY);
            font.draw(batch, String.valueOf(t.slot), x + 4, y0 + SLOT_SIZE - 4);
            font.draw(batch, owned ? abbreviation(t) : "?", x + 4, y0 + 18);
        }
        font.setColor(Color.WHITE);
        ToolType sel = tools.getSelected();
        String label = sel == null ? "No tools yet" : sel.displayName;
        layout.setText(font, label);
        font.draw(batch, label, snap((screenWidth - layout.width) / 2f), y0 + SLOT_SIZE + 20);
    }

    private static String abbreviation(ToolType t) {
        return switch (t) {
            case METAL_DETECTOR -> "DET";
            case CLIMBING_ROPE -> "ROPE";
            case DIVING_GEAR -> "DIVE";
            case HEADLAMP -> "LAMP";
            case CAMERA -> "CAM";
        };
    }

    private void drawCollectionPanel(SpriteBatch batch, Texture px, CollectionState collection) {
        float w = Math.min(720f, screenWidth - 80f);
        float h = Math.min(440f, screenHeight - 160f);
        float x = snap((screenWidth - w) / 2f);
        float y = snap((screenHeight - h) / 2f + 30f);
        batch.setColor(PANEL_BG);
        batch.draw(px, x, y, w, h);
        batch.setColor(Color.WHITE);

        float ty = y + h - 16;
        font.draw(batch, "COLLECTION  (Tab / I / Esc to close)", x + 16, ty);
        ty -= 30;
        for (CollectibleCategory c : CollectibleCategory.values()) {
            font.draw(batch, c.displayName + "   0/" + c.plannedCount, x + 16, ty);   // 批2 接入真实计数与图鉴格子
            ty -= 22;
        }
        font.draw(batch, "Owned: " + collection.getOwnedCount() + "   Photos: " + collection.getPhotos().size(),
                x + 16, ty - 8);
    }

    private static float snap(float v) {
        return Math.round(v);
    }

    public void dispose() {
        if (minimap != null) minimap.dispose();
        font.dispose();
    }
}
