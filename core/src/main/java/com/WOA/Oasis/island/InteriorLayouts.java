package com.WOA.Oasis.island;

import com.badlogic.gdx.math.GridPoint2;

import com.WOA.Oasis.collect.DisplaySlot;
import com.WOA.Oasis.collect.DisplaySlots;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 小型内景（批3，批4 加收藏品位置与宝库）：沉船舱室、黑暗洞穴、电台站宝库。
 * 用 ASCII 布局描述（第一行 = 最北），固定不变，headless 可测。
 *
 * 图例：
 * <pre>
 *  #  岩壁 ROCK            .  洞穴地面 CAVE_FLOOR       ~  地下浅水 SHALLOW_WATER
 *  H  船壳 HULL            :  甲板 DECK                 d  暗舱地板 DARK_DECK（需头灯）
 *  W  墙 WALL              f  水泥地 FLOOR
 *  E  入口/出口（场景地面 + 标记 "entry"）
 *  m  洞穴壁画（岩壁 + 标记 "mural"，相机线索）       K  照相机台（地面 + 木箱占地 + 标记 "camera"）
 *  n  沉船铭牌（船壳 + 标记 "nameplate"，相机线索）  L  头灯木箱（甲板 + 木箱占地 + 标记 "headlamp"）
 *  X  暗舱宝箱（暗舱地板 + 标记 "dark_chest"：星盘）  Y  暗舱装备柜（暗舱地板 + 标记 "dark_locker"：潜水头盔）
 *  b  木桶（甲板 + 桶占地）
 *  收藏品位置（场景地面 + 标记，名字见 {@link #ITEM_MARKERS}，收藏品摆放见 collect.CollectibleSpots）：
 *   洞穴  a 菊石化石  g 祖母绿原石  k 水晶头骨
 *   沉船  B 船钟（主通道甲板）  S 限量球鞋（货舱）  P 珍珠项链（船长室保险柜）
 *   宝库  c 掌上摄像机  s 声呐探测仪  T 青铜雕像（大型，推车运）
 *  o  小件展台占地 / G 大件地台占地（房子，地面 + 实心；由 {@link DisplaySlots} 生成，见 {@link #house()}）
 * </pre>
 * 布局改动后跑 headless 测试（入口→各标记的可达性、暗舱门控、推车能否到达）。
 */
public final class InteriorLayouts {

    private InteriorLayouts() {}

    /** 布局字符 → 收藏品标记名（地面格，不占地） */
    static final Map<Character, String> ITEM_MARKERS = Map.of(
            'a', "ammonite", 'g', "emerald", 'k', "skull",
            'B', "bell", 'S', "sneakers", 'P', "pearls",
            'c', "camcorder", 's', "sonar", 'T', "statue");

    /** 黑暗洞穴：入口在西南，左侧斜隧道 → 地下水潭大厅 → 北墙壁画 → 东侧下行隧道 → 东南深处的照相机与内室。40x24 */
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
        "##########......##########....g#########",
        "###########....############.....########",
        "###########...##############.....#######",
        "##########a...###############.....######",
        "#########....#################....######",
        "########....##################.....#####",
        "#######....######################...####",
        "######....#######################...####",
        "#####....##################.......######",
        "#####...##################....K....#####",
        "####....##################.........#####",
        "####...####################....k..######",
        "####..E.################################",
        "####....################################",
        "########################################",
    };

    /** 沉船舱室（水下）：西侧舱口进入 → 主通道；北侧货舱、东北船长室（头灯木箱、铭牌），东南暗舱。30x13 */
    static final String[] WRECK = {
        "HHHHHHHHHHHHHHHHHHHHHHHHHHHHHH",
        "HHHHHHHHHHHHHHHHHHHHHHnHHHHHHH",
        "HHHH::S:::::HHHHHHHH:::::::HHH",
        "HHH::b:::b:::HHHHHH:::P:::::HH",
        "HHH::::::::::HHHHHH::::::L::HH",
        "HE:::::::::::::B::::::::::::HH",
        "HHH::::::::::HHHHHH:::::::::HH",
        "HHHH::b::::HHHHHHHHHH::HHHHHHH",
        "HHHHHHHHHHHHHHHHHHdddddddddHHH",
        "HHHHHHHHHHHHHHHHHddddddddXddHH",
        "HHHHHHHHHHHHHHHHHHYdddddddddHH",
        "HHHHHHHHHHHHHHHHHHHHHHHHHHHHHH",
        "HHHHHHHHHHHHHHHHHHHHHHHHHHHHHH",
    };

    /**
     * 电台站宝库（批4）：从电台站西北角的门下坡进入（南侧入口），水泥地小厅。
     * 两侧货架上是掌上摄像机与声呐探测仪，正北的基座上是青铜雕像（大型，推车能推进来装车）。18x11
     */
    static final String[] VAULT = {
        "WWWWWWWWWWWWWWWWWW",
        "WWWWWWWWfffWWWWWWW",
        "WWfffffffTfffffffW",
        "WWcffffffffffffsWW",
        "WWffffffffffffffWW",
        "WWffffffffffffffWW",
        "WWWfffffffffffWWWW",
        "WWWWWfffffffWWWWWW",
        "WWWWWWfffffWWWWWWW",
        "WWWWWWWfEfWWWWWWWW",
        "WWWWWWWWWWWWWWWWWW",
    };

    /**
     * 房子内景布局（批5）：32x17，四周是墙，南侧入口 E；展台 'o' / 地台 'G' 的占地与墙面展位都来自 {@link DisplaySlots}
     * （单一数据源，改展位只改那一处）。墙面展位在北墙（W 墙格）上，不占额外格。
     */
    static String[] house() {
        int w = DisplaySlots.ROOM_W, h = DisplaySlots.ROOM_H;
        char[][] g = new char[h][w];   // g[row][x]，row 0 = 最北
        for (int r = 0; r < h; r++) {
            for (int x = 0; x < w; x++) {
                boolean wall = r <= 1 || r >= h - 2 || x == 0 || x == w - 1;
                g[r][x] = wall ? 'W' : 'f';
            }
        }
        for (DisplaySlot s : DisplaySlots.all()) {
            if (s.type == DisplaySlot.Type.WALL) continue;
            for (int dx = 0; dx < s.w; dx++) {
                for (int dy = 0; dy < s.h; dy++) {
                    g[h - 1 - (s.ty + dy)][s.tx + dx] = s.type == DisplaySlot.Type.LARGE ? 'G' : 'o';
                }
            }
        }
        g[h - 1 - DisplaySlots.ENTRY_Y][DisplaySlots.ENTRY_X] = 'E';
        String[] rows = new String[h];
        for (int r = 0; r < h; r++) rows[r] = new String(g[r]);
        return rows;
    }

    public static IslandMap build(AreaId area) {
        return switch (area) {
            case CAVE -> parse(CAVE, Region.CAVE, false, TileType.CAVE_FLOOR);
            case WRECK -> parse(WRECK, Region.LAGOON, true, TileType.DECK);
            case VAULT -> parse(VAULT, Region.RUINS, false, TileType.FLOOR);
            case HOUSE -> parse(house(), Region.MEADOW, false, TileType.FLOOR);
            case ISLAND -> throw new IllegalArgumentException("ISLAND is generated, not a layout");
        };
    }

    /** @param ground 入口与收藏品标记格的地面（洞穴地面 / 甲板 / 水泥地） */
    static IslandMap parse(String[] rows, Region region, boolean underwater, TileType ground) {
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
                String item = ITEM_MARKERS.get(c);
                if (item != null) {
                    t = ground;
                    if (markers.put(item, new GridPoint2(x, y)) != null) throw new IllegalStateException("duplicate marker " + item);
                } else switch (c) {
                    case '#' -> t = TileType.ROCK;
                    case '.' -> t = TileType.CAVE_FLOOR;
                    case '~' -> t = TileType.SHALLOW_WATER;
                    case 'H' -> t = TileType.HULL;
                    case ':' -> t = TileType.DECK;
                    case 'd' -> t = TileType.DARK_DECK;
                    case 'W' -> t = TileType.WALL;
                    case 'f' -> t = TileType.FLOOR;
                    case 'o', 'G' -> { t = TileType.FLOOR; solid[x][y] = true; }   // 展台 / 地台占地
                    case 'E' -> { t = ground; markers.put("entry", new GridPoint2(x, y)); }
                    case 'm' -> { t = TileType.ROCK; markers.put("mural", new GridPoint2(x, y)); }
                    case 'n' -> { t = TileType.HULL; markers.put("nameplate", new GridPoint2(x, y)); }
                    case 'K' -> { t = TileType.CAVE_FLOOR; markers.put("camera", new GridPoint2(x, y)); props.add(new Prop(PropType.CRATE, x, y)); solid[x][y] = true; }
                    case 'L' -> { t = TileType.DECK; markers.put("headlamp", new GridPoint2(x, y)); props.add(new Prop(PropType.CRATE, x, y)); solid[x][y] = true; }
                    case 'X' -> { t = TileType.DARK_DECK; markers.put("dark_chest", new GridPoint2(x, y)); }
                    case 'Y' -> { t = TileType.DARK_DECK; markers.put("dark_locker", new GridPoint2(x, y)); }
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
