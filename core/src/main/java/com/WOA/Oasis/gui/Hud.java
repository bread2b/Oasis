package com.WOA.Oasis.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;

import java.util.ArrayDeque;
import java.util.List;

import com.WOA.Oasis.art.ArtPaths;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.island.GameClock;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.tools.ToolBelt;
import com.WOA.Oasis.tools.ToolSystem;
import com.WOA.Oasis.tools.ToolType;

/**
 * 屏幕空间 UI。
 *
 * 复用旧 Hud 的骨架：独立的屏幕坐标相机、先画“光照层”再画 UI（UI 不被染色）、像素对齐、底部提示消息。
 * 批3：
 * - 光照层（{@link #setLighting}）：昼夜色调 / 洞穴黑暗 / 水下色调，头灯开着时在玩家处挖一个光圈（径向渐变贴图 + 四周实心块）；
 * - 道具栏用 ui_c/toolbar.png（截前 5 格）+ ui_c/slot_select.png，图标见 {@link ToolIcons}，未获得=暗剪影 + “?”，新道具闪烁；
 * - 金属探测器信号表（手持时显示，LCD 风格 10 段，颜色随强度从绿到红，指示灯闪烁频率随强度变快）；
 * - 氧气条（沉船舱室里）、左上角“目标”一行（教程引导）、相册面板（P）。
 * 批4：收藏计数带百分比并在新获得时闪一下；手推车状态行；里程碑大字横幅（集齐地点 / 类别 / 30/30）。
 * 批6：操作说明 / 目标链面板（H，{@link HelpPanel}，新开局自动打开一次）；右下角常驻 “H Help” 提示；道具栏用热带调色版 ui_c。
 */
public class Hud {

    /** 面板种类；NONE = 没有打开任何面板（玩家可移动） */
    public enum Panel { NONE, COLLECTION, PHOTOS, DISPLAY, HELP }

    private static final float MESSAGE_SECONDS = 2.5f;
    private static final int BAR_SCALE = 2;
    /** toolbar.png：每格 40px（含 2px 边），截前 5 格 = 202x42 */
    private static final int SLOT_PITCH = 40, BAR_W = 202, BAR_H = 42;
    private static final float BAR_Y = 8f;
    private static final float BAR_TOP = BAR_Y + BAR_H * BAR_SCALE;

    private static final Color ACCENT = new Color(1.00f, 0.82f, 0.48f, 1.00f);
    private static final Color TEXT_DIM = new Color(0.75f, 0.73f, 0.78f, 1f);

    private final OrthographicCamera camera = new OrthographicCamera();
    private final BitmapFont font = new BitmapFont();
    private final GlyphLayout layout = new GlyphLayout();
    private int screenWidth, screenHeight;

    private final Texture toolbarTex;
    private final TextureRegion toolbarRegion;
    private final Texture slotSelectTex;
    /** 径向渐变：中心透明，边缘不透明（光圈） */
    private final Texture lightHole;

    private Panel panel = Panel.NONE;
    private String message;
    private float messageTimer;
    /** 排队等待显示的消息（道具获得 → 下一步线索 这类连续提示），{text, seconds} */
    private final ArrayDeque<Object[]> messageQueue = new ArrayDeque<>();
    private float flashAlpha;

    // 交互提示（头顶，屏幕坐标）与小地图
    private String promptText;
    private float promptX, promptY;
    private Minimap minimap;
    private boolean minimapVisible;
    private boolean minimapAvailable = true;
    private boolean vaultRevealed;
    private float playerWorldX, playerWorldY;
    private float uiTime;
    private final CodexPanel codex = new CodexPanel();
    private final PhotoAlbumPanel album = new PhotoAlbumPanel();
    private final DisplayPanel displayPanel = new DisplayPanel();
    private final HelpPanel helpPanel = new HelpPanel();
    private List<ToolSystem.GoalStep> goalChain;

    // 光照层
    private final Color lightTint = new Color(0, 0, 0, 0);
    private float holeX, holeY, holeR;
    private float fade;

    // 道具链 UI 状态
    private String objective;
    private String areaLabel;
    private boolean detectorVisible;
    private float detectorSignal;
    private float oxygen = -1f;
    private ToolType flashTool;
    private float flashTimer;

    // 批4：手推车状态、里程碑横幅（集齐地点/类别/全部）
    private String cartStatus;
    private String bannerTitle, bannerSub;
    private float bannerTimer, bannerSeconds;
    private boolean bannerGold;
    private final ArrayDeque<Object[]> bannerQueue = new ArrayDeque<>();
    private float countPulse;

    public Hud(int screenWidth, int screenHeight) {
        font.setUseIntegerPositions(true);
        // 批6：ui_c 的道具栏/选中框按热带调色板重新着色后的版本（tools/collectathon/recolor.py），缺失时用 ui_c 原图
        toolbarTex = new Texture(Gdx.files.internal(firstExisting(ArtPaths.TOOLBAR, "ui_c/toolbar.png")));
        toolbarTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        toolbarRegion = new TextureRegion(toolbarTex, 0, 0, BAR_W, BAR_H);
        slotSelectTex = new Texture(Gdx.files.internal(firstExisting(ArtPaths.SLOT_SELECT, "ui_c/slot_select.png")));
        slotSelectTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        lightHole = buildLightHole(128);
        resize(screenWidth, screenHeight);
    }

    /** 批6 正式图存在就用，否则退回旧资产 */
    static String firstExisting(String preferred, String fallback) {
        return Gdx.files.internal(preferred).exists() ? preferred : fallback;
    }

    /** 径向渐变贴图：r < 0.45 全透明，0.45..1 平滑过渡到不透明，r >= 1 不透明 */
    private static Texture buildLightHole(int size) {
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        float c = (size - 1) / 2f;
        for (int x = 0; x < size; x++) {
            for (int y = 0; y < size; y++) {
                float r = (float) Math.sqrt((x - c) * (x - c) + (y - c) * (y - c)) / c;
                float t = MathUtils.clamp((r - 0.45f) / 0.55f, 0f, 1f);
                float a = t * t * (3 - 2 * t);
                pm.setColor(1f, 1f, 1f, a);
                pm.drawPixel(x, y);
            }
        }
        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return t;
    }

    public void resize(int width, int height) {
        screenWidth = width;
        screenHeight = height;
        camera.setToOrtho(false, width, height);
    }

    public void update(float delta) {
        uiTime += delta;
        if (messageTimer > 0f) messageTimer -= delta;
        if (messageTimer <= 0f && !messageQueue.isEmpty()) {
            Object[] next = messageQueue.pollFirst();
            message = (String) next[0];
            messageTimer = (Float) next[1];
        }
        if (flashTimer > 0f) flashTimer -= delta;
        if (flashAlpha > 0f) flashAlpha = Math.max(0f, flashAlpha - delta * 4f);
        if (countPulse > 0f) countPulse = Math.max(0f, countPulse - delta);
        if (bannerTimer > 0f) bannerTimer -= delta;
        if (bannerTimer <= 0f && !bannerQueue.isEmpty()) {
            Object[] n = bannerQueue.pollFirst();
            bannerTitle = (String) n[0];
            bannerSub = (String) n[1];
            bannerSeconds = bannerTimer = (Float) n[2];
            bannerGold = (Boolean) n[3];
        }
    }

    /**
     * 屏幕中上方的大字横幅（集齐地点/类别/全部收藏时），排队依次显示。
     * @param gold 金色（30/30 完成）否则橙黄
     */
    public void queueBanner(String title, String subtitle, float seconds, boolean gold) {
        bannerQueue.addLast(new Object[]{title, subtitle, seconds, gold});
    }

    /** 收藏计数跳一下（新获得时） */
    public void pulseCount() { countPulse = 0.8f; }

    /** 手推车状态行（左上，目标行下面）；null = 不显示 */
    public void setCartStatus(String text) { cartStatus = text; }

    /** 手推车在主岛上的位置（小地图标记）；NaN = 不在主岛 */
    public void setCartMapPos(float x, float y) { cartMapX = x; cartMapY = y; }
    private float cartMapX = Float.NaN, cartMapY = Float.NaN;

    /** 交互提示：text 为 null 则不显示（完整文字，如 "E: Open crate"，可多行）；(screenX, screenY) 是底边中点。 */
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
    /** 内景里没有岛屿小地图 */
    public void setMinimapAvailable(boolean available) { minimapAvailable = available; }
    public void setVaultRevealed(boolean revealed) { vaultRevealed = revealed; }

    /** 底部提示消息（立即显示，覆盖当前这一条；排队中的消息随后照常显示） */
    public void showMessage(String text) {
        showMessage(text, MESSAGE_SECONDS);
    }

    public void showMessage(String text, float seconds) {
        message = text;
        messageTimer = seconds;
    }

    /** 排队：当前没有消息就立即显示，否则等前面的显示完 */
    public void queueMessage(String text, float seconds) {
        if (messageTimer <= 0f && messageQueue.isEmpty()) showMessage(text, seconds);
        else messageQueue.addLast(new Object[]{text, seconds});
    }

    /** 插队：立即显示，当前这一条（若还在显示）放回队首稍后重新显示 */
    public void pushMessage(String text, float seconds) {
        if (message != null && messageTimer > 0f) messageQueue.addFirst(new Object[]{message, Math.max(2.5f, messageTimer)});
        showMessage(text, seconds);
    }

    /** 照相机快门白闪 */
    public void cameraFlash() { flashAlpha = 0.8f; }

    /**
     * 光照层：tint（rgb = 颜色，a = 暗度）铺满屏幕；holeR > 0 时在 (holeX, holeY)（屏幕像素）留一个半径 holeR 的光圈。
     */
    public void setLighting(Color tint, float holeX, float holeY, float holeR) {
        lightTint.set(tint);
        this.holeX = holeX;
        this.holeY = holeY;
        this.holeR = holeR;
    }

    /** 场景切换的黑场 0..1 */
    public void setFade(float alpha) { fade = alpha; }

    public void setObjective(String text) { objective = text; }
    /** 内景名（屏幕上方居中），null = 不显示 */
    public void setAreaLabel(String text) { areaLabel = text; }
    public void setDetector(boolean visible, float signal) { detectorVisible = visible; detectorSignal = signal; }
    /** 氧气 0..1；负数 = 不显示 */
    public void setOxygen(float fraction) { oxygen = fraction; }
    /** 新获得的道具在道具栏里闪一会儿 */
    public void flashTool(ToolType t) { flashTool = t; flashTimer = 3f; }

    public Panel getPanel() { return panel; }
    public boolean isPanelOpen() { return panel != Panel.NONE; }
    public void openPanel(Panel p) { panel = p == null ? Panel.NONE : p; }
    public void closePanel() {
        panel = Panel.NONE;
        helpPanel.setWelcome(false);
    }
    /** 面板打开时的键盘输入（选择/切页签）；由 GameScreen 每帧调用 */
    public void handlePanelInput(CollectionState collection) {
        if (panel == Panel.COLLECTION) codex.handleInput(collection);
        if (panel == Panel.DISPLAY) displayPanel.handleInput(collection);
    }

    /** 收藏室展位面板（批5）：空展位的选择列表 */
    public void openDisplayPick(com.WOA.Oasis.collect.DisplaySlot slot, java.util.List<com.WOA.Oasis.collect.CollectibleDef> candidates) {
        displayPanel.openPick(slot, candidates);
        panel = Panel.DISPLAY;
    }

    /** 收藏室展位面板（批5）：已摆件的详情 / 取下 */
    public void openDisplayDetail(com.WOA.Oasis.collect.DisplaySlot slot, String collectibleId) {
        displayPanel.openDetail(slot, collectibleId);
        panel = Panel.DISPLAY;
    }

    /** 取走展位面板发出的放置/取下请求；没有返回 null */
    public DisplayPanel.Request pollDisplayRequest() {
        return displayPanel.poll();
    }

    public void togglePanel(Panel p) {
        panel = panel == p ? Panel.NONE : p;
        if (panel != Panel.HELP) helpPanel.setWelcome(false);
    }

    /** 新开局：以欢迎页打开操作说明 / 目标链面板 */
    public void openWelcome() {
        helpPanel.setWelcome(true);
        panel = Panel.HELP;
    }

    /** 目标链（面板打开时 GameScreen 每帧更新） */
    public void setGoalChain(List<ToolSystem.GoalStep> chain) { goalChain = chain; }

    public void render(SpriteBatch batch, GameClock clock, ToolBelt tools, CollectionState collection) {
        Texture px = Pixel.get();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        // 1) 光照层（全屏），先画，后面的 UI 不受影响
        drawLighting(batch, px);
        if (fade > 0.001f) {
            batch.setColor(0f, 0f, 0f, fade);
            batch.draw(px, 0, 0, screenWidth, screenHeight);
        }
        if (flashAlpha > 0.001f) {
            batch.setColor(1f, 1f, 1f, flashAlpha);
            batch.draw(px, 0, 0, screenWidth, screenHeight);
        }

        // 2) 左上角信息：时钟、收藏计数、目标
        batch.setColor(Color.WHITE);
        font.setColor(Color.WHITE);
        font.draw(batch, clock.format(), 12, screenHeight - 12);
        batch.setColor(1f, 0.82f, 0.48f, 1f);
        batch.draw(px, 12, screenHeight - 46, 14, 14);
        batch.setColor(0.18f, 0.14f, 0.20f, 1f);
        batch.draw(px, 14, screenHeight - 44, 10, 10);
        batch.setColor(1f, 0.82f, 0.48f, 1f);
        batch.draw(px, 17, screenHeight - 41, 4, 4);
        batch.setColor(Color.WHITE);
        if (countPulse > 0f && ((int) (countPulse * 8f) & 1) == 0) font.setColor(ACCENT);
        font.draw(batch, collection.getOwnedCount() + "/" + collection.getTotalCount()
                + " (" + collection.getCompletionPercent() + "%)"
                + "   Photos " + collection.getPhotos().size() + "   Clues " + collection.getCluePhotoCount() + "/3"
                + (collection.getDisplay().count() > 0 ? "   Displayed " + collection.getDisplay().count() + "/" + collection.getTotalCount() : ""),
                32, screenHeight - 32);
        font.setColor(Color.WHITE);
        if (objective != null) {
            font.setColor(ACCENT);
            font.draw(batch, "GOAL", 12, screenHeight - 58);
            font.setColor(Color.WHITE);
            font.draw(batch, objective, 56, screenHeight - 58);
        }
        if (cartStatus != null) {
            font.setColor(ACCENT);
            font.draw(batch, "CART", 12, screenHeight - 78);
            font.setColor(Color.WHITE);
            font.draw(batch, cartStatus, 56, screenHeight - 78);
        }
        if (bannerTimer > 0f && bannerTitle != null) drawBanner(batch, px);
        if (areaLabel != null) {
            layout.setText(font, areaLabel);
            font.setColor(ACCENT);
            font.draw(batch, areaLabel, snap((screenWidth - layout.width) / 2f), screenHeight - 12);
            font.setColor(Color.WHITE);
        }
        if (oxygen >= 0f) drawOxygen(batch, px);

        // 3) 底部道具栏 + 探测器
        drawToolbar(batch, px, tools);
        if (detectorVisible) drawDetector(batch, px);

        // 4) 面板
        if (panel == Panel.COLLECTION) codex.render(batch, font, px, collection, screenWidth, screenHeight);
        if (panel == Panel.DISPLAY) displayPanel.render(batch, font, px, collection, screenWidth, screenHeight);
        if (panel == Panel.PHOTOS) album.render(batch, font, px, collection, tools.has(ToolType.CAMERA), screenWidth, screenHeight);
        if (panel == Panel.HELP) helpPanel.render(batch, font, px, goalChain, screenWidth, screenHeight);
        if (panel == Panel.NONE) {   // 常驻小提示：H 打开操作说明
            font.getData().setScale(0.85f);
            font.setColor(TEXT_DIM);
            layout.setText(font, "H  Help & goals");
            font.draw(batch, "H  Help & goals", screenWidth - layout.width - 12, BAR_Y + 18);
            font.getData().setScale(1f);
            font.setColor(Color.WHITE);
        }

        // 4b) 小地图（不阻挡移动；内景里没有）
        if (minimapVisible && minimap != null) {
            if (minimapAvailable) {
                minimap.render(batch, font, px, screenWidth, screenHeight, playerWorldX, playerWorldY, uiTime, vaultRevealed,
                        cartMapX, cartMapY);
            } else {
                font.setColor(TEXT_DIM);
                font.draw(batch, "No map here (M)", screenWidth - 140, screenHeight - 60);
                font.setColor(Color.WHITE);
            }
        }

        // 4c) 头顶交互提示
        if (promptText != null && panel == Panel.NONE) drawPrompt(batch, px);

        // 5) 提示消息
        if (message != null && messageTimer > 0f) {
            float a = Math.min(1f, messageTimer / 0.5f);
            layout.setText(font, message);
            float mx = snap((screenWidth - layout.width) / 2f), my = BAR_TOP + 46f;
            batch.setColor(0.05f, 0.04f, 0.07f, 0.55f * a);
            batch.draw(px, mx - 8, my - layout.height - 6, layout.width + 16, layout.height + 12);
            font.setColor(1f, 1f, 1f, a);
            font.draw(batch, message, mx, my);
            font.setColor(Color.WHITE);
        }

        batch.setColor(Color.WHITE);
        batch.end();
    }

    private void drawLighting(SpriteBatch batch, Texture px) {
        if (lightTint.a <= 0.001f) return;
        batch.setColor(lightTint);
        if (holeR <= 0f) {
            batch.draw(px, 0, 0, screenWidth, screenHeight);
            return;
        }
        float x0 = holeX - holeR, y0 = holeY - holeR, d = holeR * 2f;
        batch.draw(lightHole, x0, y0, d, d);
        // 光圈方块四周
        batch.draw(px, 0, 0, Math.max(0, x0), screenHeight);                                  // 左
        batch.draw(px, x0 + d, 0, Math.max(0, screenWidth - x0 - d), screenHeight);           // 右
        batch.draw(px, x0, 0, d, Math.max(0, y0));                                             // 下
        batch.draw(px, x0, y0 + d, d, Math.max(0, screenHeight - y0 - d));                     // 上
        batch.setColor(Color.WHITE);
    }

    private void drawPrompt(SpriteBatch batch, Texture px) {
        layout.setText(font, promptText);
        float w = layout.width + 12f, h = layout.height + 10f;
        float x = Math.max(8f, Math.min(screenWidth - w - 8f, snap(promptX - w / 2f)));
        float y = Math.max(BAR_TOP + 70f, Math.min(screenHeight - h - 8f, snap(promptY)));
        batch.setColor(0.08f, 0.07f, 0.10f, 0.85f);
        batch.draw(px, x, y, w, h);
        batch.setColor(1f, 0.82f, 0.48f, 1f);
        batch.draw(px, x, y, w, 2f);   // 底部橙黄警示线
        batch.setColor(Color.WHITE);
        font.setColor(Color.WHITE);
        font.draw(batch, promptText, x + 6f, y + h - 5f);
    }

    private void drawToolbar(SpriteBatch batch, Texture px, ToolBelt tools) {
        int s = BAR_SCALE;
        float x0 = snap((screenWidth - BAR_W * s) / 2f), y0 = BAR_Y;
        batch.setColor(Color.WHITE);
        batch.draw(toolbarRegion, x0, y0, BAR_W * s, BAR_H * s);

        ToolType[] all = ToolType.values();
        for (int i = 0; i < all.length; i++) {
            ToolType t = all[i];
            float sx = x0 + (2 + i * SLOT_PITCH) * s, sy = y0 + 2 * s, inner = (SLOT_PITCH - 2) * s;
            boolean owned = tools.has(t);
            boolean flashing = t == flashTool && flashTimer > 0f && ((int) (flashTimer * 6f) & 1) == 0;
            if (flashing) {
                batch.setColor(1f, 0.9f, 0.5f, 0.45f);
                batch.draw(px, sx, sy, inner, inner);
            }
            ToolIcons.draw(batch, px, t, sx + 14, sy + 18, 48, !owned);
            font.setColor(owned ? Color.WHITE : Color.GRAY);
            font.draw(batch, String.valueOf(t.slot), sx + 4, sy + inner - 4);
            font.getData().setScale(0.8f);
            layout.setText(font, owned ? t.abbrev : "?");
            font.draw(batch, owned ? t.abbrev : "?", snap(sx + (inner - layout.width) / 2f), sy + 14);
            font.getData().setScale(1f);
            if (t == ToolType.HEADLAMP && tools.isHeadlampOn()) {   // 头灯亮着：右上角亮点
                batch.setColor(1f, 0.95f, 0.5f, 1f);
                batch.draw(px, sx + inner - 12, sy + inner - 12, 8, 8);
            }
            if (t == tools.getSelected()) {
                batch.setColor(Color.WHITE);
                batch.draw(slotSelectTex, x0 + (1 + i * SLOT_PITCH) * s, y0 + s, SLOT_PITCH * s, SLOT_PITCH * s);
            }
        }
        batch.setColor(Color.WHITE);
        font.setColor(Color.WHITE);
        ToolType sel = tools.getSelected();
        String label = sel == null ? "No tools yet - check the tool shed"
                : sel.displayName + (sel == ToolType.HEADLAMP ? (tools.isHeadlampOn() ? "  [ON]" : "  [OFF]") : "");
        layout.setText(font, label);
        font.draw(batch, label, snap((screenWidth - layout.width) / 2f), BAR_TOP + 18);
    }

    /** 探测器信号表：LCD 面板 + 10 段 + 指示灯 + 文字 */
    private void drawDetector(SpriteBatch batch, Texture px) {
        float w = 232, h = 74, x = snap((screenWidth - BAR_W * BAR_SCALE) / 2f) - w - 16, y = BAR_Y + 6;
        if (x < 8) { x = 8; y = BAR_TOP + 70; }
        batch.setColor(0.85f, 0.82f, 0.74f, 1f);                     // 米灰塑料外壳
        batch.draw(px, x, y, w, h);
        batch.setColor(0.95f, 0.70f, 0.20f, 1f);
        batch.draw(px, x, y + h - 4, w, 4);
        batch.setColor(0.16f, 0.22f, 0.16f, 1f);                     // LCD
        batch.draw(px, x + 8, y + 8, w - 16, h - 20);

        float sig = detectorSignal;
        int lit = sig <= 0f ? 0 : Math.max(1, (int) Math.ceil(sig * 10f));
        float segW = 14, segGap = 3, sx = x + 14, sy = y + 30;
        for (int i = 0; i < 10; i++) {
            float t = i / 9f;
            if (i < lit) batch.setColor(Math.min(1f, 0.25f + t * 1.5f), Math.min(1f, 1.6f - t * 1.2f), 0.2f, 1f);
            else batch.setColor(0.22f, 0.30f, 0.22f, 1f);
            float segH = 8 + i * 2.2f;
            batch.draw(px, sx + i * (segW + segGap), sy, segW, segH);
        }
        // 指示灯：闪烁频率随信号变快
        boolean ready = sig >= ToolSystem.DIG_READY_SIGNAL;
        float hz = sig <= 0f ? 0f : 1f + sig * 9f;
        boolean on = ready || (hz > 0f && ((int) (uiTime * hz * 2f) & 1) == 0);
        if (!on) batch.setColor(0.3f, 0.25f, 0.2f, 1f);
        else if (ready) batch.setColor(1f, 0.3f, 0.2f, 1f);
        else batch.setColor(1f, 0.85f, 0.2f, 1f);
        batch.draw(px, x + w - 26, y + h - 14 - 8, 10, 10);

        font.getData().setScale(0.85f);
        font.setColor(0.55f, 0.95f, 0.55f, 1f);
        String txt = sig <= 0f ? "NO SIGNAL" : ready ? "DIG HERE  [F]" : "SIGNAL " + Math.round(sig * 100f) + "%";
        font.draw(batch, txt, x + 14, y + 24);
        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
        batch.setColor(Color.WHITE);
    }

    private void drawBanner(SpriteBatch batch, Texture px) {
        float age = bannerSeconds - bannerTimer;
        float a = Math.min(1f, Math.min(age / 0.3f, bannerTimer / 0.5f));
        font.getData().setScale(2f);
        layout.setText(font, bannerTitle);
        float tw = layout.width, th = layout.height;
        font.getData().setScale(1f);
        float sw = 0f;
        if (bannerSub != null) { layout.setText(font, bannerSub); sw = layout.width; }
        float w = Math.max(tw, sw) + 40f, h = th + (bannerSub != null ? 34f : 20f);
        float x = snap((screenWidth - w) / 2f), y = snap(screenHeight * 0.68f);
        batch.setColor(0.06f, 0.05f, 0.08f, 0.82f * a);
        batch.draw(px, x, y, w, h);
        if (bannerGold) batch.setColor(1f, 0.85f, 0.3f, a);
        else batch.setColor(0.95f, 0.65f, 0.25f, a);
        batch.draw(px, x, y, w, 3f);
        batch.draw(px, x, y + h - 3f, w, 3f);
        font.getData().setScale(2f);
        if (bannerGold) font.setColor(1f, 0.88f, 0.35f, a);
        else font.setColor(1f, 0.82f, 0.48f, a);
        font.draw(batch, bannerTitle, snap((screenWidth - tw) / 2f), y + h - 10f);
        font.getData().setScale(1f);
        if (bannerSub != null) {
            font.setColor(1f, 1f, 1f, a);
            font.draw(batch, bannerSub, snap((screenWidth - sw) / 2f), y + 18f);
        }
        font.setColor(Color.WHITE);
        batch.setColor(Color.WHITE);
    }

    private void drawOxygen(SpriteBatch batch, Texture px) {
        float w = 220, h = 12, x = snap((screenWidth - w) / 2f), y = screenHeight - 46;
        batch.setColor(0.05f, 0.08f, 0.12f, 0.85f);
        batch.draw(px, x - 3, y - 3, w + 6, h + 6);
        boolean low = oxygen < 0.25f;
        if (low && ((int) (uiTime * 4f) & 1) == 0) batch.setColor(1f, 0.35f, 0.3f, 1f);
        else batch.setColor(0.45f, 0.85f, 1f, 1f);
        batch.draw(px, x, y, w * MathUtils.clamp(oxygen, 0f, 1f), h);
        font.setColor(Color.WHITE);
        font.draw(batch, "O2", x - 28, y + h);
        batch.setColor(Color.WHITE);
    }

    private static float snap(float v) {
        return Math.round(v);
    }

    public void dispose() {
        if (minimap != null) minimap.dispose();
        toolbarTex.dispose();
        slotSelectTex.dispose();
        lightHole.dispose();
        font.dispose();
    }
}
