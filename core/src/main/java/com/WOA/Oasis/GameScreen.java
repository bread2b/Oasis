package com.WOA.Oasis;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import com.WOA.Oasis.art.ArtPaths;
import com.WOA.Oasis.collect.AcquisitionRecord;
import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.CollectibleSpot;
import com.WOA.Oasis.collect.CollectibleSpots;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.DisplayLayout;
import com.WOA.Oasis.collect.DisplaySlot;
import com.WOA.Oasis.collect.DisplaySlots;
import com.WOA.Oasis.collect.Milestones;
import com.WOA.Oasis.collect.PhotoSubject;
import com.WOA.Oasis.gui.CodexPanel;
import com.WOA.Oasis.gui.DisplayPanel;
import com.WOA.Oasis.gui.DisplayRoomView;
import com.WOA.Oasis.gui.FloatingTexts;
import com.WOA.Oasis.gui.Hud;
import com.WOA.Oasis.gui.Pixel;
import com.WOA.Oasis.gui.WorldSprites;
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
import com.WOA.Oasis.transport.HandCart;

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
 * 批4：30 件收藏品放进世界（CollectibleSpots → 交互点 + 占位精灵），E 拿取走 acquire 流程（飘字 + 图鉴 + 获取记录
 * + 集齐地点/类别/全部的横幅）；手推车（HandCart）：车旁 E 挂上，挂着时附近没有别的交互点按 E 放下，大件装车后推回房门口卸下；
 * 瞭望塔梯子脚本攀爬；电台站宝库门（3 张线索照片）通往宝库内景。
 * 批5：房子门通往收藏室内景（AreaId.HOUSE）；室内展位（DisplaySlots）E 键打开面板——空位选择已获未展示的收藏品摆上，
 * 有摆件查看详情或取下（DisplayLayout 校验，DisplayRoomView 画展位与摆件）。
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
    private final HandCart cart = new HandCart();
    private final CollectibleSpots spots;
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
    /** 当前脚本移动结束时要做的事（瞭望塔梯子：到顶拿东西 → 爬下来） */
    private Runnable scriptDone;

    // 批4：世界里的收藏品与手推车精灵
    private final List<WorldSprites.ItemSprite> itemSprites = new ArrayList<>();
    private final Texture cartTex;
    private final WorldSprites.CartSprite cartSprite;
    // 批5：收藏室展位与摆件
    private final DisplayRoomView displayView;

    /** 交互动作可用的游戏状态 */
    private final InteractionContext interactionContext = new InteractionContext() {
        @Override public void message(String text) { hud.showMessage(text, 3.5f); }
        @Override public ToolBelt tools() { return tools; }
        @Override public CollectionState collection() { return collection; }
        @Override public ExplorationState exploration() { return exploration; }
        @Override public HandCart cart() { return cart; }
        @Override public boolean acquire(String id, String locationId, String method) {
            return acquireCollectible(id, locationId, method);
        }
        @Override public boolean grantTool(ToolType tool) { return GameScreen.this.grantTool(tool); }
        @Override public void travel(Portal portal) { startTravel(portal); }
        @Override public void climb(boolean up) { startClimb(up); }
        @Override public void parkCart() { GameScreen.this.parkCart(); }
        @Override public void climbLadder(Runnable atTop) { startLadderClimb(atTop); }
        @Override public void openDisplaySlot(String slotId) { GameScreen.this.openDisplaySlot(slotId); }
    };

    public GameScreen(MainGame game) {
        this.game = game;

        world = World.create();
        renderer = new IslandRenderer(world.island(), Pixel.get());
        critters = Critter.defaults(Pixel.get());
        toolSystem = new ToolSystem(world, tools, collection, exploration, critters);
        spots = CollectibleSpots.build(world);
        interactions = IslandInteractables.build(new IslandInteractables.Deps(world, spots, tools, collection, exploration, clock, cart));
        for (CollectibleSpot s : spots.all()) {
            if (s.kind == CollectibleSpot.Kind.DIG || s.kind == CollectibleSpot.Kind.CHEST) continue;   // 埋在地下 / 在箱子里
            itemSprites.add(new WorldSprites.ItemSprite(s, Pixel.get()));
        }
        cartTex = new Texture(Gdx.files.internal(Gdx.files.internal(ArtPaths.CART).exists() ? ArtPaths.CART : "buildings_c/cart.png"));
        cartTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        cartSprite = new WorldSprites.CartSprite(cart, cartTex, Pixel.get());
        displayView = new DisplayRoomView(Pixel.get(), collection.getDisplay());
        player = new Player(world.island().getSpawnX(), world.island().getSpawnY());
        hud = new Hud(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        hud.setMap(world.island());

        // 有 collectathon 存档就读；旧农场存档 save.json 不碰
        boolean newGame = false;
        if (SaveManager.exists()) {
            AreaId loaded = SaveManager.load(player, world, clock, tools, collection, exploration, cart);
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
        if (cart.isHitched()) cart.place(area, player.getFootCenterX(), player.getFootCenterY() - HandCart.ROPE);
        if (newGame) {
            hud.openWelcome();   // 批6：开局先弹目标链 + 按键表（H 随时再打开）
            hud.queueMessage("Welcome to the island!  (H: help & goals)", 3f);
            hud.queueMessage("Your tool shed is just east of the house - grab the Metal Detector (E)", 6f);
        }
        snapCamera();
    }

    private IslandMap map() {
        return world.map(area);
    }

    /** 当前移动能力：按 ToolBelt 返回（潜水装备 → canDive，攀爬绳 → canClimb，头灯 → canSeeDark）。 */
    private MoveAbilities abilities() {
        MoveAbilities a = toolSystem.abilities();
        return cart.isHitched() ? a.withCart() : a;
    }

    /** 新开局状态：没有任何道具，金属探测器在房子工具棚里拾取。 */
    private void resetNewGame() {
        tools.clear();
        collection.clear();
        exploration.clear();
        cart.reset(world.island().marker("cart_home"));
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
            case VAULT -> ScreenUtils.clear(0.03f, 0.03f, 0.04f, 1f);
            case HOUSE -> ScreenUtils.clear(0.05f, 0.04f, 0.05f, 1f);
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
        addWorldItems();
        if (area == AreaId.HOUSE) {
            displayView.update(renderer.getTime());
            displayView.addEntities(entities);
        }
        renderer.renderEntities(game.batch, camera, entities, area == AreaId.ISLAND ? clock.getDarkness() : 1f);
        if (area == AreaId.HOUSE) displayView.drawLabels(game.batch);
        FloatingTexts.getInstance().render(game.batch);
        game.batch.end();

        updateHudWorldInfo();
        hud.render(game.batch, clock, tools, collection);
    }

    /** 一个固定逻辑帧 */
    private void step() {
        boolean canMove = !hud.isPanelOpen() && pendingTravel == null;
        player.setSpeedMultiplier(cart.speedFactor());
        player.update(map(), abilities(), canMove);
        if (climbing && !player.isScripted()) {
            climbing = false;
            hud.showMessage(climbingUp ? "You haul yourself onto the cliff top" : "Back at the foot of the cliff");
        }
        if (scriptDone != null && !player.isScripted()) {
            Runnable r = scriptDone;
            scriptDone = null;
            r.run();
        }
        cart.follow(area, player.getFootCenterX(), player.getFootCenterY());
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
                + collection.getOwnedCount() + "/" + collection.getTotalCount() + "   (Tab: codex)", 3f);
        hud.pulseCount();
        if (collection.getOwnedCount() == 1) {
            hud.queueMessage("Tip: take finds home to show them off - E at your front door, then E at an empty stand", 7f);
        }
        for (Milestones.Milestone m : Milestones.after(collection, id)) {
            boolean big = m.type == Milestones.Type.COMPLETE;
            hud.queueBanner(m.title, m.subtitle, big ? 8f : 4f, big);
        }
        return true;
    }

    // ===================== 收藏室展示（批5）=====================

    /** 展位交互：空位 → 选择列表，有摆件 → 详情（可取下） */
    private void openDisplaySlot(String slotId) {
        DisplaySlot slot = DisplaySlots.get(slotId);
        if (slot == null) return;
        String placed = collection.getDisplay().get(slotId);
        if (placed != null) hud.openDisplayDetail(slot, placed);
        else hud.openDisplayPick(slot, collection.getDisplayCandidates(slot));
    }

    /** 展位面板发出的放置/取下请求：由 DisplayLayout 校验后执行 */
    private void applyDisplayRequest(DisplayPanel.Request r) {
        DisplayLayout layout = collection.getDisplay();
        String nm = nameOf(r.collectibleId);
        if (r.type == DisplayPanel.Request.Type.PLACE) {
            DisplayLayout.Result res = layout.tryPlace(r.slotId, r.collectibleId, collection::isOwned);
            if (res != DisplayLayout.Result.OK) {
                hud.showMessage(res.text, 3f);
                return;
            }
            hud.closePanel();
            FloatingTexts.getInstance().add(player.getCenterX() - 24f, player.getY() + Player.SIZE + 10f,
                    "On display: " + nm, FloatingTexts.GOOD);
            hud.showMessage("Displayed " + nm + "   " + layout.count() + "/" + collection.getTotalCount()
                    + " (" + layout.getPercent() + "%) of the collection on show", 3.5f);
            if (layout.isComplete()) {
                hud.queueBanner("MUSEUM COMPLETE", "All " + collection.getTotalCount() + " finds on display", 8f, true);
            }
        } else {
            String removed = layout.remove(r.slotId);
            hud.closePanel();
            if (removed != null) hud.showMessage("Took down " + nameOf(removed) + " - it's back in your collection", 3f);
        }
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
        if (cart.isHitched()) cart.place(p.to, player.getFootCenterX(), player.getFootCenterY() - HandCart.ROPE);
        snapCamera();
        switch (p.to) {
            case WRECK -> hud.showMessage("You slip through the hatch. Watch your air!", 4f);
            case CAVE -> hud.showMessage(tools.isHeadlampOn()
                    ? "Your headlamp cuts through the dark"
                    : "Pitch black. Switch your Headlamp on (4, then F)", 4f);
            case VAULT -> hud.showMessage("Fluorescent tubes flicker on. Shelves... and a statue under a dust sheet", 4f);
            case HOUSE -> hud.showMessage(collection.getOwnedCount() > collection.getDisplay().count()
                    ? "Your collection room. Walk up to an empty stand or wall mount and press E to display a find"
                    : "Your collection room. Displayed pieces: walk up and press E to inspect", 4f);
            case ISLAND -> hud.showMessage(from == AreaId.WRECK ? "You surface and gulp fresh air"
                    : from == AreaId.VAULT ? "Back up in the radio station"
                    : from == AreaId.HOUSE ? "Back outside" : "Back in the daylight", 3f);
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

    /** 瞭望塔梯子（批4）：爬到塔顶平台 → atTop（拿气象装置）→ 爬下来。脚本移动期间画在塔前面。 */
    private void startLadderClimb(Runnable atTop) {
        if (player.isScripted() || pendingTravel != null) return;
        GridPoint2 foot = CollectibleSpots.ladderTile(world.island());
        float bx = IslandMap.playerXForTile(foot.x), by = IslandMap.playerYForTile(foot.y);
        float topY = by + 52f, deckX = bx + 22f;
        player.setSortBias(120f);
        player.startScript(new float[][] {{bx, by}, {bx, topY}, {deckX, topY + 4f}}, CLIMB_SPEED);
        hud.showMessage("You loop the rope over the platform rail where the top rungs are missing...");
        scriptDone = () -> {
            if (atTop != null) atTop.run();
            player.startScript(new float[][] {{bx, topY}, {bx, by}}, CLIMB_SPEED);
            scriptDone = () -> player.setSortBias(0f);
        };
    }

    /** 在玩家脚下放下推车（挂着时） */
    private void parkCart() {
        if (!cart.isHitched()) return;
        cart.unhitch(map(), player.getFootCenterX(), player.getFootCenterY());
        hud.showMessage(cart.isLoaded() ? "Cart parked (still loaded: " + nameOf(cart.getLoad()) + ")" : "Cart parked");
    }

    private void hitchCart() {
        if (map().isBlocked(player.getFootBox(tmpBox), abilities().withCart())) {
            hud.showMessage("Step onto dry, open ground to take the cart handles");
            return;
        }
        cart.hitch();
        hud.showMessage(cart.isLoaded()
                ? "Cart hitched - haul the " + nameOf(cart.getLoad()) + " to your front door"
                : "Cart hitched. Big finds go on it (E beside one). E with nothing nearby parks it", 4f);
    }

    private static String nameOf(String collectibleId) {
        CollectibleDef d = CollectibleCatalog.get(collectibleId);
        return d == null ? String.valueOf(collectibleId) : d.name;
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
        TileType ahead = map().tileAt(tx, ty);
        if (cart.isHitched() && (ahead.isWater() || ahead == TileType.CLIFF_ANCHOR)) {
            hud.showMessage(ahead == TileType.CLIFF_ANCHOR
                    ? "You can't haul a cart up a cliff - park it first (E)"
                    : "The cart's wheels would sink - it can't go into water. Park it (E) to wade in", 3f);
            bumpCooldown = 3f;
            return;
        }
        Gate gate = map().gateAt(tx, ty);
        if (gate == Gate.NONE) return;
        String text;
        if (!abilities().allows(gate)) {
            text = switch (gate) {
                case DIVE -> "Deep water - you need Diving Gear to swim out there";
                case CLIMB -> "Sheer cliff - a Climbing Rope would get you up these anchors";
                case LIGHT -> area == AreaId.WRECK ? "A pitch-black hold - you need a Headlamp to find your way"
                        : "Too dark to go in - you need a Headlamp";
                case NONE, CLUES -> null;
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
        boolean displayOpen = hud.getPanel() == Hud.Panel.DISPLAY;   // 展位面板里不响应图鉴/相册键（I、P 等）
        if (!displayOpen && (Gdx.input.isKeyJustPressed(Input.Keys.TAB) || Gdx.input.isKeyJustPressed(Input.Keys.I))) {
            hud.togglePanel(Hud.Panel.COLLECTION);
        }
        if (!displayOpen && Gdx.input.isKeyJustPressed(Input.Keys.P)) hud.togglePanel(Hud.Panel.PHOTOS);
        // H：操作说明 / 目标链（批6）
        if (!displayOpen && Gdx.input.isKeyJustPressed(Input.Keys.H)) hud.togglePanel(Hud.Panel.HELP);

        // F5 存档
        if (Gdx.input.isKeyJustPressed(Input.Keys.F5)) {
            if (player.isScripted() || pendingTravel != null) hud.showMessage("Can't save while climbing or moving between areas");
            else hud.showMessage(SaveManager.save(player, area, clock, tools, collection, exploration, cart) ? "Game saved" : "Save failed!");
        }

        // Ctrl+Enter 全屏切换（沿用旧版）
        if ((Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT) || Gdx.input.isKeyPressed(Input.Keys.CONTROL_RIGHT))
                && Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            if (Gdx.graphics.isFullscreen()) Gdx.graphics.setWindowedMode(1280, 720);
            else Gdx.graphics.setFullscreenMode(Gdx.graphics.getDisplayMode());
        }

        // 调试：只有 -Doasis.debug=true 启动时 F9 才生效（默认关），依次获得下一件未获得收藏品，用来验证图鉴/横幅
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
            DisplayPanel.Request req = hud.pollDisplayRequest();
            if (req != null) applyDisplayRequest(req);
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

        // E 交互：最近的交互点 / 挂上推车 / 放下推车 / 手持探测器时挖掘（优先级见 resolveE）
        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            Interactable target = nearestInteractable();
            switch (resolveE(target)) {
                case TARGET -> {
                    player.playAction();
                    target.trigger(interactionContext);
                }
                case HITCH -> hitchCart();
                case PARK -> parkCart();
                case DIG -> dig();
                case NONE -> hud.showMessage(isDarkHere()
                        ? "It's pitch black - switch your Headlamp on (4, then F) to see what's here"
                        : "Nothing to interact with here");
            }
        }
    }

    private enum EAction { TARGET, HITCH, PARK, DIG, NONE }

    /**
     * E 键做什么：推车就在手边（没挂）且比最近的交互点更近 → 挂上；有交互点 → 交互点；挂着推车 → 放下；
     * 手持探测器 → 挖；否则无事可做。
     */
    private EAction resolveE(Interactable target) {
        float fx = player.getFootCenterX(), fy = player.getFootCenterY();
        if (cart.canHitch(area, fx, fy)) {
            float dx = cart.getX() - fx, dy = cart.getY() - fy;
            if (target == null || dx * dx + dy * dy < target.distanceSq(fx, fy)) return EAction.HITCH;
        }
        if (target != null) return EAction.TARGET;
        if (cart.isHitched()) return EAction.PARK;
        if (tools.isSelected(ToolType.METAL_DETECTOR)) return EAction.DIG;
        return EAction.NONE;
    }

    /** 洞穴/沉船里没开头灯（宝库有日光灯） */
    private boolean isDarkHere() {
        return (area == AreaId.CAVE || area == AreaId.WRECK) && !tools.isHeadlampOn();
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
                collection.isVaultRevealed(), exploration.hasFlag(ExplorationState.FLAG_VAULT_OPEN), dugTiles);
    }

    /** 当前场景里此刻看得见、还没拿到（也不在推车上）的收藏品 + 手推车，加入 y 排序实体 */
    private void addWorldItems() {
        boolean night = IslandInteractables.isNight(clock), lamp = tools.isHeadlampOn();
        float t = renderer.getTime();
        for (WorldSprites.ItemSprite s : itemSprites) {
            CollectibleSpot sp = s.spot;
            if (sp.area != area || collection.isOwned(sp.collectibleId) || cart.isCarrying(sp.collectibleId)) continue;
            if (!sp.isVisible(night, lamp)) continue;
            s.setTime(t);
            entities.add(s);
        }
        if (cart.getArea() == area) {
            cartSprite.setTime(t);
            entities.add(cartSprite);
        }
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
            switch (resolveE(near)) {
                case TARGET -> sb.append("E: ").append(near.getPrompt());
                case HITCH -> sb.append("E: Hitch the hand cart").append(cart.isLoaded() ? " (" + nameOf(cart.getLoad()) + ")" : "");
                case PARK, DIG, NONE -> { }
            }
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
            case HOUSE -> tmpTint.set(0.10f, 0.06f, 0.02f, 0.05f);   // 暖黄的室内灯光
            case VAULT -> {   // 日光灯管忽明忽暗
                float buzz = MathUtils.sin(renderer.getTime() * 17f) > 0.93f ? 0.15f : 0f;
                tmpTint.set(0.04f, 0.05f, 0.08f, 0.35f + buzz);
                if (lamp) holeR = LAMP_RADIUS * 1.2f * scale * flicker;
            }
        }
        float lx = (player.getCenterX() - camX0) * scale, ly = (player.getY() + 14f - camY0) * scale;
        hud.setLighting(tmpTint, lx, ly, holeR);

        hud.setDetector(tools.isSelected(ToolType.METAL_DETECTOR), toolSystem.signal(area, fx, fy));
        hud.setGoalChain(hud.getPanel() == Hud.Panel.HELP ? toolSystem.goalChain() : null);
        hud.setOxygen(area == AreaId.WRECK ? oxygen : -1f);
        DisplayLayout shown = collection.getDisplay();
        hud.setObjective(area == AreaId.HOUSE
                ? "On display " + shown.count() + "/" + collection.getTotalCount() + " (" + shown.getPercent() + "%)"
                    + "  -  E at an empty spot to place a find"
                : cart.isLoaded()
                ? "Haul the " + nameOf(cart.getLoad()) + " home to your front door (E there to unload)"
                : toolSystem.objective());
        hud.setAreaLabel(switch (area) {
            case WRECK -> "SHIPWRECK - underwater";
            case CAVE -> "DARK CAVE";
            case VAULT -> "RADIO VAULT";
            case HOUSE -> "YOUR HOUSE - COLLECTION ROOM";
            case ISLAND -> null;
        });
        hud.setCartStatus(cart.isHitched()
                ? "hitched" + (cart.isLoaded() ? " - " + nameOf(cart.getLoad()) : " - empty") + "  (slow; no water/cliffs/caves)"
                : cart.isLoaded() ? "parked with the " + nameOf(cart.getLoad()) + (cart.getArea() == AreaId.ISLAND ? " (M: map)" : " in the " + cart.getArea().label)
                : cart.getArea() != AreaId.ISLAND ? "parked in the " + cart.getArea().label : null);
        hud.setCartMapPos(cart.getArea() == AreaId.ISLAND ? cart.getX() : Float.NaN,
                cart.getArea() == AreaId.ISLAND ? cart.getY() : Float.NaN);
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
    public HandCart getCart() { return cart; }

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
        cartTex.dispose();
        displayView.dispose();
        hud.dispose();
    }
}
