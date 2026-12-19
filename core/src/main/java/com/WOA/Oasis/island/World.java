package com.WOA.Oasis.island;

import com.badlogic.gdx.math.GridPoint2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;

/**
 * 全部场景（主岛 + 内景）与它们之间的传送点（批3）。纯数据、不依赖 GL，headless 可测。
 *
 * 主岛上额外登记的标记点（{@link IslandMap#marker}）：
 * - "wreck_hatch"：沉船西侧（深水一侧）的舱口，站位在深水里 → 只有潜水装备能到；
 * - "climb_base" / "climb_top"：悬崖锚点下方站位 / 锚点上方第一格崖顶（攀爬的起止点）；
 * - "vault"：电台站内的宝库门（拍齐 3 张线索照片后显形；批4 起是传送点 vault_door → 宝库内景，门控 Gate.CLUES）。
 * 生成器登记的标记点（批4）：crash_item / crater / dock_end / boat / cart_home 与无门控收藏品的摆放格，见 IslandGenerator。
 */
public final class World {

    /** 沉船舱口：船体西侧中间那格深水 */
    private static final GridPoint2 WRECK_HATCH = new GridPoint2(19, 38);
    /** 宝库舱门：电台站西北角地面 */
    private static final GridPoint2 VAULT = new GridPoint2(57, 58);

    private final EnumMap<AreaId, IslandMap> maps = new EnumMap<>(AreaId.class);
    private final List<Portal> portals = new ArrayList<>();

    private World(IslandMap island) {
        maps.put(AreaId.ISLAND, island);
        maps.put(AreaId.WRECK, InteriorLayouts.build(AreaId.WRECK));
        maps.put(AreaId.CAVE, InteriorLayouts.build(AreaId.CAVE));
        maps.put(AreaId.VAULT, InteriorLayouts.build(AreaId.VAULT));
        maps.put(AreaId.HOUSE, InteriorLayouts.build(AreaId.HOUSE));

        GridPoint2 anchor = island.landmarkTile(Landmark.CLIFF_ANCHOR);
        GridPoint2 base = island.approachTile(Landmark.CLIFF_ANCHOR);
        int ty = anchor.y;
        while (ty < island.getHeightTiles() && island.tileAt(anchor.x, ty) != TileType.PLATEAU) ty++;
        island.putMarker("climb_base", new GridPoint2(base));
        island.putMarker("climb_top", new GridPoint2(anchor.x, ty));
        island.putMarker("wreck_hatch", new GridPoint2(WRECK_HATCH));
        island.putMarker("vault", new GridPoint2(VAULT));

        IslandMap wreck = maps.get(AreaId.WRECK), cave = maps.get(AreaId.CAVE);
        GridPoint2 caveDoor = island.approachTile(Landmark.CAVE_ENTRANCE);
        portals.add(new Portal("wreck_hatch", AreaId.ISLAND, new GridPoint2(WRECK_HATCH), 20f,
                AreaId.WRECK, wreck.marker("entry"), Gate.DIVE));
        portals.add(new Portal("wreck_exit", AreaId.WRECK, wreck.marker("entry"), 20f,
                AreaId.ISLAND, new GridPoint2(WRECK_HATCH), Gate.NONE));
        portals.add(new Portal("cave_enter", AreaId.ISLAND, new GridPoint2(caveDoor), 30f,
                AreaId.CAVE, cave.marker("entry"), Gate.LIGHT));
        portals.add(new Portal("cave_exit", AreaId.CAVE, cave.marker("entry"), 22f,
                AreaId.ISLAND, new GridPoint2(caveDoor), Gate.NONE));
        // 批4：宝库门（电台站西北角）。门控 = 3 张线索照片；推车可以通过（坡道门，不是舱口）
        IslandMap vault = maps.get(AreaId.VAULT);
        portals.add(new Portal("vault_door", AreaId.ISLAND, new GridPoint2(VAULT), 22f,
                AreaId.VAULT, vault.marker("entry"), Gate.CLUES));
        portals.add(new Portal("vault_exit", AreaId.VAULT, vault.marker("entry"), 22f,
                AreaId.ISLAND, new GridPoint2(VAULT), Gate.NONE));
        // 批5：房子门 ⇄ 收藏室（门外出生点 = 房门前一格）
        IslandMap house = maps.get(AreaId.HOUSE);
        GridPoint2 front = island.approachTile(Landmark.HOUSE_DOOR);
        portals.add(new Portal("house_enter", AreaId.ISLAND, new GridPoint2(front), 24f,
                AreaId.HOUSE, house.marker("entry"), Gate.NONE));
        portals.add(new Portal("house_exit", AreaId.HOUSE, house.marker("entry"), 22f,
                AreaId.ISLAND, new GridPoint2(front), Gate.NONE));
    }

    public static World create() {
        return new World(IslandMap.generate());
    }

    public IslandMap map(AreaId area) {
        return maps.get(area);
    }

    public IslandMap island() {
        return maps.get(AreaId.ISLAND);
    }

    public List<Portal> portals() {
        return Collections.unmodifiableList(portals);
    }

    public Portal portal(String id) {
        for (Portal p : portals) if (p.id.equals(id)) return p;
        return null;
    }

    /**
     * 跨场景可达性：从 (area, sx, sy) 出发按能力 4 邻域 BFS；某传送点的站位可达且能力满足其门控时，
     * 从目标场景的落点继续 BFS，直到不再扩展。返回各场景的可达格（未到达的场景是全 false）。
     */
    public EnumMap<AreaId, boolean[][]> reachable(AreaId area, int sx, int sy, MoveAbilities abilities) {
        EnumMap<AreaId, boolean[][]> out = new EnumMap<>(AreaId.class);
        for (AreaId a : AreaId.values()) {
            IslandMap m = maps.get(a);
            out.put(a, new boolean[m.getWidthTiles()][m.getHeightTiles()]);
        }
        List<Object[]> seeds = new ArrayList<>();
        seeds.add(new Object[]{area, new GridPoint2(sx, sy)});
        while (!seeds.isEmpty()) {
            Object[] s = seeds.remove(seeds.size() - 1);
            AreaId a = (AreaId) s[0];
            GridPoint2 p = (GridPoint2) s[1];
            boolean[][] acc = out.get(a);
            if (!maps.get(a).inBounds(p.x, p.y) || acc[p.x][p.y]) continue;
            boolean[][] r = maps.get(a).reachableFrom(p.x, p.y, abilities);
            boolean grew = false;
            for (int x = 0; x < acc.length; x++) {
                for (int y = 0; y < acc[0].length; y++) {
                    if (r[x][y] && !acc[x][y]) { acc[x][y] = true; grew = true; }
                }
            }
            if (!grew) continue;
            for (Portal pt : portals) {
                if (pt.from == a && acc[pt.stand.x][pt.stand.y] && abilities.allows(pt.gate)) {
                    seeds.add(new Object[]{pt.to, pt.arrival});
                }
            }
        }
        return out;
    }
}
