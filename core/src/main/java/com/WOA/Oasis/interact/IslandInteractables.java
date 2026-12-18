package com.WOA.Oasis.interact;

import com.badlogic.gdx.math.GridPoint2;

import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.PhotoSubject;
import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.Landmark;
import com.WOA.Oasis.island.Portal;
import com.WOA.Oasis.island.World;
import com.WOA.Oasis.tools.ToolBelt;
import com.WOA.Oasis.tools.ToolType;

import java.util.EnumMap;
import java.util.function.Supplier;

/**
 * 各场景的交互点登记（批1 建立，批3 接上道具链）。
 *
 * 门控链里每个“发道具”的点和每个门控点都在这里：
 * 工具棚（探测器）→ 悬崖锚点攀爬（需绳）→ 瞭望塔木箱（潜水装备）→ 沉船舱口（需潜水，站位在深水）→
 * 船长室木箱（头灯）→ 洞口（需头灯）→ 洞穴深处木箱（照相机）。埋藏点不是交互点（靠探测器找，见 ToolSystem）。
 * 每个门控点在缺道具时都给出“被挡住 + 缺什么”的提示；提示文字随道具状态变化。
 * 默认字体没有中文，文字用英文。
 */
public final class IslandInteractables {

    private IslandInteractables() {}

    public static EnumMap<AreaId, InteractionSystem> build(World world, ToolBelt tools, CollectionState col) {
        EnumMap<AreaId, InteractionSystem> out = new EnumMap<>(AreaId.class);
        out.put(AreaId.ISLAND, island(world, tools, col));
        out.put(AreaId.WRECK, wreck(world, tools));
        out.put(AreaId.CAVE, cave(world, tools));
        return out;
    }

    // ===================== 主岛 =====================
    private static InteractionSystem island(World world, ToolBelt tools, CollectionState col) {
        IslandMap map = world.island();
        InteractionSystem s = new InteractionSystem();

        s.add(at(map, "house_door", Landmark.HOUSE_DOOR, 36f, () -> "Enter house",
                ctx -> ctx.message("Your house - display room coming soon")));

        s.add(at(map, "tool_shed", Landmark.TOOL_SHED, 36f,
                () -> tools.has(ToolType.METAL_DETECTOR) ? "Tool shed" : "Take the Metal Detector",
                ctx -> {
                    if (!ctx.tools().has(ToolType.METAL_DETECTOR)) ctx.grantTool(ToolType.METAL_DETECTOR);
                    else ctx.message("Empty hooks. Gear found so far: " + ctx.tools().getOwnedCount() + "/5");
                }));

        // 悬崖锚点：崖脚（站位格）与崖顶（锚点上方第一格崖顶）各一个点，互不重叠
        GridPoint2 base = map.marker("climb_base"), top = map.marker("climb_top");
        s.add(tile("cliff_anchor", base, 40f,
                () -> tools.has(ToolType.CLIMBING_ROPE) ? "Climb up (rope)" : "Inspect cliff anchor",
                ctx -> {
                    if (ctx.tools().has(ToolType.CLIMBING_ROPE)) ctx.climb(true);
                    else ctx.message("Iron anchor bolts in a sheer cliff. You need a Climbing Rope to get up there");
                }));
        s.add(tile("cliff_top", top, 24f, () -> "Climb down (rope)", ctx -> ctx.climb(false))
                .setEnabledWhen(() -> tools.has(ToolType.CLIMBING_ROPE)));

        s.add(at(map, "watchtower", Landmark.WATCHTOWER, 64f,
                () -> tools.has(ToolType.DIVING_GEAR) ? "Look out from the tower" : "Open the tower crate",
                ctx -> {
                    if (!ctx.tools().has(ToolType.DIVING_GEAR)) ctx.grantTool(ToolType.DIVING_GEAR);
                    else ctx.message(ctx.tools().has(ToolType.CAMERA)
                            ? "What a view - the whole island. (F with the Camera to photograph it)"
                            : "What a view - the whole island. You can see the wreck in the west lagoon");
                }));

        s.add(at(map, "shipwreck", Landmark.SHIPWRECK, 72f, () -> "Inspect shipwreck",
                ctx -> ctx.message(ctx.tools().has(ToolType.DIVING_GEAR)
                        ? "The hull is sealed on this side. Swim around to the hatch on the west, deep-water side"
                        : "A wreck sitting in deep water. You need Diving Gear - its hatch is on the deep side")));

        Portal hatch = world.portal("wreck_hatch");
        s.add(portal(hatch, () -> "Dive into the wreck", ctx -> {
            if (ctx.tools().has(ToolType.DIVING_GEAR)) ctx.travel(hatch);
            else ctx.message("You need Diving Gear to dive into the wreck");
        }));

        Portal caveDoor = world.portal("cave_enter");
        s.add(portal(caveDoor,
                () -> tools.has(ToolType.HEADLAMP) ? "Enter the dark cave" : "Peer into cave",
                ctx -> {
                    if (ctx.tools().has(ToolType.HEADLAMP)) ctx.travel(caveDoor);
                    else ctx.message("Pitch black. Too dark to go any deeper - you need a Headlamp");
                }));

        s.add(at(map, "radio_station", Landmark.RADIO_STATION, 56f, () -> "Inspect radio station",
                ctx -> {
                    CollectionState c = ctx.collection();
                    if (c.isVaultRevealed()) {
                        ctx.message("Your photos match the panel diagrams: the vault hatch is in the north-west corner");
                    } else if (ctx.tools().has(ToolType.CAMERA)) {
                        ctx.message("A panel shows three diagrams: a mural, a tower, a ship. Clue photos: "
                                + c.getCluePhotoCount() + "/" + PhotoSubject.clueCount());
                    } else {
                        ctx.message("Dead radio, sealed vault. Photo evidence of three landmarks might reveal it");
                    }
                }));

        s.add(tile("radio_vault", map.marker("vault"), 24f, () -> "Vault hatch",
                ctx -> ctx.message("The vault hatch! Sealed tight - there must be a way to open it"))
                .setEnabledWhen(col::isVaultRevealed));
        return s;
    }

    // ===================== 沉船舱室 =====================
    private static InteractionSystem wreck(World world, ToolBelt tools) {
        IslandMap map = world.map(AreaId.WRECK);
        InteractionSystem s = new InteractionSystem();
        Portal exit = world.portal("wreck_exit");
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

        // 暗舱宝箱：没有头灯时不可见、不可交互（暗舱地板本身也需要头灯才能走进去）；内容批4
        s.add(tile("dark_chest", map.marker("dark_chest"), 20f, () -> "Sea chests",
                ctx -> ctx.message("Two heavy sea chests, rusted shut. Something brass glints through the cracks"))
                .setEnabledWhen(() -> tools.has(ToolType.HEADLAMP)));
        return s;
    }

    // ===================== 黑暗洞穴 =====================
    private static InteractionSystem cave(World world, ToolBelt tools) {
        IslandMap map = world.map(AreaId.CAVE);
        InteractionSystem s = new InteractionSystem();
        Portal exit = world.portal("cave_exit");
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
