package com.WOA.Oasis.island;

import com.badlogic.gdx.math.GridPoint2;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 岛屿程序化生成（纯算术哈希噪声，固定种子 → 每次完全一致，与 JVM/平台无关）。
 * 先用噪声扰动的椭圆得到海岸线，再按固定布局常量划分区域、放置地标与建筑，最后铺小径、刷树与装饰。
 * 布局常量即 docs/COLLECTATHON_DESIGN.md 第 5 节的定稿坐标，改动请同步文档。
 */
final class IslandGenerator {

    private static final int W = IslandMap.WIDTH, H = IslandMap.HEIGHT;

    // —— 布局常量（格坐标）——
    // 岛主体椭圆
    private static final double ISLAND_CX = 60, ISLAND_CY = 40, ISLAND_RX = 48, ISLAND_RY = 29;
    // 礁湖（西侧海湾）：整体椭圆 + 深水核心
    private static final double LAGOON_CX = 20, LAGOON_CY = 38, LAGOON_RX = 12.5, LAGOON_RY = 12;
    private static final double CORE_CX = 13.5, CORE_CY = 38, CORE_RX = 7.5, CORE_RY = 6.5;
    // 崖顶高地（东侧）：椭圆；外环 d>0.70 为崖壁
    private static final double PLATEAU_CX = 90, PLATEAU_CY = 46, PLATEAU_RX = 15, PLATEAU_RY = 19;
    private static final double CLIFF_RING = 0.70;
    // 矩形区域 {x0,y0,x1,y1}（含）
    private static final int[] CAVE_AREA = {34, 55, 49, 66};
    private static final int[] CAVE_ROCK = {36, 58, 47, 63};
    private static final int[] RUINS_AREA = {52, 47, 74, 63};
    // 房子草地椭圆
    private static final double MEADOW_CX = 61, MEADOW_CY = 22, MEADOW_RX = 15, MEADOW_RY = 9;
    // 建筑位置（占地左下角）
    private static final int HOUSE_X = 57, HOUSE_Y = 18;
    private static final int SHED_X = 64, SHED_Y = 18;
    private static final int TOWER_X = 89, TOWER_Y = 38;
    private static final int WRECK_X = 20, WRECK_Y = 37;
    private static final int STATION_X0 = 55, STATION_Y0 = 53, STATION_X1 = 66, STATION_Y1 = 59;
    private static final int GARAGE_X0 = 69, GARAGE_Y0 = 49, GARAGE_X1 = 74, GARAGE_Y1 = 52;
    // 批4：坠机点（丛林里砸出的空地，紧挨西侧小径北边）、陨坑（主干小径西侧的焦土圆坑）、礁湖码头、手推车停放点
    private static final int[] CRASH_CLEARING = {41, 29, 48, 33};
    private static final int FUSELAGE_X = 42, FUSELAGE_Y = 32;
    private static final GridPoint2 CRASH_ITEM = new GridPoint2(46, 30);
    private static final GridPoint2 CRATER = new GridPoint2(60, 39);
    private static final double CRATER_R = 3.3;
    private static final int[] CRATER_LINK = {61, 38, 64, 40};   // 陨坑东缘接到主干小径
    private static final int[] DOCK = {27, 42, 31, 43};         // 栈道（架在礁湖东岸浅水上）
    private static final GridPoint2 BOAT = new GridPoint2(25, 42);
    private static final GridPoint2 CART_HOME = new GridPoint2(55, 18);

    private final long seed;
    final TileType[][] tile = new TileType[W][H];
    final Region[][] region = new Region[W][H];
    final boolean[][] solid = new boolean[W][H];
    final List<Prop> props = new ArrayList<>();
    final EnumMap<Landmark, GridPoint2> mark = new EnumMap<>(Landmark.class);
    final EnumMap<Landmark, GridPoint2> approach = new EnumMap<>(Landmark.class);
    /** 生成时登记的命名标记点（批4：坠机点、陨坑、码头、摩托艇、推车停放点） */
    final Map<String, GridPoint2> markers = new HashMap<>();
    /** 不刷树/石头的矩形（批4 的空地、停放点） */
    private final List<int[]> noScatter = new ArrayList<>();

    private final boolean[][] land = new boolean[W][H];
    private final int[][] distToWater = new int[W][H];   // 陆地：到最近水格的切比雪夫距离（上限 9）
    private final int[][] distToLand = new int[W][H];    // 水面：到最近陆地的距离（上限 9）

    IslandGenerator(long seed) {
        this.seed = seed;
    }

    void run() {
        buildLand();
        computeDistances();
        assignTerrain();
        buildCave();
        buildAnchor();
        buildRuins();
        locateLandmarks();
        carvePaths();
        carveFeatures();
        placeStructures();
        scatterBoulders();
        scatterTrees();
        props.sort(Comparator.comparingInt((Prop p) -> -p.ty).thenComparingInt(p -> p.tx));
    }

    // ===================== 噪声 =====================
    private double hash01(int x, int y, int salt) {
        long h = seed * 0x9E3779B97F4A7C15L + x * 0xBF58476D1CE4E5B9L + y * 0x94D049BB133111EBL
                + salt * 0x2545F4914F6CDD1DL;
        h ^= h >>> 30;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 27;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * (1.0 / (1L << 53));
    }

    private double vnoise(double x, double y, int salt) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
        double fx = x - x0, fy = y - y0;
        fx = fx * fx * (3 - 2 * fx);
        fy = fy * fy * (3 - 2 * fy);
        double a = hash01(x0, y0, salt), b = hash01(x0 + 1, y0, salt);
        double c = hash01(x0, y0 + 1, salt), d = hash01(x0 + 1, y0 + 1, salt);
        return (a + (b - a) * fx) + ((c + (d - c) * fx) - (a + (b - a) * fx)) * fy;
    }

    /** [0,1) 两层噪声 */
    private double fbm(double x, double y, int salt) {
        return vnoise(x, y, salt) * 0.65 + vnoise(x * 2, y * 2, salt + 1) * 0.35;
    }

    // ===================== 陆地与水 =====================
    private static double ell(double x, double y, double cx, double cy, double rx, double ry) {
        double nx = (x - cx) / rx, ny = (y - cy) / ry;
        return nx * nx + ny * ny;
    }

    private static boolean inRect(int x, int y, int[] r) {
        return x >= r[0] && x <= r[2] && y >= r[1] && y <= r[3];
    }

    private double plateauD(int x, int y) {
        return ell(x + 0.5, y + 0.5, PLATEAU_CX, PLATEAU_CY, PLATEAU_RX, PLATEAU_RY);
    }

    private boolean inLagoon(int x, int y) {
        return ell(x + 0.5, y + 0.5, LAGOON_CX, LAGOON_CY, LAGOON_RX, LAGOON_RY) <= 1.0;
    }

    private void buildLand() {
        for (int x = 0; x < W; x++) {
            for (int y = 0; y < H; y++) {
                double cx = x + 0.5, cy = y + 0.5;
                double wob = 1 + 0.22 * (fbm(cx * 0.09, cy * 0.09, 1) - 0.5);
                boolean l = ell(cx, cy, ISLAND_CX, ISLAND_CY, ISLAND_RX, ISLAND_RY) <= wob * wob;
                if (plateauD(x, y) <= 1.0 || inRect(x, y, CAVE_AREA) || inRect(x, y, RUINS_AREA)) l = true;
                if (inLagoon(x, y) && plateauD(x, y) > 1.0) l = false;
                land[x][y] = l;
            }
        }
    }

    private void computeDistances() {
        for (int x = 0; x < W; x++) {
            for (int y = 0; y < H; y++) {
                int best = 9;
                for (int dx = -9; dx <= 9; dx++) {
                    for (int dy = -9; dy <= 9; dy++) {
                        int nx = x + dx, ny = y + dy;
                        boolean nbLand = inBounds(nx, ny) && land[nx][ny];   // 地图外是海
                        if (nbLand != land[x][y]) best = Math.min(best, Math.max(Math.abs(dx), Math.abs(dy)));
                    }
                }
                if (land[x][y]) distToWater[x][y] = best; else distToLand[x][y] = best;
            }
        }
    }

    // ===================== 地形与区域 =====================
    private void assignTerrain() {
        for (int x = 0; x < W; x++) {
            for (int y = 0; y < H; y++) {
                if (!land[x][y]) {
                    boolean lagoon = inLagoon(x, y);
                    boolean core = ell(x + 0.5, y + 0.5, CORE_CX, CORE_CY, CORE_RX, CORE_RY) <= 1.0;
                    region[x][y] = lagoon ? Region.LAGOON : Region.OCEAN;
                    if (lagoon) tile[x][y] = core ? TileType.DEEP_WATER : TileType.SHALLOW_WATER;
                    else tile[x][y] = distToLand[x][y] <= 2 ? TileType.SHALLOW_WATER : TileType.DEEP_WATER;
                    continue;
                }
                double pd = plateauD(x, y);
                double n = fbm(x * 0.13, y * 0.13, 5);
                if (pd <= 1.0) {
                    region[x][y] = Region.HIGHLAND;
                    tile[x][y] = pd > CLIFF_RING ? TileType.CLIFF : TileType.PLATEAU;
                } else if (inRect(x, y, CAVE_AREA)) {
                    region[x][y] = Region.CAVE;
                    tile[x][y] = TileType.GRASS;
                } else if (inRect(x, y, RUINS_AREA)) {
                    region[x][y] = Region.RUINS;
                    tile[x][y] = TileType.GRASS;
                } else if (distToWater[x][y] <= 3) {
                    region[x][y] = Region.BEACH;
                    tile[x][y] = TileType.SAND;
                } else if (ell(x + 0.5, y + 0.5, MEADOW_CX, MEADOW_CY, MEADOW_RX, MEADOW_RY) <= 1.0) {
                    region[x][y] = Region.MEADOW;
                    tile[x][y] = TileType.GRASS;
                } else {
                    region[x][y] = Region.JUNGLE;
                    tile[x][y] = n > 0.50 ? TileType.JUNGLE : TileType.GRASS;
                }
            }
        }
    }

    private void set(int x, int y, TileType t) {
        if (x >= 0 && y >= 0 && x < W && y < H) tile[x][y] = t;
    }

    private void fill(int[] r, TileType t) {
        for (int x = r[0]; x <= r[2]; x++) for (int y = r[1]; y <= r[3]; y++) set(x, y, t);
    }

    private void buildCave() {
        fill(CAVE_ROCK, TileType.ROCK);
        // 切掉上方两角，让岩丘轮廓不那么方
        set(CAVE_ROCK[0], CAVE_ROCK[3], TileType.GRASS);
        set(CAVE_ROCK[2], CAVE_ROCK[3], TileType.GRASS);
        set(CAVE_ROCK[0] + 1, CAVE_ROCK[3], TileType.GRASS);
        set(CAVE_ROCK[2] - 1, CAVE_ROCK[3], TileType.GRASS);
        set(41, 58, TileType.CAVE_ENTRANCE);
        set(42, 58, TileType.CAVE_ENTRANCE);
        set(41, 59, TileType.CAVE_ENTRANCE);
        set(42, 59, TileType.CAVE_ENTRANCE);
    }

    private void buildAnchor() {
        // 崖壁南侧中段 3 格宽的锚点（x 89..91），贯穿崖壁环到崖顶
        for (int x = 89; x <= 91; x++) {
            for (int y = 20; y <= 40; y++) {
                if (inBounds(x, y) && tile[x][y] == TileType.CLIFF && y < PLATEAU_CY) set(x, y, TileType.CLIFF_ANCHOR);
            }
        }
    }

    private static boolean inBounds(int x, int y) {
        return x >= 0 && y >= 0 && x < W && y < H;
    }

    private void buildRuins() {
        // 电台站：外墙一圈，内部水泥地，南墙开门，几处塌口
        for (int x = STATION_X0; x <= STATION_X1; x++) {
            for (int y = STATION_Y0; y <= STATION_Y1; y++) {
                boolean edge = x == STATION_X0 || x == STATION_X1 || y == STATION_Y0 || y == STATION_Y1;
                set(x, y, edge ? TileType.WALL : TileType.FLOOR);
            }
        }
        set(60, 53, TileType.FLOOR);   // 门
        set(61, 53, TileType.FLOOR);
        set(55, 56, TileType.FLOOR);   // 西墙塌口
        set(55, 57, TileType.FLOOR);
        set(61, 59, TileType.FLOOR);   // 北墙塌口
        set(62, 59, TileType.FLOOR);
        set(66, 58, TileType.FLOOR);   // 东墙塌口
        // 门前水泥地
        fill(new int[]{58, 50, 65, 52}, TileType.FLOOR);
        // 车库遗迹：南墙与西墙各有缺口
        for (int x = GARAGE_X0; x <= GARAGE_X1; x++) {
            for (int y = GARAGE_Y0; y <= GARAGE_Y1; y++) {
                boolean edge = x == GARAGE_X0 || x == GARAGE_X1 || y == GARAGE_Y0 || y == GARAGE_Y1;
                set(x, y, edge ? TileType.WALL : TileType.FLOOR);
            }
        }
        set(71, 49, TileType.FLOOR);
        set(72, 49, TileType.FLOOR);
        set(GARAGE_X0, 50, TileType.FLOOR);
        set(GARAGE_X0, 51, TileType.FLOOR);
        set(72, 52, TileType.FLOOR);
    }

    // ===================== 地标 =====================
    private void locateLandmarks() {
        mark.put(Landmark.HOUSE_DOOR, new GridPoint2(59, 17));
        approach.put(Landmark.HOUSE_DOOR, new GridPoint2(59, 16));
        mark.put(Landmark.TOOL_SHED, new GridPoint2(65, 17));
        approach.put(Landmark.TOOL_SHED, new GridPoint2(65, 16));
        mark.put(Landmark.CLIFF_ANCHOR, new GridPoint2(90, 28));
        approach.put(Landmark.CLIFF_ANCHOR, new GridPoint2(90, 26));
        mark.put(Landmark.WATCHTOWER, new GridPoint2(TOWER_X + 1, TOWER_Y));
        approach.put(Landmark.WATCHTOWER, new GridPoint2(TOWER_X + 1, TOWER_Y - 1));
        mark.put(Landmark.SHIPWRECK, new GridPoint2(WRECK_X + 3, WRECK_Y + 1));
        approach.put(Landmark.SHIPWRECK, new GridPoint2(WRECK_X + 7, WRECK_Y + 1));
        mark.put(Landmark.CAVE_ENTRANCE, new GridPoint2(41, 58));
        approach.put(Landmark.CAVE_ENTRANCE, new GridPoint2(41, 57));
        mark.put(Landmark.RADIO_STATION, new GridPoint2(60, 55));
        approach.put(Landmark.RADIO_STATION, new GridPoint2(60, 55));
        // 海滩缓存：x=46 这一列上，海岸线（第一格陆地）往内一格的棕榈树
        int y0 = 0;
        while (y0 < H && !land[46][y0]) y0++;
        mark.put(Landmark.BEACH_CACHE, new GridPoint2(46, y0 + 1));
        approach.put(Landmark.BEACH_CACHE, new GridPoint2(46, y0));
    }

    // ===================== 小径 =====================
    private void carvePaths() {
        // 门前小路（沙→门），无视原地形
        for (int x = 58; x <= 60; x++) for (int y = 13; y <= 17; y++) set(x, y, TileType.PATH);

        int[][] mainTrunk = {{59, 16}, {68, 16}, {68, 30}, {64, 44}, {60, 52}};
        int[][] toAnchor = {{68, 24}, {80, 24}, {90, 25}};
        int[][] toCave = {{64, 44}, {52, 48}, {41, 57}};
        int[][] toLagoon = {{64, 44}, {45, 40}, {34, 38}};
        int[][] toWestBeach = {{59, 16}, {50, 16}, {50, 26}, {36, 28}};
        GridPoint2 cache = approach.get(Landmark.BEACH_CACHE);
        int[][] toCache = {{50, 16}, {cache.x, cache.y + 2}};
        for (int[][] p : new int[][][]{mainTrunk, toAnchor, toCave, toLagoon, toWestBeach, toCache}) {
            for (int i = 0; i + 1 < p.length; i++) carveLine(p[i][0], p[i][1], p[i + 1][0], p[i + 1][1]);
        }
    }

    /**
     * 批4 的收藏地点地形：坠机点空地（密林砸开）、陨坑（圆形空地 + 接到主干小径的缺口）、礁湖码头栈道。
     * 都是无道具可达的自由地点（headless 测试校验），推车也能到（码头是木栈道不是水）。
     */
    private void carveFeatures() {
        clear(CRASH_CLEARING);
        noScatter.add(new int[]{CRASH_CLEARING[0] - 1, CRASH_CLEARING[1], CRASH_CLEARING[2] + 1, CRASH_CLEARING[3] + 1});
        markers.put("crash_item", new GridPoint2(CRASH_ITEM));

        int r = (int) Math.ceil(CRATER_R);
        for (int x = CRATER.x - r; x <= CRATER.x + r; x++) {
            for (int y = CRATER.y - r; y <= CRATER.y + r; y++) {
                double dx = x - CRATER.x, dy = y - CRATER.y;
                if (dx * dx + dy * dy <= CRATER_R * CRATER_R && tileOrNull(x, y) == TileType.JUNGLE) set(x, y, TileType.GRASS);
            }
        }
        clear(CRATER_LINK);
        noScatter.add(new int[]{CRATER.x - r - 1, CRATER.y - r - 1, CRATER.x + r + 1, CRATER.y + r + 1});
        markers.put("crater", new GridPoint2(CRATER));

        fill(DOCK, TileType.DOCK);
        markers.put("dock_end", new GridPoint2(DOCK[0], DOCK[1]));
        markers.put("boat", new GridPoint2(BOAT));

        noScatter.add(new int[]{CART_HOME.x - 2, CART_HOME.y - 2, CART_HOME.x + 1, CART_HOME.y + 2});
        markers.put("cart_home", new GridPoint2(CART_HOME));

        // 无门控收藏品在主岛上的摆放格（CollectibleSpots 按名字取）；周围不刷树石，保证站得上去
        spot("yard_crate", 63, 21);        // 房子旁的木箱（木箱本身在 placeStructures）
        spot("beach_watch", 25, 24);       // 西海滩漂流木堆
        spot("beach_conch", 68, 12);       // 南岸沙滩
        spot("jungle_butterfly", 40, 45);  // 礁湖小径北侧的丛林空地（夜里才出现）
        spot("garage_scooter", 71, 51);    // 车库遗迹里
        spot("garage_arcade", 73, 50);
        spot("hall_tv", 65, 57);           // 电台站大厅东侧
        spot("hall_guitar", 61, 58);       // 电台站大厅北侧的小舞台
    }

    private void spot(String name, int x, int y) {
        markers.put(name, new GridPoint2(x, y));
        noScatter.add(new int[]{x - 1, y - 1, x + 1, y + 1});
    }

    /** 矩形内的密林 → 草地（不动别的地形） */
    private void clear(int[] r) {
        for (int x = r[0]; x <= r[2]; x++) {
            for (int y = r[1]; y <= r[3]; y++) if (tileOrNull(x, y) == TileType.JUNGLE) set(x, y, TileType.GRASS);
        }
    }

    private boolean inNoScatter(int x, int y) {
        for (int[] r : noScatter) if (inRect(x, y, r)) return true;
        return false;
    }

    private void carveLine(int x0, int y0, int x1, int y1) {
        int n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0));
        for (int i = 0; i <= n; i++) {
            int x = n == 0 ? x0 : Math.round(x0 + (x1 - x0) * (float) i / n);
            int y = n == 0 ? y0 : Math.round(y0 + (y1 - y0) * (float) i / n);
            for (int dx = 0; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    int px = x + dx, py = y + dy;
                    if (!inBounds(px, py) || region[px][py] == Region.HIGHLAND) continue;
                    if (tile[px][py] == TileType.GRASS || tile[px][py] == TileType.JUNGLE) tile[px][py] = TileType.PATH;
                }
            }
        }
    }

    // ===================== 建筑与装饰 =====================
    private void addProp(PropType type, int tx, int ty) {
        props.add(new Prop(type, tx, ty));
        for (int x = tx; x < tx + type.footW; x++) {
            for (int y = ty; y < ty + type.footH; y++) {
                if (inBounds(x, y)) solid[x][y] = true;
            }
        }
    }

    private void placeStructures() {
        addProp(PropType.HOUSE, HOUSE_X, HOUSE_Y);
        addProp(PropType.SHED, SHED_X, SHED_Y);
        addProp(PropType.BARREL, 62, 17);
        addProp(PropType.BUCKET, 62, 19);
        addProp(PropType.CRATE, 63, 21);
        addProp(PropType.SACKS, 67, 19);
        addProp(PropType.WOODPILE, 70, 19);

        addProp(PropType.WATCHTOWER, TOWER_X, TOWER_Y);
        addProp(PropType.SHIPWRECK, WRECK_X, WRECK_Y);

        addProp(PropType.RADIO_MAST, 63, 57);
        addProp(PropType.CRATE, 58, 55);
        addProp(PropType.BARREL, 64, 55);
        addProp(PropType.BARREL, 70, 50);
        addProp(PropType.SACKS, 73, 51);
        addProp(PropType.CRATE, 62, 51);

        GridPoint2 cache = mark.get(Landmark.BEACH_CACHE);
        addProp(PropType.PALM, cache.x, cache.y);

        addProp(PropType.PLANE_WRECK, FUSELAGE_X, FUSELAGE_Y);   // 批4：坠机点机身
    }

    private boolean nearTile(int x, int y, TileType t, int r) {
        for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) if (tileOrNull(x + dx, y + dy) == t) return true;
        return false;
    }

    private TileType tileOrNull(int x, int y) {
        return inBounds(x, y) ? tile[x][y] : null;
    }

    private boolean nearSolid(int x, int y, int r) {
        for (int dx = -r; dx <= r; dx++) for (int dy = -r; dy <= r; dy++) if (inBounds(x + dx, y + dy) && solid[x + dx][y + dy]) return true;
        return false;
    }

    private boolean nearKeyPoint(int x, int y, int r) {
        for (GridPoint2 p : approach.values()) if (Math.abs(p.x - x) <= r && Math.abs(p.y - y) <= r) return true;
        for (GridPoint2 p : mark.values()) if (Math.abs(p.x - x) <= r && Math.abs(p.y - y) <= r) return true;
        return false;
    }

    private void scatterBoulders() {
        for (int x = 2; x < W - 2; x++) {
            for (int y = 2; y < H - 2; y++) {
                if (tile[x][y] != TileType.GRASS) continue;
                Region r = region[x][y];
                if (r != Region.JUNGLE && r != Region.MEADOW && r != Region.BEACH) continue;
                if (hash01(x, y, 31) >= 0.010) continue;
                if (inNoScatter(x, y)) continue;
                if (nearTile(x, y, TileType.PATH, 2) || nearSolid(x, y, 2) || nearKeyPoint(x, y, 4)) continue;
                tile[x][y] = TileType.ROCK;
            }
        }
    }

    private void scatterTrees() {
        for (int y = 2; y < H - 2; y++) {
            for (int x = 2; x < W - 2; x++) {
                if (solid[x][y]) continue;
                Region r = region[x][y];
                TileType t = tile[x][y];
                double roll = hash01(x, y, 77);
                boolean wantPalm = t == TileType.SAND && r == Region.BEACH && distToWater[x][y] >= 2 && roll < 0.08;
                boolean wantTree = t == TileType.GRASS && ((r == Region.JUNGLE && roll < 0.14) || (r == Region.MEADOW && roll < 0.03));
                if (!wantPalm && !wantTree) continue;
                if (inNoScatter(x, y)) continue;
                if (nearTile(x, y, TileType.PATH, 1) || nearSolid(x, y, 2) || nearKeyPoint(x, y, 3)) continue;
                PropType type = wantPalm || hash01(x, y, 78) < 0.5 ? PropType.PALM : PropType.MANGO;
                addProp(type, x, y);
            }
        }
    }
}
