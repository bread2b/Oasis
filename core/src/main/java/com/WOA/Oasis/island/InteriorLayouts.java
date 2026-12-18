package com.WOA.Oasis.island;

import com.badlogic.gdx.math.GridPoint2;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 小型内景（批3）：沉船舱室、黑暗洞穴。用 ASCII 布局描述（第一行 = 最北），固定不变，headless 可测。
 *
 * 图例：
 * <pre>
 *  #  岩壁 ROCK            .  洞穴地面 CAVE_FLOOR       ~  地下浅水 SHALLOW_WATER
 *  H  船壳 HULL            :  甲板 DECK                 d  暗舱地板 DARK_DECK（需头灯）
 *  E  入口/出口（地面 + 标记 "entry"）
 *  m  洞穴壁画（岩壁 + 标记 "mural"，相机线索）       K  照相机台（地面 + 木箱占地 + 标记 "camera"）
 *  n  沉船铭牌（船壳 + 标记 "nameplate"，相机线索）  L  头灯木箱（甲板 + 木箱占地 + 标记 "headlamp"）
 *  X  暗舱宝箱位（暗舱地板 + 标记 "dark_chest"，批4 放星盘/潜水头盔）
 *  b  木桶（甲板 + 桶占地）
 * </pre>
 * 布局改动后跑 headless 测试（入口→各标记的可达性、暗舱门控）。
 */
public final class InteriorLayouts {

    private InteriorLayouts() {}

    /** 黑暗洞穴：入口在西南，左侧斜隧道 → 地下水潭大厅 → 北墙壁画 → 东侧下行隧道 → 东南深处的照相机。40x24 */
    static final String[] CAVE = {
        "########################################",
        "####################m###################",
        "#########.......####.....###############",
        "#######...........#.......##############",
        "######......~~.............#############",
        "######.....~~~~.....##......############",
        "#######....~~~~....####......###########",
        "########....~~....######......##########",
        "#########........########......#########",
        "##########......##########.....#########",
        "###########....############.....########",
        "###########...##############.....#######",
        "##########....###############.....######",
        "#########....#################....######",
        "########....##################.....#####",
        "#######....######################...####",
        "######....#######################...####",
        "#####....##################.......######",
        "#####...##################....K....#####",
        "####....##################.........#####",
        "####...####################.......######",
        "####..E.################################",
        "####....################################",
        "########################################",
    };

    /** 沉船舱室（水下）：西侧舱口进入 → 主通道；北侧货舱、东北船长室（头灯木箱、铭牌），东南暗舱。30x13 */
    static final String[] WRECK = {
        "HHHHHHHHHHHHHHHHHHHHHHHHHHHHHH",
        "HHHHHHHHHHHHHHHHHHHHHHnHHHHHHH",
        "HHHH::::::::HHHHHHHH:::::::HHH",
        "HHH::b:::b:::HHHHHH:::::::::HH",
        "HHH::::::::::HHHHHH::::::L::HH",
        "HE::::::::::::::::::::::::::HH",
        "HHH::::::::::HHHHHH:::::::::HH",
        "HHHH::b::::HHHHHHHHHH::HHHHHHH",
        "HHHHHHHHHHHHHHHHHHdddddddddHHH",
        "HHHHHHHHHHHHHHHHHddddddddXddHH",
        "HHHHHHHHHHHHHHHHHHddddddddddHH",
        "HHHHHHHHHHHHHHHHHHHHHHHHHHHHHH",
        "HHHHHHHHHHHHHHHHHHHHHHHHHHHHHH",
    };

    public static IslandMap build(AreaId area) {
        return switch (area) {
            case CAVE -> parse(CAVE, Region.CAVE, false);
            case WRECK -> parse(WRECK, Region.LAGOON, true);
            case ISLAND -> throw new IllegalArgumentException("ISLAND is generated, not a layout");
        };
    }

    static IslandMap parse(String[] rows, Region region, boolean underwater) {
        int h = rows.length, w = rows[0].length();
        TileType[][] tiles = new TileType[w][h];
        Region[][] regions = new Region[w][h];
        boolean[][] solid = new boolean[w][h];
        List<Prop> props = new ArrayList<>();
        Map<String, GridPoint2> markers = new HashMap<>();
        for (int r = 0; r < h; r++) {
            String row = rows[r];
            if (row.length() != w) throw new IllegalStateException("layout row " + r + " has length " + row.length() + ", expected " + w);
            int y = h - 1 - r;   // 第一行是最北
            for (int x = 0; x < w; x++) {
                char c = row.charAt(x);
                regions[x][y] = region;
                TileType t;
                switch (c) {
                    case '#' -> t = TileType.ROCK;
                    case '.' -> t = TileType.CAVE_FLOOR;
                    case '~' -> t = TileType.SHALLOW_WATER;
                    case 'H' -> t = TileType.HULL;
                    case ':' -> t = TileType.DECK;
                    case 'd' -> t = TileType.DARK_DECK;
                    case 'E' -> { t = underwater ? TileType.DECK : TileType.CAVE_FLOOR; markers.put("entry", new GridPoint2(x, y)); }
                    case 'm' -> { t = TileType.ROCK; markers.put("mural", new GridPoint2(x, y)); }
                    case 'n' -> { t = TileType.HULL; markers.put("nameplate", new GridPoint2(x, y)); }
                    case 'K' -> { t = TileType.CAVE_FLOOR; markers.put("camera", new GridPoint2(x, y)); props.add(new Prop(PropType.CRATE, x, y)); solid[x][y] = true; }
                    case 'L' -> { t = TileType.DECK; markers.put("headlamp", new GridPoint2(x, y)); props.add(new Prop(PropType.CRATE, x, y)); solid[x][y] = true; }
                    case 'X' -> { t = TileType.DARK_DECK; markers.put("dark_chest", new GridPoint2(x, y)); }
                    case 'b' -> { t = TileType.DECK; props.add(new Prop(PropType.BARREL, x, y)); solid[x][y] = true; }
                    default -> throw new IllegalStateException("unknown layout char '" + c + "'");
                }
                tiles[x][y] = t;
            }
        }
        if (!markers.containsKey("entry")) throw new IllegalStateException("layout has no entry 'E'");
        props.sort(Comparator.comparingInt((Prop p) -> -p.ty).thenComparingInt(p -> p.tx));
        return new IslandMap(tiles, regions, solid, props, markers, underwater);
    }
}
