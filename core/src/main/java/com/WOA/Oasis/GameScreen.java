package com.WOA.Oasis;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import com.WOA.Oasis.collect.AcquisitionRecord;
import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.PhotoSubject;
import com.WOA.Oasis.gui.CodexPanel;
import com.WOA.Oasis.gui.FloatingTexts;
import com.WOA.Oasis.gui.Hud;
import com.WOA.Oasis.gui.Pixel;
import com.WOA.Oasis.interact.Interactable;
import com.WOA.Oasis.interact.InteractionContext;
import com.WOA.Oasis.interact.InteractionSystem;
import com.WOA.Oasis.interact.IslandInteractables;
import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.Critter;
import com.WOA.Oasis.island.GameClock;
import com.WOA.Oasis.island.Gate;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.IslandRenderer;
import com.WOA.Oasis.island.MoveAbilities;
import com.WOA.Oasis.island.Portal;
import com.WOA.Oasis.island.TileType;
import com.WOA.Oasis.island.World;
import com.WOA.Oasis.island.YSorted;
import com.WOA.Oasis.save.SaveManager;
import com.WOA.Oasis.tools.DigSite;
import com.WOA.Oasis.tools.DigSites;
import com.WOA.Oasis.tools.ExplorationState;
import com.WOA.Oasis.tools.ToolBelt;
import com.WOA.Oasis.tools.ToolSystem;
import com.WOA.Oasis.tools.ToolType;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

/**
 * 主游戏画面：持有全部核心状态对象，负责输入分发、固定步长更新、渲染顺序。
 *
 * 核心对象：World（主岛 + 沉船/洞穴内景 + 传送点）、Player（移动/动画）、ToolBelt（5 种道具）、
 * ToolSystem（道具逻辑：能力、探测、挖掘、拍照）、ExplorationState（挖过的点、世界旗标）、
 * CollectionState（收藏/照片/展示）、GameClock（昼夜）、Hud（屏幕 UI）。GameScreen 只做编排与反馈。
 *
 * 操作（定版）：WASD 移动，E 交互，F 使用道具，1–5 切换道具，Tab/I 收藏图鉴，P 相册，M 小地图，
 * F5 存档，Esc 关闭面板（没有面板时退出游戏——批0 临时行为，以后改为暂停菜单）。
 * 道具用法（批3）：探测器手持即自动探测（HUD 信号表），F 挖掘（E 在附近没有交互点时也挖）；
 * 绳：E 在锚点上下攀爬，也可以直接沿锚点走；潜水：被动（可进深水）；头灯：F 开关；相机：F 拍照。
 */
public class GameScreen implements Screen {

    /** 世界视口（世界像素）：640x360 在 1280x720 窗口下正好 2 倍整数缩放 */
    private static final float VIEW_W = 640f, VIEW_H = 360f;
    private static final float FIXED_STEP = 1f / 60f;
    /** 调试键开关：默认关闭，-Doasis.debug=true 才启用（F9 = 获得下一件收藏品） */
    private static final boolean DEBUG_KEYS = Boolean.getBoolean("oasis.debug");

    /** 沉船里一口气能待的秒数（用完自动浮上水面，不惩罚） */
    private static final float OXYGEN_SECONDS = 75f;
    /** 头灯光圈半径（世界像素） */
    private static final float LAMP_RADIUS = 88f;
    private static final float CLIMB_SPEED = 0.6f;
    private static final float FADE_SECONDS = 0.25f;

    private final MainGame game;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final Viewport viewport = new ExtendViewport(VIEW_W, VIEW_H, camera);

    private final World world;
    private AreaId area = AreaId.ISLAND;
    private final IslandRenderer renderer;
    private final EnumMap<AreaId, InteractionSystem> interactions;
    private final Player player;
    private final Critter[] critters;
    private final ToolBelt tools = new ToolBelt();
    private final CollectionState collection = new CollectionState();
    private final ExplorationState exploration = new ExplorationState();
    private final ToolSystem toolSystem;
    private final GameClock clock = new GameClock();
    private final Hud hud;

    private float accumulator = 0f;
    private final Rectangle tmpBox = new Rectangle();
    private final Color tmpTint = new Color();
    private final List<YSorted> entities = new ArrayList<>();
    private final List<GridPoint2> dugTiles = new ArrayList<>();

    // 场景切换（黑场淡出 → 切换 → 淡入）
    private Portal pendingTravel;
    private float fadeT;          // >0 淡出中（计时），<0 淡入中
    private float oxygen = 1f;
    private float bumpCooldown;
    private boolean climbing;
    private boolean climbingUp;

    /** 交互动作可用的游戏状态 */
    private final InteractionContext interactionContext = new InteractionContext() {
        @Override public void message(String text) { hud.showMessage(text, 3.5f); }
        @Override public ToolBelt tools() { return tools; }
        @Override public CollectionState collection() { return collection; }
        @Override public ExplorationState exploration() { return exploration; }
        @Override public boolean acquire(String id, String locationId, String method) {
            return acquireCollectible(id, locationId, method);
        }
        @Override public boolean grantTool(ToolType tool) { return GameScreen.this.grantTool(tool); }
        @Override public void travel(Portal portal) { startTravel(portal); }
        @Override public void climb(boolean up) { startClimb(up); }
    };

    public GameScreen(MainGame game) {
        this.game = game;

        world = World.create();
        renderer = new IslandRenderer(world.island(), Pixel.get());
        critters = Critter.defaults(Pixel.get());
        toolSystem = new ToolSystem(world, tools, collection, exploration, critters);
        interactions = IslandInteractables.build(world, tools, collection);
        player = new Player(world.island().getSpawnX(), world.island().getSpawnY());
        hud = new Hud(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        hud.setMap(world.island());

        // 有 collectathon 存档就读；旧农场存档 save.json 不碰
        boolean newGame = false;
        if (SaveManager.exists()) {
            AreaId loaded = SaveManager.load(player, world, clock, tools, collection, exploration);
            if (loaded == null) {
                resetNewGame();
                newGame = true;
                hud.showMessage("Save damaged (backed up as .bad) - new game");
            } else {
                enterArea(loaded);
                hud.showMessage("Save loaded");
            }
        } else {
            resetNewGame();
            newGame = true;
        }
        // 位置落在障碍里（旧存档、地图改动）：回到该场景的出生点/入口
        if (map().isBlocked(player.getFootBox(tmpBox), abilities())) {
            player.setPosition(map().getSpawnX(), map().getSpawnY(), map());
        }
        if (newGame) {
            hud.queueMessage("Welcome to the island!", 2.5f);
            hud.queueMessage("Your tool shed is just east of the house - grab the Metal Detector (E)", 6f);
        }
        snapCamera();
    }

    private IslandMap map() {
        return world.map(area);
    }

    /** 当前移动能力：按 ToolBelt 返回（潜水装备 → canDive，攀爬绳 → canClimb，头灯 → canSeeDark）。 */
    private MoveAbilities abilities() {
        return toolSystem.abilities();
    }

    /** 新开局状态：没有任何道具，金属探测器在房子工具棚里拾取。 */
    private void resetNewGame() {
        tools.clear();
        collection.clear();
        exploration.clear();
        clock.restore(1, GameClock.START_HOUR / 24f * GameClock.DAY_LENGTH_SECONDS);
        enterArea(AreaId.ISLAND);
        player.setPosition(map().getSpawnX(), map().getSpawnY(), map());
    }

    private void enterArea(AreaId a) {
        area = a;
        renderer.setMap(map());
        hud.setMinimapAvailable(a == AreaId.ISLAND);
        if (a == AreaId.WRECK) oxygen = 1f;
    }

    @Override
    public void render(float delta) {
        handleInput();

        // 固定步长逻辑
        accumulator += Math.min(delta, 0.25f);   // 防止卡顿后一次补太多帧
        while (accumulator >= FIXED_STEP) {
            step();
            accumulator -= FIXED_STEP;
        }
        updateCamera();

        // 渲染：世界（相机）→ 屏幕 UI
        switch (area) {
            case ISLAND -> ScreenUtils.clear(0.06f, 0.18f, 0.28f, 1f);   // 地图外 = 深海色
            case WRECK -> ScreenUtils.clear(0.02f, 0.06f, 0.09f, 1f);
            case CAVE -> ScreenUtils.clear(0f, 0f, 0f, 1f);
        }
        viewport.apply();
        updateDecor();
        game.batch.setProjectionMatrix(camera.combined);
        game.batch.begin();
        renderer.renderTerrain(game.batch, camera);
        renderer.renderDecor(game.batch);
        entities.clear();
        entities.add(player);
        if (area == AreaId.ISLAND) for (Critter c : critters) entities.add(c);
        renderer.renderEntities(game.batch, camera, entities, area == AreaId.ISLAND ? clock.getDarkness() : 1f);
        FloatingTexts.getInstance().render(game.batch);
        game.batch.end();

        updateHudWorldInfo();
        hud.render(game.batch, clock, tools, collection);
    }

    /** 一个固定逻辑帧 */
    private void step() {
        boolean canMove = !hud.isPanelOpen() && pendingTravel == null;
        player.update(map(), abilities(), canMove);
        if (climbing && !player.isScripted()) {
            climbing = false;
            hud.showMessage(climbingUp ? "You haul yourself onto the cliff top" : "Back at the foot of the cliff");
        }
        TileType under = map().tileAt(IslandMap.toTile(player.getFootCenterX()), IslandMap.toTile(player.getFootCenterY()));
        player.setSubmerged(area == AreaId.ISLAND && under == TileType.DEEP_WATER);
        if (under == TileType.CLIFF_ANCHOR && tools.has(ToolType.CLIMBING_ROPE)
                && exploration.setFlag(ExplorationState.FLAG_ROPE_FIXED)) {
            hud.showMessage("You tie the rope to the anchor bolts");
        }
        updateBumpHint();

        renderer.update(FIXED_STEP);
        for (Critter c : critters) c.update(renderer.getTime());
        clock.update(FIXED_STEP);
        hud.update(FIXED_STEP);
        FloatingTexts.getInstance().update(FIXED_STEP);
        updateOxygen();
        updateTravel();
    }

    // ===================== 道具获得 / 收藏品 =====================

    /** 获得道具：登记 + 切到手持 + 飘字 + 道具栏闪烁 + 提示（获得 → 下一步线索） */
    private boolean grantTool(ToolType t) {
        if (!tools.grant(t)) return false;
        tools.select(t);
        if (t == ToolType.HEADLAMP) tools.setHeadlampOn(true);
        FloatingTexts.getInstance().add(player.getCenterX() - 30f, player.getY() + Player.SIZE + 10f,
                "+ " + t.displayName, FloatingTexts.GOLD);
        hud.flashTool(t);
        hud.showMessage("NEW TOOL: " + t.displayName + "  (key " + t.slot + ")   " + tools.getOwnedCount() + "/5 tools", 3.5f);
        hud.queueMessage(t.nextHint, 7f);
        return true;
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
        hud.queueMessage("New find: " + def.name + " [" + def.rarity.label + "]  "
                + collection.getOwnedCount() + "/" + collection.getTotalCount(), 3f);
        return true;
    }

    // ===================== 场景切换 / 攀爬 / 氧气 =====================

    private void startTravel(Portal p) {
        if (pendingTravel != null) return;
        pendingTravel = p;
        fadeT = FADE_SECONDS;
    }

    private void updateTravel() {
        if (fadeT > 0f) {
            fadeT -= FIXED_STEP;
            hud.setFade(1f - Math.max(0f, fadeT) / FADE_SECONDS);
            if (fadeT <= 0f && pendingTravel != null) {
                arrive(pendingTravel);
                pendingTravel = null;
                fadeT = -FADE_SECONDS;
            }
        } else if (fadeT < 0f) {
            fadeT = Math.min(0f, fadeT + FIXED_STEP);
            hud.setFade(-fadeT / FADE_SECONDS);
        } else {
            hud.setFade(0f);
        }
    }

    private void arrive(Portal p) {
        AreaId from = area;
        enterArea(p.to);
        player.setPosition(IslandMap.playerXForTile(p.arrival.x), IslandMap.playerYForTile(p.arrival.y), map());
        snapCamera();
        switch (p.to) {
            case WRECK -> hud.showMessage("You slip through the hatch. Watch your air!", 4f);
            case CAVE -> hud.showMessage(tools.isHeadlampOn()
                    ? "Your headlamp cuts through the dark"
                    : "Pitch black. Switch your Headlamp on (4, then F)", 4f);
            case ISLAND -> hud.showMessage(from == AreaId.WRECK ? "You surface and gulp fresh air" : "Back in the daylight", 3f);
        }
    }

    private void startClimb(boolean up) {
        if (player.isScripted() || pendingTravel != null) return;
        IslandMap m = world.island();
        GridPoint2 base = m.marker("climb_base"), top = m.marker("climb_top");
        GridPoint2 from = up ? base : top, to = up ? top : base;
        player.startScript(new float[][] {
                {IslandMap.playerXForTile(from.x), IslandMap.playerYForTile(from.y)},
                {IslandMap.playerXForTile(to.x), IslandMap.playerYForTile(to.y)},
        }, CLIMB_SPEED);
        climbing = true;
        climbingUp = up;
        if (exploration.setFlag(ExplorationState.FLAG_ROPE_FIXED)) {
            hud.showMessage("You tie the rope to the anchor bolts and start climbing...");
        } else {
            hud.showMessage(up ? "Climbing up..." : "Climbing down...");
        }
    }

    private void updateOxygen() {
        if (area != AreaId.WRECK || pendingTravel != null) return;
        oxygen -= FIXED_STEP / OXYGEN_SECONDS;
        if (oxygen <= 0f) {
            oxygen = 0f;
            hud.pushMessage("Out of air! You kick back to the surface", 4f);
            startTravel(world.portal("wreck_exit"));
        }
    }

    /** 想走但被挡住时：如果挡路的是门控地形，提示缺哪件道具（限频） */
    private void updateBumpHint() {
        if (bumpCooldown > 0f) bumpCooldown -= FIXED_STEP;
        if (!player.wasBlocked() || bumpCooldown > 0f) return;
        float px = player.getFootCenterX() + player.getFacingDx() * 12f;
        float py = player.getFootCenterY() + player.getFacingDy() * 10f;
        int tx = IslandMap.toTile(px), ty = IslandMap.toTile(py);
        Gate gate = map().gateAt(tx, ty);
        if (gate == Gate.NONE) return;
        String text;
        if (!abilities().allows(gate)) {
            text = switch (gate) {
                case DIVE -> "Deep water - you need Diving Gear to swim out there";
                case CLIMB -> "Sheer cliff - a Climbing Rope would get you up these anchors";
                case LIGHT -> area == AreaId.WRECK ? "A pitch-black hold - you need a Headlamp to find your way"
                        : "Too dark to go in - you need a Headlamp";
                case NONE -> null;
            };
        } else if (map().tileAt(tx, ty) == TileType.CAVE_ENTRANCE) {
            text = "Press E to enter the cave";
        } else {
            return;
        }
        if (text != null) {
            hud.showMessage(text, 3f);
            bumpCooldown = 3f;
        }
    }

    // ===================== 输入 =====================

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

        // Tab / I：背包与收藏图鉴（合一）；P：相册
        if (Gdx.input.isKeyJustPressed(Input.Keys.TAB) || Gdx.input.isKeyJustPressed(Input.Keys.I)) {
            hud.togglePanel(Hud.Panel.COLLECTION);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.P)) hud.togglePanel(Hud.Panel.PHOTOS);

        // F5 存档
        if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
            hud.showMessage(SaveManager.save(player, area, clock, tools, collection, exploration) ? "Game saved" : "Save failed!");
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
        if (player.isScripted() || pendingTravel != null) return;   // 攀爬/切换场景中

        // 1–5 切换道具
        for (int slot = 1; slot <= ToolType.values().length; slot++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_0 + slot)) {
                ToolType t = ToolType.bySlot(slot);
                if (tools.select(t)) hud.showMessage(t.displayName + usageHint(t));
                else hud.showMessage("You don't have that tool yet");
            }
        }

        // F 使用当前道具
        if (Gdx.input.isKeyJustPressed(Input.Keys.F)) useSelectedTool();

        // E 交互：触发玩家附近最近的交互点；附近没有且手持探测器时挖掘
        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            Interactable target = nearestInteractable();
            if (target != null) {
                player.playAction();
                target.trigger(interactionContext);
            } else if (tools.isSelected(ToolType.METAL_DETECTOR)) {
                dig();
            } else {
                hud.showMessage("Nothing to interact with here");
            }
        }
    }

    private static String usageHint(ToolType t) {
        return switch (t) {
            case METAL_DETECTOR -> "  - follow the signal, F to dig";
            case CLIMBING_ROPE -> "  - E at the cliff anchors";
            case DIVING_GEAR -> "  - deep water is open to you";
            case HEADLAMP -> "  - F to switch on/off";
            case CAMERA -> "  - F to take a photo";
        };
    }

    private Interactable nearestInteractable() {
        return interactions.get(area).nearest(player.getFootCenterX(), player.getFootCenterY());
    }

    private void useSelectedTool() {
        ToolType t = tools.getSelected();
        if (t == null) {
            hud.showMessage("No tool in hand - the tool shed east of your house has one");
            return;
        }
        switch (t) {
            case METAL_DETECTOR -> dig();
            case CLIMBING_ROPE, DIVING_GEAR -> {
                // 被动道具：在对应交互点附近等同 E，否则提示用法
                Interactable near = nearestInteractable();
                String want = t == ToolType.CLIMBING_ROPE ? "cliff_" : "wreck_";
                if (near != null && near.id.startsWith(want)) {
                    player.playAction();
                    near.trigger(interactionContext);
                } else {
                    hud.showMessage(t == ToolType.CLIMBING_ROPE
                            ? "Use the rope at the cliff anchors east of the jungle path (E)"
                            : "Diving gear is on - you can swim through deep water");
                }
            }
            case HEADLAMP -> {
                boolean on = tools.setHeadlampOn(!tools.isHeadlampOn());
                FloatingTexts.getInstance().add(player.getCenterX() - 10f, player.getY() + Player.SIZE + 6f,
                        "click", FloatingTexts.GOOD);
                hud.showMessage(on ? "Headlamp ON" : "Headlamp OFF");
            }
            case CAMERA -> takePhoto();
        }
    }

    private void dig() {
        ToolSystem.DigResult r = toolSystem.dig(area, player.getFootCenterX(), player.getFootCenterY(), interactionContext);
        player.playAction();
        switch (r.outcome) {
            case NO_DETECTOR -> hud.showMessage("You need the Metal Detector to know where to dig");
            case NOTHING -> {
                FloatingTexts.getInstance().add(player.getCenterX() - 10f, player.getY() + 6f, "*dig*", FloatingTexts.COST);
                hud.showMessage(r.signal <= 0f ? "Nothing here - no signal at all"
                        : r.signal < 0.5f ? "Nothing here. The signal is faint - keep sweeping"
                        : "Nothing here, but the signal is strong. It's very close!");
            }
            case FOUND -> {
                FloatingTexts.getInstance().add(player.getCenterX() - 16f, player.getY() + 6f, "*DIG*", FloatingTexts.GOLD);
                hud.pushMessage(r.site.findText, 4.5f);
            }
        }
    }

    private void takePhoto() {
        ToolSystem.PhotoResult r = toolSystem.takePhoto(area, player.getFootCenterX(), player.getFootCenterY(),
                renderer.getTime(), clock.getDay(), clock.getTimeOfDay());
        if (r.outcome != ToolSystem.PhotoOutcome.NO_CAMERA) hud.cameraFlash();
        switch (r.outcome) {
            case NO_CAMERA -> hud.showMessage("You don't have a camera");
            case NO_SUBJECT -> hud.showMessage("Click! Nothing worth keeping in the frame");
            case ALREADY_TAKEN -> hud.showMessage("You already have a photo of the " + r.subject.displayName);
            case NEW_PHOTO -> {
                FloatingTexts.getInstance().add(player.getCenterX() - 30f, player.getY() + Player.SIZE + 10f,
                        "+ Photo: " + r.subject.displayName, FloatingTexts.GOOD);
                hud.showMessage("Photo saved: " + r.subject.displayName
                        + (r.subject.clue ? "  (clue " + collection.getCluePhotoCount() + "/" + PhotoSubject.clueCount() + ")" : "")
                        + "   P: album", 4f);
                if (r.vaultJustRevealed) {
                    hud.queueMessage("All three clues! They point to a hidden vault inside the radio station (V on the map)", 8f);
                }
            }
        }
    }

    // ===================== HUD 每帧信息 =====================

    private void updateDecor() {
        dugTiles.clear();
        for (DigSite s : DigSites.all()) {
            if (s.area == area && exploration.isDug(s.id)) dugTiles.add(new GridPoint2(s.tx, s.ty));
        }
        renderer.setDecor(tools.isHeadlampOn(), exploration.hasFlag(ExplorationState.FLAG_ROPE_FIXED),
                collection.isVaultRevealed(), dugTiles);
    }

    /** 每帧：头顶提示（E 交互 / F 拍照 / F 挖掘）、光照层、探测器、氧气、目标 */
    private void updateHudWorldInfo() {
        float fx = player.getFootCenterX(), fy = player.getFootCenterY();
        hud.setPlayerWorldPos(fx, fy);
        float scale = Gdx.graphics.getWidth() / viewport.getWorldWidth();
        float camX0 = camera.position.x - viewport.getWorldWidth() / 2f;
        float camY0 = camera.position.y - viewport.getWorldHeight() / 2f;

        // 头顶提示
        String prompt = null;
        if (!hud.isPanelOpen() && !player.isScripted() && pendingTravel == null) {
            StringBuilder sb = new StringBuilder();
            Interactable near = nearestInteractable();
            if (near != null) sb.append("E: ").append(near.getPrompt());
            if (tools.isSelected(ToolType.CAMERA)) {
                ToolSystem.PhotoSpot spot = toolSystem.photoTarget(area, fx, fy, renderer.getTime());
                if (spot != null) {
                    if (sb.length() > 0) sb.append('\n');
                    sb.append("F: Photograph ").append(spot.subject.displayName)
                      .append(collection.hasPhoto(spot.subject.id) ? " (taken)" : "");
                }
            }
            if (tools.isSelected(ToolType.METAL_DETECTOR)
                    && toolSystem.signal(area, fx, fy) >= ToolSystem.DIG_READY_SIGNAL) {
                if (sb.length() > 0) sb.append('\n');
                sb.append("F: Dig here");
            }
            if (sb.length() > 0) prompt = sb.toString();
        }
        float sx = (player.getCenterX() - camX0) * scale;
        float sy = (player.getY() + Player.SIZE + 4 - camY0) * scale;
        hud.setPrompt(prompt, sx, sy);

        // 光照层
        float holeR = 0f;
        boolean lamp = tools.isHeadlampOn();
        float flicker = 1f + 0.02f * MathUtils.sin(renderer.getTime() * 13f);
        switch (area) {
            case ISLAND -> {
                clock.getTint(tmpTint);
                if (lamp && tmpTint.a > 0.08f) holeR = LAMP_RADIUS * 1.1f * scale * flicker;
            }
            case CAVE -> {
                tmpTint.set(0.01f, 0.01f, 0.03f, lamp ? 0.97f : 0.985f);
                if (lamp) holeR = LAMP_RADIUS * scale * flicker;
            }
            case WRECK -> {
                tmpTint.set(0.02f, 0.12f, 0.20f, 0.55f);
                if (lamp) holeR = LAMP_RADIUS * 1.1f * scale * flicker;
            }
        }
        float lx = (player.getCenterX() - camX0) * scale, ly = (player.getY() + 14f - camY0) * scale;
        hud.setLighting(tmpTint, lx, ly, holeR);

        hud.setDetector(tools.isSelected(ToolType.METAL_DETECTOR), toolSystem.signal(area, fx, fy));
        hud.setOxygen(area == AreaId.WRECK ? oxygen : -1f);
        hud.setObjective(toolSystem.objective());
        hud.setAreaLabel(area == AreaId.WRECK ? "SHIPWRECK - underwater" : area == AreaId.CAVE ? "DARK CAVE" : null);
        hud.setVaultRevealed(collection.isVaultRevealed());
    }

    /** 相机跟随玩家，并限制在地图范围内（地图比视口小时居中）；整数像素对齐 */
    private void updateCamera() {
        IslandMap m = map();
        float halfW = viewport.getWorldWidth() / 2f;
        float halfH = viewport.getWorldHeight() / 2f;
        float cx = player.getCenterX();
        float cy = player.getCenterY();
        cx = m.getWidthPx() > halfW * 2 ? MathUtils.clamp(cx, halfW, m.getWidthPx() - halfW) : m.getWidthPx() / 2f;
        cy = m.getHeightPx() > halfH * 2 ? MathUtils.clamp(cy, halfH, m.getHeightPx() - halfH) : m.getHeightPx() / 2f;
        camera.position.set(MathUtils.round(cx), MathUtils.round(cy), 0);
        camera.update();
    }

    private void snapCamera() {
        viewport.update(Gdx.graphics.getWidth(), Gdx.graphics.getHeight(), false);
        updateCamera();
    }

    // ===== 只读访问（供后续系统/调试使用）=====
    public World getWorld() { return world; }
    public AreaId getArea() { return area; }
    public IslandMap getMap() { return map(); }
    public Player getPlayer() { return player; }
    public ToolBelt getTools() { return tools; }
    public CollectionState getCollection() { return collection; }
    public ExplorationState getExploration() { return exploration; }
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
