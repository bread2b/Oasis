package com.WOA.Oasis.art;

import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.Region;
import com.WOA.Oasis.island.TileType;

/**
 * 地形瓦片选择规则（批6，GL 无关）：每格一个基础图块 + 若干叠加件（草边、湿沙岸线、锚点、地面小装饰）。
 * 图集 = {@link ArtPaths#TERRAIN}（16 列 × {@link #ROWS} 行，16px），由 tools/collectathon/gen_terrain.py 生成；
 * 下面的格号与脚本里的 LAYOUT 一一对应（tools/collectathon/check_assets.py 会核对）。
 * 游戏渲染（IslandRenderer）与预览图工具（tools/collectathon/IslandPreview.java）共用这一份规则。
 */
public final class TileArt {

    private TileArt() {}

    public static final int COLUMNS = 16, ROWS = 9;

    // —— 格号 = 行*16 + 列（KEEP IN SYNC: tools/collectathon/gen_terrain.py LAYOUT）——
    public static final int SAND0 = 0, SAND_SHELL0 = 4, SAND_PEBBLE = 6, WET_SAND0 = 7;
    public static final int GRASS0 = 16, GRASS_FLOWER0 = 20, GRASS_CLOVER = 22, PLATEAU0 = 23, PATH0 = 27;
    public static final int JUNGLE0 = 32, JUNGLE_TOP0 = 36, JUNGLE_BOTTOM0 = 38, JUNGLE_TOPBOTTOM = 40;
    /** 浅水/深水：+ frame*2 + variant */
    public static final int SHALLOW0 = 48, DEEP0 = 52, REEF0 = 56;
    public static final int CLIFF_FACE0 = 64, CLIFF_TOP0 = 66, CLIFF_BASE0 = 68, CLIFF_TOPBASE = 70, ANCHOR_F0 = 71,
            ROCK0 = 73, ROCK_TOP = 75;
    public static final int FLOOR0 = 80, FLOOR_CRACK = 82, WALL_FACE0 = 83, WALL_TOP = 85, WOOD_FLOOR0 = 86,
            HOUSE_WALL_FACE = 88, HOUSE_WALL_TOP = 89, CAVE_ENTRANCE = 90, CAVE_FLOOR0 = 91, CAVE_GEM = 93, SCORCH0 = 94;
    public static final int DECK0 = 96, DECK_WEED = 98, DARK_DECK = 99, HULL0 = 100, HULL_TOP = 102, DOCK0 = 103, DOCK_POST = 105;
    /** 草边叠加件：邻格（北/东/南/西）是草时，从那一侧盖过来 */
    public static final int GRASS_EDGE_N = 112, GRASS_EDGE_E = 113, GRASS_EDGE_S = 114, GRASS_EDGE_W = 115;
    /** 湿沙岸线：沙格挨着水的一侧 */
    public static final int SHORE_N = 116, SHORE_E = 117, SHORE_S = 118, SHORE_W = 119;
    public static final int D_SHELL = 128, D_STARFISH = 129, D_ROCK0 = 130, D_PEBBLES = 132, D_FLOWER0 = 133,
            D_FERN0 = 137, D_SHRUB = 139, D_MUSHROOM = 140, D_CRYSTAL = 141, D_SEAWEED = 142, D_CORAL = 143;

    /** 与 IslandRenderer 原来的格哈希相同（0..1） */
    public static float hash(int x, int y, int salt) {
        int h = x * 374761393 + y * 668265263 + salt * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFF) / 65535f;
    }

    private static int pick(int tx, int ty, int salt, int n) {
        return Math.min(n - 1, (int) (hash(tx, ty, salt) * n));
    }

    private static boolean grassy(TileType t) {
        return t == TileType.GRASS || t == TileType.JUNGLE || t == TileType.PLATEAU;
    }

    private static boolean isHouse(IslandMap m, int tx, int ty) {
        return m.isInterior() && m.regionAt(tx, ty) == Region.MEADOW;
    }

    /** 基础图块；frame = 水面动画帧（0/1） */
    public static int base(IslandMap m, int tx, int ty, int frame) {
        TileType t = m.tileAt(tx, ty);
        switch (t) {
            case SAND: {
                float h = hash(tx, ty, 21);
                if (h < 0.035f) return SAND_SHELL0 + pick(tx, ty, 22, 2);
                if (h < 0.07f) return SAND_PEBBLE;
                return SAND0 + pick(tx, ty, 23, 4);
            }
            case GRASS: {
                float h = hash(tx, ty, 24);
                if (h < 0.07f) return GRASS_FLOWER0 + pick(tx, ty, 25, 2);
                if (h < 0.11f) return GRASS_CLOVER;
                return GRASS0 + pick(tx, ty, 26, 4);
            }
            case PLATEAU: return PLATEAU0 + pick(tx, ty, 27, 4);
            case PATH: return PATH0 + pick(tx, ty, 28, 4);
            case JUNGLE: {
                boolean north = m.tileAt(tx, ty + 1) != TileType.JUNGLE;
                boolean south = m.tileAt(tx, ty - 1) != TileType.JUNGLE;
                if (north && south) return JUNGLE_TOPBOTTOM;
                if (north) return JUNGLE_TOP0 + pick(tx, ty, 29, 2);
                if (south) return JUNGLE_BOTTOM0 + pick(tx, ty, 30, 2);
                return JUNGLE0 + pick(tx, ty, 31, 4);
            }
            case SHALLOW_WATER: {
                if (m.regionAt(tx, ty) == Region.LAGOON && hash(tx, ty, 32) < 0.05f) return REEF0 + pick(tx, ty, 33, 2);
                return SHALLOW0 + (frame & 1) * 2 + ((tx + ty) & 1);
            }
            case DEEP_WATER: return DEEP0 + (frame & 1) * 2 + (((tx >> 1) + ty) & 1);
            case CLIFF, CLIFF_ANCHOR: {
                boolean northOpen = !isCliff(m.tileAt(tx, ty + 1));
                boolean southOpen = !isCliff(m.tileAt(tx, ty - 1));
                int v = (tx + ty) & 1;
                if (northOpen && southOpen) return CLIFF_TOPBASE;
                if (northOpen) return CLIFF_TOP0 + v;
                if (southOpen) return CLIFF_BASE0 + v;
                return CLIFF_FACE0 + v;
            }
            case ROCK: return m.tileAt(tx, ty + 1) != TileType.ROCK && m.inBounds(tx, ty + 1) ? ROCK_TOP : ROCK0 + pick(tx, ty, 34, 2);
            case FLOOR: {
                if (isHouse(m, tx, ty)) return WOOD_FLOOR0 + (ty & 1);
                return hash(tx, ty, 35) < 0.1f ? FLOOR_CRACK : FLOOR0 + pick(tx, ty, 36, 2);
            }
            case WALL: {
                boolean face = m.inBounds(tx, ty - 1) && m.tileAt(tx, ty - 1) != TileType.WALL;
                if (isHouse(m, tx, ty)) return face ? HOUSE_WALL_FACE : HOUSE_WALL_TOP;
                return face ? WALL_FACE0 + pick(tx, ty, 37, 2) : WALL_TOP;
            }
            case CAVE_ENTRANCE: return CAVE_ENTRANCE;
            case CAVE_FLOOR: return hash(tx, ty, 38) < 0.05f ? CAVE_GEM : CAVE_FLOOR0 + pick(tx, ty, 39, 2);
            case DECK: return hash(tx, ty, 40) < 0.15f ? DECK_WEED : DECK0 + pick(tx, ty, 41, 2);
            case DARK_DECK: return DARK_DECK;
            case HULL: return m.inBounds(tx, ty + 1) && m.tileAt(tx, ty + 1) != TileType.HULL ? HULL_TOP : HULL0 + pick(tx, ty, 42, 2);
            case DOCK: return DOCK0 + (tx & 1);
            default: return SAND0;
        }
    }

    private static boolean isCliff(TileType t) {
        return t == TileType.CLIFF || t == TileType.CLIFF_ANCHOR;
    }

    /**
     * 叠加件（画在基础图块之上，按顺序）：岸线 / 草边 / 锚点警示 / 地面小装饰。
     * @param out 至少 8 个元素
     * @return 写入的个数
     */
    public static int overlays(IslandMap m, int tx, int ty, int frame, int[] out) {
        int n = 0;
        TileType t = m.tileAt(tx, ty);
        switch (t) {
            case SAND, PATH -> {
                if (t == TileType.SAND) {
                    if (water(m, tx, ty + 1)) out[n++] = SHORE_N;
                    if (water(m, tx + 1, ty)) out[n++] = SHORE_E;
                    if (water(m, tx, ty - 1)) out[n++] = SHORE_S;
                    if (water(m, tx - 1, ty)) out[n++] = SHORE_W;
                }
                if (grassNb(m, tx, ty + 1)) out[n++] = GRASS_EDGE_N;
                if (grassNb(m, tx + 1, ty)) out[n++] = GRASS_EDGE_E;
                if (grassNb(m, tx, ty - 1)) out[n++] = GRASS_EDGE_S;
                if (grassNb(m, tx - 1, ty)) out[n++] = GRASS_EDGE_W;
                if (t == TileType.SAND && !m.isSolid(tx, ty) && hash(tx, ty, 43) < 0.025f) out[n++] = D_STARFISH;
            }
            case GRASS -> {
                if (m.isSolid(tx, ty)) break;
                float h = hash(tx, ty, 44);
                Region r = m.regionAt(tx, ty);
                if (r == Region.JUNGLE && h < 0.10f) out[n++] = D_FERN0 + pick(tx, ty, 45, 2);
                else if (r == Region.JUNGLE && h < 0.13f) out[n++] = D_SHRUB;
                else if (h < 0.05f) out[n++] = D_FLOWER0 + pick(tx, ty, 46, 4);
                else if (h < 0.065f) out[n++] = D_ROCK0 + pick(tx, ty, 47, 2);
            }
            case PLATEAU -> {
                if (!m.isSolid(tx, ty) && hash(tx, ty, 48) < 0.05f) out[n++] = D_FLOWER0 + pick(tx, ty, 49, 4);
            }
            case CLIFF_ANCHOR -> out[n++] = ANCHOR_F0 + (frame & 1);
            case CAVE_FLOOR -> {
                if (!m.isSolid(tx, ty)) {
                    float h = hash(tx, ty, 50);
                    if (h < 0.04f) out[n++] = D_MUSHROOM;
                    else if (h < 0.07f) out[n++] = D_CRYSTAL;
                }
            }
            case DECK -> {
                if (!m.isSolid(tx, ty) && m.isUnderwater() && hash(tx, ty, 51) < 0.06f) out[n++] = hash(tx, ty, 52) < 0.5f ? D_SEAWEED : D_CORAL;
            }
            case DOCK -> {
                if (water(m, tx - 1, ty) && (ty & 1) == 0) out[n++] = DOCK_POST;
            }
            default -> { }
        }
        return n;
    }

    private static boolean water(IslandMap m, int x, int y) {
        return m.inBounds(x, y) && m.tileAt(x, y).isWater();
    }

    private static boolean grassNb(IslandMap m, int x, int y) {
        return m.inBounds(x, y) && grassy(m.tileAt(x, y));
    }
}
