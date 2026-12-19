package com.WOA.Oasis.save;   // 和 SaveManager 同包：直接调它的纯数据 JSON 辅助方法，不需要 GL / 文件后端

import com.WOA.Oasis.art.ArtPaths;
import com.WOA.Oasis.art.PropArt;
import com.WOA.Oasis.art.TileArt;
import com.WOA.Oasis.collect.AcquisitionRecord;
import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.CollectibleSpot;
import com.WOA.Oasis.collect.CollectibleSpots;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.DisplayLayout;
import com.WOA.Oasis.collect.DisplaySlot;
import com.WOA.Oasis.collect.DisplaySlots;
import com.WOA.Oasis.collect.PhotoSubject;
import com.WOA.Oasis.interact.Interactable;
import com.WOA.Oasis.interact.InteractionContext;
import com.WOA.Oasis.interact.InteractionSystem;
import com.WOA.Oasis.interact.IslandInteractables;
import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.Critter;
import com.WOA.Oasis.island.GameClock;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.Landmark;
import com.WOA.Oasis.island.MoveAbilities;
import com.WOA.Oasis.island.Portal;
import com.WOA.Oasis.island.Prop;
import com.WOA.Oasis.island.World;
import com.WOA.Oasis.tools.DigSite;
import com.WOA.Oasis.tools.DigSites;
import com.WOA.Oasis.tools.ExplorationState;
import com.WOA.Oasis.tools.ToolBelt;
import com.WOA.Oasis.tools.ToolSystem;
import com.WOA.Oasis.tools.ToolType;
import com.WOA.Oasis.transport.HandCart;
import com.badlogic.gdx.math.GridPoint2;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 批6 最终 headless 回归（不开窗口、不需要 GL）：
 *  A 地图确定性（主岛 + 4 个内景两次生成逐格一致，记录指纹）
 *  B 道具链门控：无道具时各门控区域不可达；按真实交互点 / 挖掘 / 拍照一步步推进，
 *    道具按 探测器 → 绳 → 潜水 → 头灯 → 相机 的顺序到手；缺道具时触发门控点不放行
 *  C 30 件全部可获取，且每件获取时已具备它在图鉴里登记的所需道具；大件用推车可达性 + 房门卸货
 *  D 收藏室展示：30 件全部摆上合适展位，类型不符 / 未拥有被拒；存档 JSON 往返后进度与布局一致，非法条目被丢弃
 *  E 目标链（H 面板）逐步推进，最后全部完成
 *  F 美术资产：ArtPaths.all() 全部存在且尺寸正确，渲染用到的每个图集格号都指向非空图块，PropArt 路径都在清单里
 * 用法：tools/collectathon/run_checks.sh（编译 + 运行；退出码非 0 = 失败）
 */
public final class HeadlessRegression {

    private static int passed, failed;
    private static final List<String> failures = new ArrayList<>();

    private static void check(boolean cond, String what) {
        if (cond) passed++;
        else { failed++; failures.add(what); }
    }

    // ============================================================ 游戏状态 + 假交互上下文

    static final class Game {
        final World world = World.create();
        final ToolBelt tools = new ToolBelt();
        final CollectionState col = new CollectionState();
        final ExplorationState ex = new ExplorationState();
        final HandCart cart = new HandCart();
        final GameClock clock = new GameClock();
        final CollectibleSpots spots = CollectibleSpots.build(world);
        final ToolSystem ts = new ToolSystem(world, tools, col, ex, new Critter[0]);
        final EnumMap<AreaId, InteractionSystem> inter;
        final List<String> messages = new ArrayList<>();
        final List<ToolType> toolOrder = new ArrayList<>();
        final Map<String, Set<ToolType>> toolsAtAcquire = new LinkedHashMap<>();
        final List<Integer> stepAfterTool = new ArrayList<>();
        AreaId lastTravel;
        boolean night;

        final InteractionContext ctx = new InteractionContext() {
            @Override public void message(String text) { messages.add(text); }
            @Override public ToolBelt tools() { return tools; }
            @Override public CollectionState collection() { return col; }
            @Override public ExplorationState exploration() { return ex; }
            @Override public HandCart cart() { return cart; }
            @Override public boolean acquire(String id, String locationId, String method) {
                CollectibleDef d = CollectibleCatalog.get(id);
                if (d == null) return false;
                boolean ok = col.acquire(id, new AcquisitionRecord(id, locationId != null ? locationId : d.location.id,
                        method != null ? method : d.method, clock.getDay(), clock.getTimeOfDay()));
                if (ok) toolsAtAcquire.put(id, EnumSet.copyOf(withNone(tools.getOwned())));
                return ok;
            }
            @Override public boolean grantTool(ToolType t) {
                boolean ok = tools.grant(t);
                if (ok) {
                    tools.select(t);
                    toolOrder.add(t);
                    stepAfterTool.add(ToolSystem.currentStep(ts.goalChain()));
                }
                return ok;
            }
            @Override public void travel(Portal p) { lastTravel = p.to; }
            @Override public void climb(boolean up) { ex.setFlag(ExplorationState.FLAG_ROPE_FIXED); }
            @Override public void parkCart() { }
            @Override public void climbLadder(Runnable atTop) { atTop.run(); }
            @Override public void openDisplaySlot(String slotId) { }
        };

        Game() {
            inter = IslandInteractables.build(new IslandInteractables.Deps(world, spots, tools, col, ex, clock, cart));
            cart.reset(world.island().marker("cart_home"));
            setNight(false);
        }

        void setNight(boolean n) {
            night = n;
            clock.restore(1, (n ? 0.95f : 0.5f) * GameClock.DAY_LENGTH_SECONDS);
        }

        MoveAbilities abilities() { return ToolSystem.abilitiesFor(tools, col); }

        GridPoint2 spawnTile() {
            IslandMap m = world.island();
            return new GridPoint2(IslandMap.toTile(m.getSpawnX() + 8), IslandMap.toTile(m.getSpawnY()));
        }

        EnumMap<AreaId, boolean[][]> reach(MoveAbilities a) {
            GridPoint2 s = spawnTile();
            return world.reachable(AreaId.ISLAND, s.x, s.y, a);
        }

        /** 有可达格的格心落在 (x,y) 半径 r 内（玩家站得到交互范围里） */
        boolean near(EnumMap<AreaId, boolean[][]> r, AreaId area, float x, float y, float rad) {
            boolean[][] g = r.get(area);
            int T = IslandMap.TILE;
            for (int tx = 0; tx < g.length; tx++) {
                for (int ty = 0; ty < g[0].length; ty++) {
                    if (!g[tx][ty]) continue;
                    float dx = (tx + 0.5f) * T - x, dy = (ty + 0.5f) * T - y;
                    if (dx * dx + dy * dy <= rad * rad) return true;
                }
            }
            return false;
        }

        boolean anyReachable(EnumMap<AreaId, boolean[][]> r, AreaId area) {
            for (boolean[] col : r.get(area)) for (boolean b : col) if (b) return true;
            return false;
        }

        /** 站得到就按 E；返回是否触发 */
        boolean press(AreaId area, String id) {
            Interactable i = inter.get(area).byId(id);
            if (i == null || !i.isEnabled()) return false;
            if (!near(reach(abilities()), area, i.x, i.y, i.radius)) return false;
            i.trigger(ctx);
            return true;
        }
    }

    private static Set<ToolType> withNone(Set<ToolType> s) {
        return s.isEmpty() ? EnumSet.noneOf(ToolType.class) : s;
    }

    // ============================================================ A 地图确定性

    private static long fingerprint(IslandMap m) {
        long h = 1125899906842597L;
        for (int y = 0; y < m.getHeightTiles(); y++) {
            for (int x = 0; x < m.getWidthTiles(); x++) {
                h = 31 * h + m.tileAt(x, y).ordinal();
                h = 31 * h + m.regionAt(x, y).ordinal();
            }
        }
        for (Prop p : m.getProps()) h = 31 * h + (p.type.ordinal() * 100003L + p.tx * 1009L + p.ty);
        return h;
    }

    private static void testDeterminism() {
        World a = World.create(), b = World.create();
        for (AreaId area : AreaId.values()) {
            long fa = fingerprint(a.map(area)), fb = fingerprint(b.map(area));
            check(fa == fb, "A map " + area + " differs between two generations");
            System.out.printf("  A %-6s %3dx%-3d fingerprint %016x%n", area, a.map(area).getWidthTiles(), a.map(area).getHeightTiles(), fa);
        }
        IslandMap m = a.island();
        check(m.getWidthTiles() == 120 && m.getHeightTiles() == 80, "A island should be 120x80");
        for (Landmark l : Landmark.values()) check(m.landmarkTile(l) != null, "A landmark " + l + " missing");
        check(fingerprint(IslandMap.generate(IslandMap.DEFAULT_SEED)) == fingerprint(m), "A generate(DEFAULT_SEED) != generate()");
    }

    // ============================================================ B + C 道具链与 30 件

    /** 尝试拿到所有还没拿到的收藏品；返回新拿到的件数 */
    private static int sweepItems(Game g) {
        int got = 0;
        for (CollectibleSpot s : g.spots.all()) {
            String id = s.collectibleId;
            if (g.col.isOwned(id)) continue;
            switch (s.kind) {
                case PICKUP -> {
                    if (s.visibility == CollectibleSpot.Visibility.NIGHT) g.setNight(true);
                    if (s.visibility == CollectibleSpot.Visibility.LAMP_ON) g.tools.setHeadlampOn(true);
                    g.press(s.area, IslandInteractables.ITEM_PREFIX + id);
                    g.setNight(false);
                    g.tools.setHeadlampOn(false);
                }
                case LARGE -> {
                    // 推车从房子旁出发能拖到站位旁（LOAD_RADIUS），再拖回房门（UNLOAD_RADIUS）
                    EnumMap<AreaId, boolean[][]> cr = g.reach(g.abilities().withCart());
                    IslandMap island = g.world.island();
                    float doorX = island.landmarkCenterX(Landmark.HOUSE_DOOR), doorY = island.landmarkCenterY(Landmark.HOUSE_DOOR);
                    if (!g.near(cr, s.area, s.standX(), s.standY(), HandCart.LOAD_RADIUS)) break;
                    check(g.near(cr, AreaId.ISLAND, doorX, doorY, HandCart.UNLOAD_RADIUS), "C cart can't get back to the door");
                    g.cart.place(s.area, s.standX(), s.standY());
                    if (!g.press(s.area, IslandInteractables.ITEM_PREFIX + id)) break;
                    check(g.cart.isCarrying(id), "C " + id + " not loaded onto the cart");
                    g.cart.place(AreaId.ISLAND, doorX, doorY);
                    check(g.press(AreaId.ISLAND, "house_door"), "C house door not usable for unloading " + id);
                    check(!g.cart.isLoaded(), "C cart still loaded after unloading " + id);
                }
                case DIG -> {
                    DigSite site = DigSites.get(s.sourceId);
                    if (g.near(g.reach(g.abilities()), site.area, site.centerX(), site.centerY(), ToolSystem.DIG_RADIUS)) {
                        g.ts.dig(site.area, site.centerX(), site.centerY(), g.ctx);
                    }
                }
                case CHEST -> g.press(AreaId.ISLAND, "watchtower");
                case LADDER -> g.press(AreaId.ISLAND, "tower_ladder");
            }
            if (g.col.isOwned(id)) got++;
        }
        return got;
    }

    /** 能拍的线索照片都拍 */
    private static void sweepPhotos(Game g) {
        if (!g.tools.has(ToolType.CAMERA)) return;
        EnumMap<AreaId, boolean[][]> r = g.reach(g.abilities());
        for (ToolSystem.PhotoSpot p : g.ts.getPhotoSpots()) {
            if (!p.subject.clue || g.col.hasPhoto(p.subject.id)) continue;
            float x = p.xAt(0), y = p.yAt(0);
            if (!g.near(r, p.area, x, y, p.radius)) continue;
            // 在最近的可达格上拍
            boolean[][] grid = r.get(p.area);
            float best = Float.MAX_VALUE, bx = 0, by = 0;
            for (int tx = 0; tx < grid.length; tx++) for (int ty = 0; ty < grid[0].length; ty++) {
                if (!grid[tx][ty]) continue;
                float cx = (tx + 0.5f) * IslandMap.TILE, cy = (ty + 0.5f) * IslandMap.TILE;
                float d = (cx - x) * (cx - x) + (cy - y) * (cy - y);
                if (d < best) { best = d; bx = cx; by = cy; }
            }
            ToolSystem.PhotoResult res = g.ts.takePhoto(p.area, bx, by, 0f, g.clock.getDay(), g.clock.getTimeOfDay());
            check(res.outcome == ToolSystem.PhotoOutcome.NEW_PHOTO, "B photo of " + p.subject.id + " failed: " + res.outcome);
        }
    }

    private static void testToolChainAndItems(Game g) {
        MoveAbilities none = g.abilities();
        EnumMap<AreaId, boolean[][]> r0 = g.reach(none);
        IslandMap island = g.world.island();
        GridPoint2 top = island.marker("climb_top"), hatch = island.marker("wreck_hatch");
        check(!r0.get(AreaId.ISLAND)[top.x][top.y], "B cliff top reachable without rope");
        check(!r0.get(AreaId.ISLAND)[hatch.x][hatch.y], "B wreck hatch (deep water) reachable without diving gear");
        check(!g.anyReachable(r0, AreaId.WRECK), "B wreck interior reachable without diving gear");
        check(!g.anyReachable(r0, AreaId.CAVE), "B cave reachable without headlamp");
        check(!g.anyReachable(r0, AreaId.VAULT), "B vault reachable without clue photos");
        check(g.anyReachable(r0, AreaId.HOUSE), "B house not reachable from spawn");
        check(ToolSystem.currentStep(g.ts.goalChain()) == 0, "E fresh game should be on goal step 1");
        check(g.ts.goalChain().size() == 9, "E goal chain should have 9 steps");

        // 缺道具时门控点不放行
        Interactable caveDoor = g.inter.get(AreaId.ISLAND).byId("cave_enter");
        g.lastTravel = null;
        caveDoor.trigger(g.ctx);
        check(g.lastTravel == null, "B cave entered without headlamp");
        Interactable cliff = g.inter.get(AreaId.ISLAND).byId("cliff_anchor");
        cliff.trigger(g.ctx);
        check(!g.ex.hasFlag(ExplorationState.FLAG_ROPE_FIXED), "B climbed without rope");
        Interactable dive = g.inter.get(AreaId.ISLAND).byId("wreck_hatch");
        dive.trigger(g.ctx);
        check(g.lastTravel == null, "B dived without diving gear");
        check(!g.inter.get(AreaId.ISLAND).byId("vault_door").isEnabled(), "B vault door visible before clues");
        check(g.ts.dig(AreaId.ISLAND, 0, 0, g.ctx).outcome == ToolSystem.DigOutcome.NO_DETECTOR, "B dig without detector");

        // 无道具能拿的
        int free = sweepItems(g);
        System.out.println("  C without tools: " + free + " items");

        // 推进：每轮先拿道具点，再扫一遍收藏品与线索照片，直到不再变化
        for (int round = 0; round < 20; round++) {
            int before = g.col.getOwnedCount() + g.tools.getOwnedCount() * 100 + g.col.getCluePhotoCount() * 1000
                    + (g.ex.hasFlag(ExplorationState.FLAG_VAULT_OPEN) ? 10000 : 0);
            g.press(AreaId.ISLAND, "tool_shed");
            g.press(AreaId.ISLAND, "watchtower");
            g.press(AreaId.WRECK, "headlamp_crate");
            g.press(AreaId.CAVE, "camera_crate");
            sweepPhotos(g);
            if (g.col.isVaultRevealed()) g.press(AreaId.ISLAND, "vault_door");
            sweepItems(g);
            int after = g.col.getOwnedCount() + g.tools.getOwnedCount() * 100 + g.col.getCluePhotoCount() * 1000
                    + (g.ex.hasFlag(ExplorationState.FLAG_VAULT_OPEN) ? 10000 : 0);
            System.out.printf("  B round %d: tools %d/5, items %2d/30, clues %d/3%n", round + 1, g.tools.getOwnedCount(),
                    g.col.getOwnedCount(), g.col.getCluePhotoCount());
            if (after == before) break;
        }

        check(g.toolOrder.equals(List.of(ToolType.METAL_DETECTOR, ToolType.CLIMBING_ROPE, ToolType.DIVING_GEAR,
                ToolType.HEADLAMP, ToolType.CAMERA)), "B tool order wrong: " + g.toolOrder);
        for (int i = 0; i < g.stepAfterTool.size(); i++) {
            check(g.stepAfterTool.get(i) == i + 1, "E after tool #" + (i + 1) + " goal step should be " + (i + 2)
                    + " but is " + (g.stepAfterTool.get(i) + 1));
        }
        check(g.col.isVaultRevealed() && g.ex.hasFlag(ExplorationState.FLAG_VAULT_OPEN), "B vault not opened");
        check(g.col.getOwnedCount() == 30 && g.col.isComplete(), "C only " + g.col.getOwnedCount() + "/30 obtainable");
        for (CollectibleDef d : CollectibleCatalog.all()) {
            Set<ToolType> had = g.toolsAtAcquire.get(d.id);
            check(had != null, "C never acquired " + d.id);
            if (had == null) continue;
            if (d.requiredTool != null) check(had.contains(d.requiredTool), "C " + d.id + " acquired before " + d.requiredTool);
            if (d.extraTool != null) check(had.contains(d.extraTool), "C " + d.id + " acquired before extra tool " + d.extraTool);
        }
        int gated = 0;
        for (CollectibleDef d : CollectibleCatalog.all()) if (d.requiredTool != null) gated++;
        check(free == 30 - gated, "C items without tools = " + free + ", catalog says " + (30 - gated) + " ungated");
        EnumMap<AreaId, boolean[][]> rAll = g.reach(g.abilities());
        for (AreaId a : AreaId.values()) check(g.anyReachable(rAll, a), "B area " + a + " unreachable with all tools");
        check(ToolSystem.currentStep(g.ts.goalChain()) == 8, "E with 30/30 and nothing displayed the goal should be step 9");
    }

    // ============================================================ D 展示 + 存档

    private static void testDisplayAndSave(Game g) {
        DisplayLayout layout = g.col.getDisplay();
        CollectionState empty = new CollectionState();
        DisplaySlot wall = null, large = null;
        for (DisplaySlot s : DisplaySlots.all()) {
            if (s.type == DisplaySlot.Type.WALL && wall == null) wall = s;
            if (s.type == DisplaySlot.Type.LARGE && large == null) large = s;
        }
        check(wall != null && large != null, "D need wall + large slots");
        check(empty.getDisplay().tryPlace(wall.id, "vinyl_record", empty::isOwned) == DisplayLayout.Result.NOT_OWNED,
                "D unowned item accepted");
        check(layout.tryPlace(wall.id, "motorboat", g.col::isOwned) == DisplayLayout.Result.TYPE_MISMATCH, "D large item on a wall mount");
        check(layout.tryPlace(large.id, "vinyl_record", g.col::isOwned) == DisplayLayout.Result.TYPE_MISMATCH, "D small item on a plinth");
        layout.clear();
        for (CollectibleDef d : CollectibleCatalog.all()) {
            boolean placed = false;
            for (DisplaySlot s : DisplaySlots.all()) {
                if (layout.get(s.id) == null && layout.tryPlace(s.id, d.id, g.col::isOwned) == DisplayLayout.Result.OK) {
                    placed = true;
                    break;
                }
            }
            check(placed, "D no free slot for " + d.id);
        }
        check(layout.count() == 30 && layout.isComplete(), "D only " + layout.count() + "/30 displayed");
        check(layout.tryPlace(DisplaySlots.all().get(0).id, "vinyl_record", g.col::isOwned) != DisplayLayout.Result.OK,
                "D same item placed twice");
        check(g.inter.get(AreaId.HOUSE).getAll().size() == DisplaySlots.size() + 1, "D house should have one interactable per slot + exit");
        check(ToolSystem.currentStep(g.ts.goalChain()) == 9, "E everything done but goal chain not complete");
        check(g.ts.objective().startsWith("Museum complete"), "E final objective text: " + g.ts.objective());

        // 存档往返
        g.ex.markDug("palm_cache");
        SaveData d = new SaveData();
        d.version = SaveManager.VERSION;
        d.area = AreaId.HOUSE.name();
        SaveManager.captureProgress(d, g.tools, g.col, g.ex);
        SaveManager.captureCart(d, g.cart);
        String json = SaveManager.toJson(d);
        SaveData back = SaveManager.fromJson(json);
        ToolBelt t2 = new ToolBelt();
        CollectionState c2 = new CollectionState();
        ExplorationState e2 = new ExplorationState();
        HandCart cart2 = new HandCart();
        SaveManager.applyProgress(back, t2, c2, e2);
        SaveManager.applyCart(back, cart2, g.world, c2, SaveManager.areaOf(back));
        check(SaveManager.areaOf(back) == AreaId.HOUSE, "D area not restored");
        check(t2.getOwned().equals(g.tools.getOwned()), "D tools not restored");
        check(c2.getOwnedCount() == 30, "D collection not restored");
        Map<String, String> before = new HashMap<>(), after = new HashMap<>();
        for (DisplayLayout.Placement p : g.col.getDisplay().toPlacements()) before.put(p.slotId, p.collectibleId);
        for (DisplayLayout.Placement p : c2.getDisplay().toPlacements()) after.put(p.slotId, p.collectibleId);
        check(before.equals(after) && after.size() == 30, "D display layout not restored (" + after.size() + ")");
        check(c2.getPhotos().equals(g.col.getPhotos()) && c2.isVaultRevealed(), "D photos not restored");
        check(e2.getFlags().equals(g.ex.getFlags()) && e2.isDug("palm_cache"), "D exploration not restored");
        List<String> o1 = new ArrayList<>(), o2 = new ArrayList<>();
        for (AcquisitionRecord rec : g.col.getRecords()) o1.add(rec.collectibleId + "#" + rec.order);
        for (AcquisitionRecord rec : c2.getRecords()) o2.add(rec.collectibleId + "#" + rec.order);
        check(o1.equals(o2), "D acquisition order not restored");

        // 非法展示条目被丢弃：大件上墙、同一件摆两处、未拥有、未知展位
        SaveData bad = SaveManager.fromJson(json);
        bad.collectibles = new AcquisitionRecord[]{new AcquisitionRecord("motorboat", "x", "y", 1, 0f),
                new AcquisitionRecord("vinyl_record", "x", "y", 1, 0f)};
        bad.display = new DisplayLayout.Placement[]{
                new DisplayLayout.Placement(wall.id, "motorboat"),
                new DisplayLayout.Placement(large.id, "motorboat"),
                new DisplayLayout.Placement("no_such_slot", "vinyl_record"),
                new DisplayLayout.Placement(DisplaySlots.all().get(1).id, "golden_conch")};
        CollectionState c3 = new CollectionState();
        SaveManager.applyProgress(bad, new ToolBelt(), c3, new ExplorationState());
        check(c3.getDisplay().count() == 1 && "motorboat".equals(c3.getDisplay().get(large.id)),
                "D invalid display entries not dropped (count " + c3.getDisplay().count() + ")");
        boolean threw = false;
        try { SaveManager.fromJson(json.replace("\"version\": " + SaveManager.VERSION, "\"version\": 99")); }
        catch (RuntimeException e) { threw = true; }
        check(threw, "D future save version accepted");
    }

    // ============================================================ F 资产

    private static boolean nonEmptyCell(BufferedImage atlas, int idx) {
        int x0 = (idx % TileArt.COLUMNS) * 16, y0 = (idx / TileArt.COLUMNS) * 16;
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) if ((atlas.getRGB(x0 + x, y0 + y) >>> 24) != 0) return true;
        return false;
    }

    private static void testAssets(File assets) throws IOException {
        List<String> paths = ArtPaths.all();
        for (String p : paths) {
            File f = new File(assets, p);
            check(f.isFile() && f.length() > 0, "F missing asset " + p);
        }
        int icons = 0;
        for (CollectibleDef d : CollectibleCatalog.all()) {
            File f = new File(assets, d.iconPath);
            if (!f.isFile()) continue;
            BufferedImage im = ImageIO.read(f);
            check(im.getWidth() == 32 && im.getHeight() == 32, "F icon " + d.id + " not 32x32");
            BufferedImage w = ImageIO.read(new File(assets, ArtPaths.collectibleWorld(d.id)));
            check(w.getWidth() == 16 && w.getHeight() == 16, "F world icon " + d.id + " not 16x16");
            icons++;
        }
        check(icons == 30, "F only " + icons + "/30 collectible icons");
        for (ToolType t : ToolType.values()) {
            BufferedImage im = ImageIO.read(new File(assets, ArtPaths.tool(t)));
            check(im.getWidth() == 24 && im.getHeight() == 24, "F tool icon " + t + " not 24x24");
        }
        BufferedImage atlas = ImageIO.read(new File(assets, ArtPaths.TERRAIN));
        check(atlas.getWidth() == TileArt.COLUMNS * 16 && atlas.getHeight() == TileArt.ROWS * 16, "F terrain atlas size");
        World w = World.create();
        Set<Integer> used = new java.util.TreeSet<>();
        int[] buf = new int[12];
        int maxOverlays = 0;
        Set<String> propPaths = new java.util.TreeSet<>();
        for (AreaId a : AreaId.values()) {
            IslandMap m = w.map(a);
            for (int ty = 0; ty < m.getHeightTiles(); ty++) for (int tx = 0; tx < m.getWidthTiles(); tx++) {
                for (int f = 0; f < 2; f++) {
                    used.add(TileArt.base(m, tx, ty, f));
                    int n = TileArt.overlays(m, tx, ty, f, buf);
                    maxOverlays = Math.max(maxOverlays, n);
                    for (int i = 0; i < n; i++) used.add(buf[i]);
                }
            }
            for (Prop p : m.getProps()) {
                for (boolean night : new boolean[]{false, true}) {
                    propPaths.add(PropArt.of(p, night).path);
                }
            }
        }
        check(maxOverlays <= buf.length, "F overlay buffer too small: " + maxOverlays);
        for (String pp : propPaths) check(paths.contains(pp), "F PropArt path not in ArtPaths.all(): " + pp);
        for (int idx : used) {
            check(idx >= 0 && idx < TileArt.COLUMNS * TileArt.ROWS && nonEmptyCell(atlas, idx), "F atlas cell " + idx + " used but empty");
        }
        System.out.println("  F " + paths.size() + " asset paths, " + icons + " collectible icons, " + used.size() + " atlas cells used by the maps");
    }

    public static void main(String[] args) throws Exception {
        File assets = new File(args.length > 0 ? args[0] : "core/assets");
        System.out.println("A map determinism");
        testDeterminism();
        System.out.println("B/C tool chain + 30 collectibles");
        Game g = new Game();
        testToolChainAndItems(g);
        System.out.println("D display + save round trip, E goal chain");
        testDisplayAndSave(g);
        System.out.println("F assets");
        testAssets(assets);
        System.out.println();
        System.out.println("headless regression: " + passed + " passed, " + failed + " failed");
        for (String f : failures) System.out.println("  FAIL " + f);
        if (failed > 0) System.exit(1);
    }
}
