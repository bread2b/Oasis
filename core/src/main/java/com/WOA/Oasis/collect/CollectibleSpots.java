package com.WOA.Oasis.collect;

import com.badlogic.gdx.math.GridPoint2;

import com.WOA.Oasis.collect.CollectibleSpot.Kind;
import com.WOA.Oasis.collect.CollectibleSpot.Visibility;
import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.Landmark;
import com.WOA.Oasis.island.World;
import com.WOA.Oasis.tools.DigSite;
import com.WOA.Oasis.tools.DigSites;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 30 件收藏品在世界里的摆放（批4，按批2 分布表 docs 第 4 节逐件落地）。坐标全部来自地图标记点：
 * 主岛的由 IslandGenerator 登记（crash_item / crater / boat / dock_end / yard_crate / beach_* / garage_* / hall_*），
 * 内景的来自 InteriorLayouts 的布局字符，埋藏点来自 {@link DigSites}，瞭望塔用地标。
 * headless 测试逐件校验：每件恰好一处、场景/门控与 CollectLocation 一致、无道具不可达/有道具可达、大型件推车可达。
 */
public final class CollectibleSpots {

    /** 瞭望塔顶木箱（交互点 id，CHEST 类收藏品的 sourceId） */
    public static final String TOWER_CHEST = "tower_chest";

    private final List<CollectibleSpot> all;

    private CollectibleSpots(List<CollectibleSpot> all) {
        this.all = Collections.unmodifiableList(all);
    }

    public List<CollectibleSpot> all() { return all; }

    public CollectibleSpot get(String collectibleId) {
        for (CollectibleSpot s : all) if (s.collectibleId.equals(collectibleId)) return s;
        return null;
    }

    public List<CollectibleSpot> in(AreaId area) {
        List<CollectibleSpot> out = new ArrayList<>();
        for (CollectibleSpot s : all) if (s.area == area) out.add(s);
        return out;
    }

    public List<CollectibleSpot> bySource(String sourceId) {
        List<CollectibleSpot> out = new ArrayList<>();
        for (CollectibleSpot s : all) if (sourceId.equals(s.sourceId)) out.add(s);
        return out;
    }

    public static CollectibleSpots build(World world) {
        IslandMap island = world.island();
        IslandMap wreck = world.map(AreaId.WRECK), cave = world.map(AreaId.CAVE), vault = world.map(AreaId.VAULT);
        List<CollectibleSpot> l = new ArrayList<>();

        // ---- 无门控（11 件）----
        l.add(pick("vinyl_record", AreaId.ISLAND, island.marker("yard_crate"), below(island.marker("yard_crate")),
                Visibility.ALWAYS, "Search the crate:", true));
        l.add(pick("mechanical_watch", AreaId.ISLAND, island.marker("beach_watch"), Visibility.ALWAYS, "Pick up"));
        l.add(pick("golden_conch", AreaId.ISLAND, island.marker("beach_conch"), Visibility.ALWAYS, "Pick up"));
        l.add(pick("rare_butterfly", AreaId.ISLAND, island.marker("jungle_butterfly"), Visibility.NIGHT, "Net the"));
        l.add(large("plane_propeller", AreaId.ISLAND, island.marker("crash_item"), island.marker("crash_item")));
        l.add(pick("meteorite_fragment", AreaId.ISLAND, island.marker("crater"), Visibility.ALWAYS, "Pry loose the"));
        l.add(large("vintage_scooter", AreaId.ISLAND, island.marker("garage_scooter"), island.marker("garage_scooter")));
        l.add(large("arcade_cabinet", AreaId.ISLAND, island.marker("garage_arcade"), island.marker("garage_arcade")));
        l.add(pick("mini_crt_tv", AreaId.ISLAND, island.marker("hall_tv"), Visibility.ALWAYS, "Take the"));
        l.add(pick("electric_guitar", AreaId.ISLAND, island.marker("hall_guitar"), Visibility.ALWAYS, "Take the"));
        // 摩托艇靠在码头西端的浅水里：推车停在栈道尽头，用绞盘拖上推车（水边拖运）
        l.add(large("motorboat", AreaId.ISLAND, island.marker("boat"), island.marker("dock_end")));

        // ---- 探测器：埋藏点（沙丘 1 件 + 棕榈缓存 3 件）----
        for (DigSite s : DigSites.all()) {
            for (String id : s.collectibles) {
                l.add(new CollectibleSpot(id, s.area, new GridPoint2(s.tx, s.ty), new GridPoint2(s.tx, s.ty), Kind.DIG,
                        s.id, Visibility.ALWAYS, "Dig up", true));
            }
        }

        // ---- 攀爬绳：瞭望塔（塔下木箱 3 件 + 爬梯子到塔顶 1 件）----
        GridPoint2 tower = island.landmarkTile(Landmark.WATCHTOWER), towerStand = island.approachTile(Landmark.WATCHTOWER);
        for (String id : new String[]{"nautical_chart", "night_vision_monocular", "movie_poster_tube"}) {
            l.add(new CollectibleSpot(id, AreaId.ISLAND, tower, towerStand, Kind.CHEST, TOWER_CHEST,
                    Visibility.ALWAYS, "Open the tower chest:", true));
        }
        GridPoint2 ladder = ladderTile(island);
        // tile = 塔顶平台上（只用于绘制），stand = 梯子脚
        l.add(new CollectibleSpot("weather_device", AreaId.ISLAND, new GridPoint2(ladder.x + 2, ladder.y + 4), ladder, Kind.LADDER,
                null, Visibility.ALWAYS, "Climb the tower ladder for the", true));

        // ---- 潜水装备：沉船（明处 3 件；暗舱 2 件还要头灯）----
        l.add(pick("shipwreck_bell", AreaId.WRECK, wreck.marker("bell"), Visibility.ALWAYS, "Unbolt the"));
        l.add(pick("limited_sneakers", AreaId.WRECK, wreck.marker("sneakers"), Visibility.ALWAYS, "Open the duffel:"));
        l.add(pick("pearl_necklace", AreaId.WRECK, wreck.marker("pearls"), Visibility.ALWAYS, "Crack the stateroom safe:"));
        l.add(pick("brass_astrolabe", AreaId.WRECK, wreck.marker("dark_chest"), Visibility.LAMP_ON, "Open the sea chest:"));
        l.add(pick("brass_diving_helmet", AreaId.WRECK, wreck.marker("dark_locker"), Visibility.LAMP_ON, "Open the locker:"));

        // ---- 头灯：黑暗洞穴（头灯开着才看得见）----
        l.add(pick("ammonite_fossil", AreaId.CAVE, cave.marker("ammonite"), Visibility.LAMP_ON, "Chip out the"));
        l.add(pick("emerald_crystal", AreaId.CAVE, cave.marker("emerald"), Visibility.LAMP_ON, "Pry out the"));
        l.add(pick("crystal_skull", AreaId.CAVE, cave.marker("skull"), Visibility.LAMP_ON, "Lift the"));

        // ---- 照相机线索：电台站宝库 ----
        l.add(pick("camcorder_1987", AreaId.VAULT, vault.marker("camcorder"), Visibility.ALWAYS, "Take the"));
        l.add(pick("sonar_detector", AreaId.VAULT, vault.marker("sonar"), Visibility.ALWAYS, "Take the"));
        l.add(large("bronze_statue", AreaId.VAULT, vault.marker("statue"), vault.marker("statue")));

        return new CollectibleSpots(l);
    }

    /** 瞭望塔西侧的梯子脚（塔占地最西一列再往西一格，与塔底同一行） */
    public static GridPoint2 ladderTile(IslandMap island) {
        GridPoint2 tower = island.landmarkTile(Landmark.WATCHTOWER);   // (TOWER_X + 1, TOWER_Y)
        return new GridPoint2(tower.x - 2, tower.y);
    }

    private static GridPoint2 below(GridPoint2 p) {
        return new GridPoint2(p.x, p.y - 1);
    }

    private static CollectibleSpot pick(String id, AreaId area, GridPoint2 tile, Visibility vis, String verb) {
        return pick(id, area, tile, tile, vis, verb, false);
    }

    private static CollectibleSpot pick(String id, AreaId area, GridPoint2 tile, GridPoint2 stand, Visibility vis, String verb,
                                        boolean hidden) {
        if (tile == null) throw new IllegalStateException("no map marker for " + id);
        return new CollectibleSpot(id, area, tile, stand, Kind.PICKUP, null, vis, verb, hidden);
    }

    private static CollectibleSpot large(String id, AreaId area, GridPoint2 tile, GridPoint2 stand) {
        if (tile == null || stand == null) throw new IllegalStateException("no map marker for " + id);
        return new CollectibleSpot(id, area, tile, stand, Kind.LARGE, null, Visibility.ALWAYS, "Load onto the cart:", false);
    }
}
