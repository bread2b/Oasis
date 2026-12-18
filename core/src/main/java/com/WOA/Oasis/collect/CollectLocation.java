package com.WOA.Oasis.collect;

import com.WOA.Oasis.tools.ToolType;

/**
 * 收藏品的获取地点（批2 定稿，批4 按它把收藏品放进世界）。
 * gate = 到达/取得需要的道具，null = 自由探索即可。AcquisitionRecord.locationId 存 {@link #id}。
 * 名字只给方向感，不给坐标；真正的位置由批4 在地图上挂。
 */
public enum CollectLocation {
    HOUSE_YARD("house_yard", "Around the house", null),
    BEACH("beach", "Beach", null),
    DUNE_DIG("dune_dig", "Dune dig site", ToolType.METAL_DETECTOR),
    BEACH_CACHE("beach_cache", "Palm tree cache", ToolType.METAL_DETECTOR),   // 隐藏地点 1
    JUNGLE("jungle", "Jungle", null),
    CRASH_SITE("crash_site", "Crash site", null),
    CRATER("crater", "Meteor crater", null),
    RUINS_GARAGE("ruins_garage", "Ruined garage", null),
    RUINS_HALL("ruins_hall", "Abandoned hall", null),
    LAGOON_DOCK("lagoon_dock", "Lagoon dock", null),
    WATCHTOWER("watchtower", "Cliff watchtower", ToolType.CLIMBING_ROPE),    // 隐藏地点 2
    SHIPWRECK("shipwreck", "Shipwreck", ToolType.DIVING_GEAR),               // 隐藏地点 3
    CAVE("cave", "Dark cave", ToolType.HEADLAMP),                            // 隐藏地点 4
    RADIO_VAULT("radio_vault", "Radio station vault", ToolType.CAMERA);      // 隐藏地点 5（相机线索）

    public final String id;
    public final String label;
    public final ToolType gate;

    CollectLocation(String id, String label, ToolType gate) {
        this.id = id;
        this.label = label;
        this.gate = gate;
    }

    /** 5 个定版隐藏探索地点之一 */
    public boolean isHiddenSpot() {
        return this == BEACH_CACHE || this == WATCHTOWER || this == SHIPWRECK || this == CAVE || this == RADIO_VAULT;
    }

    /** 存档里的 locationId → 枚举；未知返回 null */
    public static CollectLocation byId(String id) {
        if (id == null) return null;
        for (CollectLocation l : values()) {
            if (l.id.equals(id)) return l;
        }
        return null;
    }
}
