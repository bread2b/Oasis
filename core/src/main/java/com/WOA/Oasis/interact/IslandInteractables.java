package com.WOA.Oasis.interact;

import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.Landmark;

/**
 * 岛上的交互点登记（批1）：位置取自地图地标，文字全部是“看见想要的东西 → 知道缺什么工具”的提示。
 * 本批只提示不发放：工具棚的金属探测器在批3 发放（届时改这里的 action，并按 tools().has 换提示）。
 * 默认字体没有中文，文字用英文。
 */
public final class IslandInteractables {

    private IslandInteractables() {}

    public static InteractionSystem build(IslandMap map) {
        InteractionSystem s = new InteractionSystem();

        s.add(at(map, "house_door", Landmark.HOUSE_DOOR, 36f, "Enter house",
                ctx -> ctx.message("Your house - display room coming soon")));

        s.add(at(map, "tool_shed", Landmark.TOOL_SHED, 36f, "Open tool shed",
                ctx -> ctx.message("A Metal Detector hangs on the wall. You can't take it yet")));

        s.add(at(map, "cliff_anchor", Landmark.CLIFF_ANCHOR, 56f, "Inspect cliff anchor",
                ctx -> ctx.message("Iron anchor bolts in the rock. A Climbing Rope would get you up there")));

        s.add(at(map, "watchtower", Landmark.WATCHTOWER, 64f, "Look at watchtower",
                ctx -> ctx.message("An old watchtower. Something is up there - find a way to climb")));

        s.add(at(map, "shipwreck", Landmark.SHIPWRECK, 72f, "Inspect shipwreck",
                ctx -> ctx.message("A wreck in the deep water. You'd need Diving Gear to get inside")));

        s.add(at(map, "cave_entrance", Landmark.CAVE_ENTRANCE, 56f, "Peer into cave",
                ctx -> ctx.message("Pitch black inside. You need a Headlamp")));

        s.add(at(map, "radio_station", Landmark.RADIO_STATION, 56f, "Inspect radio station",
                ctx -> ctx.message("Dead radio, sealed vault door. Photo evidence of three landmarks might open it")));

        return s;
    }

    private static Interactable at(IslandMap map, String id, Landmark l, float radius, String prompt, Interactable.Action a) {
        return new Interactable(id, map.landmarkCenterX(l), map.landmarkCenterY(l), radius, prompt, a);
    }
}
