package com.WOA.Oasis;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import com.WOA.Oasis.collect.AcquisitionRecord;
import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.gui.CodexPanel;
import com.WOA.Oasis.gui.FloatingTexts;
import com.WOA.Oasis.gui.Hud;
import com.WOA.Oasis.gui.Pixel;
import com.WOA.Oasis.interact.Interactable;
import com.WOA.Oasis.interact.InteractionContext;
import com.WOA.Oasis.interact.InteractionSystem;
import com.WOA.Oasis.interact.IslandInteractables;
import com.WOA.Oasis.island.GameClock;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.IslandRenderer;
import com.WOA.Oasis.island.MoveAbilities;
import com.badlogic.gdx.math.Rectangle;
import java.util.List;
import com.WOA.Oasis.save.SaveManager;
import com.WOA.Oasis.tools.ToolBelt;
import com.WOA.Oasis.tools.ToolType;

/**
 * 主游戏画面：持有全部核心状态对象，负责输入分发、固定步长更新、渲染顺序。
 *
 * 核心对象：IslandMap（岛屿）、Player（移动/动画）、ToolBelt（5 种道具）、CollectionState（收藏/照片/展示）、
 * GameClock（昼夜）、Hud（屏幕 UI）。后续批次在这些对象上长功能，GameScreen 只做编排。
 *
 * 操作（定版）：WASD 移动，E 交互，F 使用道具，1–5 切换道具，Tab/I 收藏图鉴，M 小地图（如做），
 * F5 存档，Esc 关闭面板（没有面板时退出游戏——批0 临时行为，以后改为暂停菜单）。
 */
public class GameScreen implements Screen {

    /** 世界视口（世界像素）：640x360 在 1280x720 窗口下正好 2 倍整数缩放 */
    private static final float VIEW_W = 640f, VIEW_H = 360f;
    private static final float FIXED_STEP = 1f / 60f;
    /** 调试键开关：默认关闭，-Doasis.debug=true 才启用（F9 = 获得下一件收藏品） */
    private static final boolean DEBUG_KEYS = Boolean.getBoolean("oasis.debug");

    private final MainGame game;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new ExtendViewport(VIEW_W, VIEW_H, camera);

    private final IslandMap map;
    private final IslandRenderer renderer;
    private final InteractionSystem interactions;
    private final Player player;
    private final ToolBelt tools = new ToolBelt();
    private final CollectionState collection = new CollectionState();
    private final GameClock clock = new GameClock();
    private final Hud hud;

    private float accumulator = 0f;
    private final Rectangle tmpBox = new Rectangle();

    /** 交互动作可用的游戏状态 */
    private final InteractionContext interactionContext = new InteractionContext() {
        @Override public void message(String text) { hud.showMessage(text); }
        @Override public ToolBelt tools() { return tools; }
        @Override public CollectionState collection() { return collection; }
        @Override public boolean acquire(String id, String locationId, String method) {
            return acquireCollectible(id, locationId, method);
        }
    };

    public GameScreen(MainGame game) {
        this.game = game;

        map = IslandMap.generate();
        renderer = new IslandRenderer(map, Pixel.get());
        interactions = IslandInteractables.build(map);
        player = new Player(map.getSpawnX(), map.getSpawnY());
        hud = new Hud(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        hud.setMap(map);

        // 有 collectathon 存档就读；旧农场存档 save.json 不碰
        if (SaveManager.exists()) {
            boolean loaded = SaveManager.load(player, map, clock, tools, collection);
            if (!loaded) resetNewGame();
            hud.showMessage(loaded ? "Save loaded" : "Save damaged (backed up as .bad) - new game");
        } else {
            resetNewGame();
            hud.showMessage("Welcome to the island");
        }
        // 旧存档（批0 的占位地图）的位置可能落在水里/墙里：回到出生点
        if (map.isBlocked(player.getFootBox(tmpBox), abilities())) {
            player.setPosition(map.getSpawnX(), map.getSpawnY(), map);
        }
        snapCamera();
    }

    /**
     * 当前移动能力。批3：按 ToolBelt 返回（潜水装备 → canDive，攀爬绳 → canClimb）；
     * 批1 恒为 NONE，深水与悬崖锚点不可进入。
     */
    private MoveAbilities abilities() {
        return MoveAbilities.NONE;
    }

    /** 新开局状态。批3：金属探测器改为在房子工具棚里拾取，不再开局直接给。 */
    private void resetNewGame() {
        tools.clear();
        collection.clear();
        clock.restore(1, GameClock.START_HOUR / 24f * GameClock.DAY_LENGTH_SECONDS);
        player.setPosition(map.getSpawnX(), map.getSpawnY(), map);
    }

    @Override
    public void render(float delta) {
        handleInput();

        // 固定步长逻辑
        accumulator += Math.min(delta, 0.25f);   // 防止卡顿后一次补太多帧
        while (accumulator >= FIXED_STEP) {
            boolean canMove = !hud.isPanelOpen();
            player.update(map, abilities(), canMove);
            renderer.update(FIXED_STEP);
            clock.update(FIXED_STEP);
            hud.update(FIXED_STEP);
            FloatingTexts.getInstance().update(FIXED_STEP);
            accumulator -= FIXED_STEP;
        }
        updateCamera();

        // 渲染：世界（相机）→ 屏幕 UI
        ScreenUtils.clear(0.06f, 0.18f, 0.28f, 1f);   // 地图外 = 深海色
        viewport.apply();
        game.batch.setProjectionMatrix(camera.combined);
        game.batch.begin();
        renderer.renderTerrain(game.batch, camera);
        renderer.renderEntities(game.batch, camera, List.of(player), clock.getDarkness());
        FloatingTexts.getInstance().render(game.batch);
        game.batch.end();

        updateHudWorldInfo();
        hud.render(game.batch, clock, tools, collection);
    }

    /** 登记收藏品 + 飘字/提示；供 InteractionContext 与调试键使用 */
    private boolean acquireCollectible(String id, String locationId, String method) {
        CollectibleDef def = CollectibleCatalog.get(id);
        if (def == null) return false;
        AcquisitionRecord rec = new AcquisitionRecord(id,
                locationId != null ? locationId : def.location.id,
                method != null ? method : def.method,
                clock.getDay(), clock.getTimeOfDay());
        if (!collection.acquire(id, rec)) return false;
        FloatingTexts.getInstance().add(player.getCenterX() - 24f, player.getY() + Player.SIZE + 10f,
                "+ " + def.name, CodexPanel.rarityColor(def.rarity));
        hud.showMessage("New find: " + def.name + " [" + def.rarity.label + "]  "
                + collection.getOwnedCount() + "/" + collection.getTotalCount());
        return true;
    }

    private void handleInput() {
        // Esc：先关面板/小地图，都没有时退出
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            if (hud.isPanelOpen()) hud.closePanel();
            else if (hud.isMinimapVisible()) hud.closeMinimap();
            else Gdx.app.exit();
            return;
        }

        // M 小地图开关
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) hud.toggleMinimap();

        // Tab / I：背包与收藏图鉴（合一）
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB) || Gdx.input.isKeyJustPressed(Input.Keys.I)) {
            hud.togglePanel(Hud.Panel.COLLECTION);
        }

        // F5 存档
        if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
            hud.showMessage(SaveManager.save(player, clock, tools, collection) ? "Game saved" : "Save failed!");
        }

        // Ctrl+Enter 全屏切换（沿用旧版）
        if ((Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT))
                && Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            if (Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(1280, 720);
            else Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        }

        // 调试：-Doasis.debug=true 启动时 F9 依次获得下一件未获得收藏品，用来验证获取流程/图鉴（批4 接入真实获取后移除）
        if (DEBUG_KEYS && Gdx.input.isKeyJustPressed(Input.Keys.F9)) {
            for (CollectibleDef d : CollectibleCatalog.all()) {
                if (!collection.isOwned(d.id)) {
                    acquireCollectible(d.id, d.location.id, "debug key (F9)");
                    break;
                }
            }
        }

        if (hud.isPanelOpen()) {   // 面板打开：键盘归面板，世界内操作屏蔽
            hud.handlePanelInput(collection);
            return;
        }

        // 1–5 切换道具
        for (int slot = 1; slot <= ToolType.values().length; slot++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_0 + slot)) {
                ToolType t = ToolType.bySlot(slot);
                if (tools.select(t)) hud.showMessage(t.displayName);
                else hud.showMessage("You don't have that tool yet");
            }
        }

        // F 使用当前道具（批3 实现各道具行为）
        if (Gdx.input.isKeyJustPressed(Input.Keys.F)) {
            ToolType t = tools.getSelected();
            if (t == null) {
                hud.showMessage("No tool in hand");
            } else {
                player.playAction();
                hud.showMessage(t.displayName + ": nothing happens (yet)");
            }
        }

        // E 交互：触发玩家附近最近的交互点
        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            Interactable target = interactions.nearest(player.getFootCenterX(), player.getFootCenterY());
            if (target == null) {
                hud.showMessage("Nothing to interact with here");
            } else {
                player.playAction();
                target.trigger(interactionContext);
            }
        }
    }

    /** 每帧把头顶交互提示（世界→屏幕坐标）、玩家位置交给 HUD */
    private void updateHudWorldInfo() {
        hud.setPlayerWorldPos(player.getFootCenterX(), player.getFootCenterY());
        Interactable near = hud.isPanelOpen() ? null : interactions.nearest(player.getFootCenterX(), player.getFootCenterY());
        if (near == null) {
            hud.setPrompt(null, 0, 0);
            return;
        }
        float scale = Gdx.graphics.getWidth() / viewport.getWorldWidth();
        float sx = (player.getCenterX() - (camera.position.x - viewport.getWorldWidth() / 2f)) * scale;
        float sy = (player.getY() + Player.SIZE + 4 - (camera.position.y - viewport.getWorldHeight() / 2f)) * scale;
        hud.setPrompt(near.getPrompt(), sx, sy);
    }

    /** 相机跟随玩家，并限制在地图范围内（地图比视口小时居中）；整数像素对齐 */
    private void updateCamera() {
        float halfW = viewport.getWorldWidth() / 2f;
        float halfH = viewport.getWorldHeight() / 2f;
        float cx = player.getCenterX();
        float cy = player.getCenterY();
        cx = map.getWidthPx() > halfW * 2 ? MathUtils.clamp(cx, halfW, map.getWidthPx() - halfW) : map.getWidthPx() / 2f;
        cy = map.getHeightPx() > halfH * 2 ? MathUtils.clamp(cy, halfH, map.getHeightPx() - halfH) : map.getHeightPx() / 2f;
        camera.position.set(MathUtils.round(cx), MathUtils.round(cy), 0);
        camera.update();
    }

    private void snapCamera() {
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
        updateCamera();
    }

    // ===== 只读访问（供后续系统/调试使用）=====
    public IslandMap getMap() { return map; }
    public Player getPlayer() { return player; }
    public ToolBelt getTools() { return tools; }
    public CollectionState getCollection() { return collection; }
    public GameClock getClock() { return clock; }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, false);
        hud.resize(width, height);
        updateCamera();
    }

    @Override public void show() {}
    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}

    @Override
    public void dispose() {
        player.dispose();
        renderer.dispose();
        hud.dispose();
    }
}
