package com.WOA.Oasis.interact;

import com.badlogic.gdx.math.GridPoint2;

import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.CollectibleSpot;
import com.WOA.Oasis.collect.CollectibleSpots;
import com.WOA.Oasis.collect.DisplayLayout;
import com.WOA.Oasis.collect.DisplaySlot;
import com.WOA.Oasis.collect.DisplaySlots;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.PhotoSubject;
import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.GameClock;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.Landmark;
import com.WOA.Oasis.island.Portal;
import com.WOA.Oasis.island.World;
import com.WOA.Oasis.tools.ExplorationState;
import com.WOA.Oasis.tools.ToolBelt;
import com.WOA.Oasis.tools.ToolType;
import com.WOA.Oasis.transport.HandCart;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.function.Supplier;

/**
 * 各场景的交互点登记（批1 建立，批3 接上道具链，批4 放入 30 件收藏品 + 手推车 + 宝库）。
 *
 * 门控链里每个“发道具”的点和每个门控点都在这里：
 * 工具棚（探测器）→ 悬崖锚点攀爬（需绳）→ 瞭望塔木箱（潜水装备 + 3 件收藏品）/ 塔梯（塔顶 1 件）→
 * 沉船舱口（需潜水，站位在深水）→ 船长室木箱（头灯）→ 洞口（需头灯）→ 洞穴深处木箱（照相机）→ 宝库门（3 张线索照片）。
 * 收藏品：每件一个 "item:&lt;id&gt;" 交互点（PICKUP / LARGE），由 {@link CollectibleSpots} 生成；埋藏点不是交互点（靠探测器找，
 * 见 ToolSystem），塔箱 / 塔梯的收藏品挂在对应交互点上。已拥有（或已装在推车上）的收藏品交互点自动停用。
 * 每个门控点在缺道具时都给出“被挡住 + 缺什么”的提示；提示文字随道具状态变化。默认字体没有中文，文字用英文。
 */
public final class IslandInteractables {

    /** 收藏品交互点 id 前缀 */
    public static final String ITEM_PREFIX = "item:";
    /** 收藏室展位交互点 id 前缀（批5） */
    public static final String SLOT_PREFIX = "slot:";

    private IslandInteractables() {}

    /** 交互点要读的全部状态（同一批对象，GameScreen 与 headless 测试各建一份） */
    public record Deps(World world, CollectibleSpots spots, ToolBelt tools, CollectionState collection,
                       ExplorationState exploration, GameClock clock, HandCart cart) {}

    public static EnumMap<AreaId, InteractionSystem> build(Deps d) {
        EnumMap<AreaId, InteractionSystem> out = new EnumMap<>(AreaId.class);
        out.put(AreaId.ISLAND, island(d));
        out.put(AreaId.WRECK, wreck(d));
        out.put(AreaId.CAVE, cave(d));
        out.put(AreaId.VAULT, vault(d));
        out.put(AreaId.HOUSE, house(d));
        for (CollectibleSpot s : d.spots.all()) {
            Interactable i = item(d, s);
            if (i != null) out.get(s.area).add(i);
        }
        return out;
    }

    /** 夜间（稀有蝴蝶只在这时出现） */
    public static boolean isNight(GameClock clock) {
        return clock.getPeriod() == GameClock.Period.NIGHT;
    }

    // ===================== 主岛 =====================
    private static InteractionSystem island(Deps d) {
        World world = d.world;
        IslandMap map = world.island();
        ToolBelt tools = d.tools;
        CollectionState col = d.collection;
        HandCart cart = d.cart;
        InteractionSystem s = new InteractionSystem();

        // 房子门口：推车装着大件时在这里卸货入藏；否则进入收藏室（批5）。挂着空推车进门会自动把车停在门外
        Portal houseEnter = world.portal("house_enter");
        float doorX = map.landmarkCenterX(Landmark.HOUSE_DOOR), doorY = map.landmarkCenterY(Landmark.HOUSE_DOOR);
        s.add(at(map, "house_door", Landmark.HOUSE_DOOR, 36f,
                () -> cart.isLoaded()
                        ? (cart.within(AreaId.ISLAND, doorX, doorY, HandCart.UNLOAD_RADIUS)
                            ? "Unload the " + name(cart.getLoad()) + " into your house"
                            : "Bring the cart to the door to unload")
                        : "Enter your house",
                ctx -> {
                    HandCart c = ctx.cart();
                    if (c.isLoaded() && c.within(AreaId.ISLAND, doorX, doorY, HandCart.UNLOAD_RADIUS)) {
                        String id = c.getLoad();
                        CollectibleDef def = com.WOA.Oasis.collect.CollectibleCatalog.get(id);
                        if (ctx.acquire(id, def.location.id, def.method + " - hauled home by hand cart")) {
                            c.unload();
                            ctx.message("Unloaded the " + name(id) + ". E again to go in and put it on display");
                        }
                    } else if (c.isLoaded()) {
                        ctx.message("Wheel the cart right up to the front door to unload the " + name(c.getLoad()));
                    } else {
                        if (c.isHitched()) ctx.parkCart();
                        ctx.travel(houseEnter);
                    }
                }));

        s.add(at(map, "tool_shed", Landmark.TOOL_SHED, 36f,
                () -> tools.has(ToolType.METAL_DETECTOR) ? "Tool shed" : "Take the Metal Detector",
                ctx -> {
                    if (!ctx.tools().has(ToolType.METAL_DETECTOR)) ctx.grantTool(ToolType.METAL_DETECTOR);
                    else ctx.message("Empty hooks. Gear found so far: " + ctx.tools().getOwnedCount() + "/5");
                }));

        // 悬崖锚点：崖脚（站位格）与崖顶（锚点上方第一格崖顶）各一个点，互不重叠
        GridPoint2 base = map.marker("climb_base"), top = map.marker("climb_top");
        s.add(tile("cliff_anchor", base, 40f,
                () -> cart.isHitched() ? "Park the cart (can't haul it up a cliff)"
                        : tools.has(ToolType.CLIMBING_ROPE) ? "Climb up (rope)" : "Inspect cliff anchor",
                ctx -> {
                    if (ctx.cart().isHitched()) {
                        ctx.parkCart();
                        ctx.message("No way to haul a cart up a cliff - you park it at the foot of the anchors");
                    } else if (ctx.tools().has(ToolType.CLIMBING_ROPE)) {
                        ctx.climb(true);
                    } else {
                        ctx.message("Iron anchor bolts in a sheer cliff. You need a Climbing Rope to get up there");
                    }
                }));
        s.add(tile("cliff_top", top, 24f, () -> "Climb down (rope)", ctx -> ctx.climb(false))
                .setEnabledWhen(() -> tools.has(ToolType.CLIMBING_ROPE)));

        // 瞭望塔木箱：潜水装备 + 航海图 / 夜视单筒镜 / 电影海报筒（老存档已拿过潜水装备的，回来还能开出收藏品）
        List<CollectibleSpot> chest = d.spots.bySource(CollectibleSpots.TOWER_CHEST);
        s.add(at(map, "watchtower", Landmark.WATCHTOWER, 64f,
                () -> {
                    List<String> left = new ArrayList<>();
                    if (!tools.has(ToolType.DIVING_GEAR)) left.add(ToolType.DIVING_GEAR.displayName);
                    for (CollectibleSpot c : chest) if (!col.isOwned(c.collectibleId)) left.add(name(c.collectibleId));
                    if (left.isEmpty()) return "Look out from the tower";
                    return "Open the tower chest: " + left.get(0) + (left.size() > 1 ? " +" + (left.size() - 1) + " more" : "");
                },
                ctx -> {
                    boolean any = false;
                    if (!ctx.tools().has(ToolType.DIVING_GEAR)) any |= ctx.grantTool(ToolType.DIVING_GEAR);
                    for (CollectibleSpot c : chest) any |= ctx.acquire(c.collectibleId, null, null);
                    if (any) return;
                    ctx.message(ctx.tools().has(ToolType.CAMERA)
                            ? "What a view - the whole island. (F with the Camera to photograph it)"
                            : "What a view - the whole island. You can see the wreck in the west lagoon");
                }));

        // 塔梯：用绳子补上断掉的横档爬到塔顶，拧下气象装置（脚本爬上 → 拿到 → 爬下）
        CollectibleSpot weather = d.spots.get("weather_device");
        if (weather != null) {
            s.add(tile("tower_ladder", weather.stand, 18f,
                    () -> "Climb the ladder: " + name(weather.collectibleId) + " up top",
                    ctx -> {
                        if (!ctx.tools().has(ToolType.CLIMBING_ROPE)) {
                            ctx.message("The top rungs are gone. A rope would get you up there");
                            return;
                        }
                        ctx.climbLadder(() -> ctx.acquire(weather.collectibleId, null, null));
                    }).setEnabledWhen(() -> !col.isOwned(weather.collectibleId)));
        }

        s.add(at(map, "shipwreck", Landmark.SHIPWRECK, 72f, () -> "Inspect shipwreck",
                ctx -> ctx.message(ctx.tools().has(ToolType.DIVING_GEAR)
                        ? "The hull is sealed on this side. Swim around to the hatch on the west, deep-water side"
                        : "A wreck sitting in deep water. You need Diving Gear - its hatch is on the deep side")));

        Portal hatch = world.portal("wreck_hatch");
        s.add(portal(hatch, () -> "Dive into the wreck", ctx -> {
            if (ctx.cart().isHitched()) ctx.message("You can't take a cart underwater");
            else if (ctx.tools().has(ToolType.DIVING_GEAR)) ctx.travel(hatch);
            else ctx.message("You need Diving Gear to dive into the wreck");
        }));

        Portal caveDoor = world.portal("cave_enter");
        s.add(portal(caveDoor,
                () -> cart.isHitched() ? "Park the cart (too wide for the cave)"
                        : tools.has(ToolType.HEADLAMP) ? "Enter the dark cave" : "Peer into cave",
                ctx -> {
                    if (ctx.cart().isHitched()) {
                        ctx.parkCart();
                        ctx.message("The cart won't fit through the cave mouth - you park it outside");
                    } else if (ctx.tools().has(ToolType.HEADLAMP)) {
                        ctx.travel(caveDoor);
                    } else {
                        ctx.message("Pitch black. Too dark to go any deeper - you need a Headlamp");
                    }
                }));

        s.add(at(map, "radio_station", Landmark.RADIO_STATION, 56f, () -> "Inspect radio station",
                ctx -> {
                    CollectionState c = ctx.collection();
                    if (c.isVaultRevealed()) {
                        ctx.message("Your photos match the panel diagrams: the vault door is in the north-west corner");
                    } else if (ctx.tools().has(ToolType.CAMERA)) {
                        ctx.message("A panel shows three diagrams: a mural, a tower, a ship. Clue photos: "
                                + c.getCluePhotoCount() + "/" + PhotoSubject.clueCount());
                    } else {
                        ctx.message("Dead radio, sealed vault. Photo evidence of three landmarks might reveal it");
                    }
                }));

        // 宝库门：拍齐 3 张线索照片才显形（未揭示时交互点不存在、传送门控 CLUES 也过不去）；第一次 E 开门，之后 E 进入
        Portal vaultDoor = world.portal("vault_door");
        s.add(portal(vaultDoor,
                () -> d.exploration.hasFlag(ExplorationState.FLAG_VAULT_OPEN) ? "Enter the vault" : "Open the vault door (3 clue photos)",
                ctx -> {
                    if (!ctx.collection().isVaultRevealed()) {
                        ctx.message("Solid steel. No way in without the three clues");
                    } else if (ctx.exploration().setFlag(ExplorationState.FLAG_VAULT_OPEN)) {
                        ctx.message("You hold up the photos - mural, tower, ship. The panel clicks... the vault door grinds open!");
                    } else {
                        ctx.travel(vaultDoor);
                    }
                }).setEnabledWhen(col::isVaultRevealed));

        // 稀有蝴蝶白天不在：留一个蛹做提示
        CollectibleSpot fly = d.spots.get("rare_butterfly");
        if (fly != null) {
            s.add(tile("butterfly_chrysalis", fly.tile, 28f, () -> "Look at the silvery chrysalis",
                    ctx -> ctx.message("Wing-dust glitters on the leaves. Whatever lives here only comes out after dark"))
                    .setEnabledWhen(() -> !col.isOwned(fly.collectibleId) && !isNight(d.clock)));
        }
        return s;
    }

    // ===================== 沉船舱室 =====================
    private static InteractionSystem wreck(Deps d) {
        IslandMap map = d.world.map(AreaId.WRECK);
        ToolBelt tools = d.tools;
        InteractionSystem s = new InteractionSystem();
        Portal exit = d.world.portal("wreck_exit");
        s.add(portal(exit, () -> "Swim out (surface)", ctx -> ctx.travel(exit)));

        s.add(tile("headlamp_crate", map.marker("headlamp"), 28f,
                () -> tools.has(ToolType.HEADLAMP) ? "Captain's crate (empty)" : "Open the captain's crate",
                ctx -> {
                    if (!ctx.tools().has(ToolType.HEADLAMP)) ctx.grantTool(ToolType.HEADLAMP);
                    else ctx.message("Nothing else in here");
                }));

        s.add(tile("nameplate", map.marker("nameplate"), 36f, () -> "Read nameplate",
                ctx -> ctx.message(ctx.tools().has(ToolType.CAMERA)
                        ? "Brass plate: 'S.S. MERIDIAN 1962'. (F with the Camera to photograph it)"
                        : "Brass plate: 'S.S. MERIDIAN 1962'. Worth remembering")));
        // 暗舱的星盘 / 潜水头盔：收藏品交互点（头灯开着才看得见；暗舱地板本身需要头灯才能进），见 item()
        return s;
    }

    // ===================== 黑暗洞穴 =====================
    private static InteractionSystem cave(Deps d) {
        IslandMap map = d.world.map(AreaId.CAVE);
        ToolBelt tools = d.tools;
        InteractionSystem s = new InteractionSystem();
        Portal exit = d.world.portal("cave_exit");
        s.add(portal(exit, () -> "Leave the cave", ctx -> ctx.travel(exit)));

        s.add(tile("mural", map.marker("mural"), 40f, () -> "Look at the mural",
                ctx -> ctx.message("Ochre paintings: a tower, a ship, and a sun over a tall mast"
                        + (ctx.tools().has(ToolType.CAMERA) ? ". (F with the Camera to photograph it)" : ""))));

        s.add(tile("camera_crate", map.marker("camera"), 28f,
                () -> tools.has(ToolType.CAMERA) ? "Old crate (empty)" : "Open the old crate",
                ctx -> {
                    if (!ctx.tools().has(ToolType.CAMERA)) ctx.grantTool(ToolType.CAMERA);
                    else ctx.message("Just dust and old film canisters");
                }));
        return s;
    }

    // ===================== 电台站宝库 =====================
    private static InteractionSystem vault(Deps d) {
        InteractionSystem s = new InteractionSystem();
        Portal exit = d.world.portal("vault_exit");
        s.add(portal(exit, () -> "Leave the vault", ctx -> ctx.travel(exit)));
        return s;
    }

    // ===================== 房子内景（收藏室）=====================
    /** 出口 + 每个展位一个交互点（id = "slot:" + 展位 id）；空展位开选择列表，有摆件开详情 */
    private static InteractionSystem house(Deps d) {
        InteractionSystem s = new InteractionSystem();
        Portal exit = d.world.portal("house_exit");
        s.add(portal(exit, () -> "Leave the house", ctx -> ctx.travel(exit)));
        DisplayLayout layout = d.collection.getDisplay();
        for (DisplaySlot slot : DisplaySlots.all()) {
            s.add(new Interactable(SLOT_PREFIX + slot.id, slot.centerX(), slot.centerY(), slot.type.radius,
                    () -> {
                        String placed = layout.get(slot.id);
                        return placed != null ? "Inspect " + name(placed) + " (take down)"
                                : "Display a find here (" + slot.type.label + ")";
                    },
                    ctx -> ctx.openDisplaySlot(slot.id)));
        }
        return s;
    }

    // ===================== 收藏品 =====================
    /** 一件收藏品的交互点（PICKUP / LARGE）；DIG / CHEST / LADDER 由埋藏点、塔箱、塔梯负责，返回 null */
    private static Interactable item(Deps d, CollectibleSpot spot) {
        CollectionState col = d.collection;
        HandCart cart = d.cart;
        String id = spot.collectibleId;
        String nm = name(id);
        Interactable i;
        switch (spot.kind) {
            case PICKUP -> i = new Interactable(ITEM_PREFIX + id, spot.centerX(), spot.centerY(), spot.hidden ? 26f : 22f,
                    () -> spot.verb + " " + nm,
                    ctx -> ctx.acquire(id, null, null));
            case LARGE -> {
                // 交互点在站位格（摩托艇：码头尽头）；推车停在站位旁 LOAD_RADIUS 内才能装车
                float sx = spot.standX(), sy = spot.standY();
                i = new Interactable(ITEM_PREFIX + id, sx, sy, 26f,
                        () -> cart.isLoaded() ? nm + " (cart is full)"
                                : cart.within(spot.area, sx, sy, HandCart.LOAD_RADIUS) ? "Load the " + nm + " onto the cart"
                                : nm + " - too big to carry",
                        ctx -> {
                            HandCart c = ctx.cart();
                            if (c.isLoaded()) {
                                ctx.message("The cart already holds the " + name(c.getLoad()) + ". Haul it home first");
                            } else if (!c.within(spot.area, sx, sy, HandCart.LOAD_RADIUS)) {
                                ctx.message("The " + nm + " is far too big to carry. Bring the hand cart from beside your house");
                            } else if (c.load(id)) {
                                ctx.message(loadText(id) + " Haul it home to your front door (E to unload)");
                            }
                        });
            }
            default -> { return null; }
        }
        return i.setEnabledWhen(() -> !col.isOwned(id) && !cart.isCarrying(id)
                && spot.isVisible(isNight(d.clock), d.tools.isHeadlampOn()));
    }

    private static String loadText(String id) {
        return switch (id) {
            case "motorboat" -> "You hook the winch to the bow and crank the Motorboat up the dock onto the cart.";
            case "bronze_statue" -> "You rock the Bronze Statue off its plinth and onto the cart. Heavy!";
            case "plane_propeller" -> "You wrench the Airplane Propeller free of the wreckage and lash it to the cart.";
            default -> "You heave the " + name(id) + " onto the cart.";
        };
    }

    static String name(String collectibleId) {
        CollectibleDef d = com.WOA.Oasis.collect.CollectibleCatalog.get(collectibleId);
        return d == null ? collectibleId : d.name;
    }

    // ===================== 小工具 =====================
    private static Interactable at(IslandMap map, String id, Landmark l, float radius, Supplier<String> prompt, Interactable.Action a) {
        return new Interactable(id, map.landmarkCenterX(l), map.landmarkCenterY(l), radius, prompt, a);
    }

    private static Interactable tile(String id, GridPoint2 t, float radius, Supplier<String> prompt, Interactable.Action a) {
        int T = IslandMap.TILE;
        return new Interactable(id, (t.x + 0.5f) * T, (t.y + 0.5f) * T, radius, prompt, a);
    }

    private static Interactable portal(Portal p, Supplier<String> prompt, Interactable.Action a) {
        return new Interactable(p.id, p.centerX(), p.centerY(), p.radius, prompt, a);
    }
}
