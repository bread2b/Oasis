package com.WOA.Oasis.island;

import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 岛屿地图：120x80 格 x 16px = 1920x1280 px，程序化生成（固定种子，每次完全一致），纯数据、不依赖 GL，
 * 可在 headless 下测试。渲染见 {@link IslandRenderer}，交互点见 interact 包。
 *
 * 坐标：格坐标 (tx,ty) 原点在西南角，y 向上（与 libGDX 世界一致）；像素 = 格 * {@link #TILE}。
 * 查询 API：tileAt / regionAt / gateAt / isSolid / isWalkable / isBlocked / speedFactorAt /
 * landmarkTile / approachTile / marker / tilesIn / reachableFrom。
 *
 * 批3：同一个类也用来表示小型内景（沉船舱室、洞穴，{@link InteriorLayouts}），尺寸按实例；
 * 内景没有 Landmark，用命名标记点 {@link #marker}（入口、道具位置等）。WIDTH/HEIGHT 常量只表示主岛尺寸。
 */
public final class IslandMap {

    public static final int TILE = 16;
    public static final int WIDTH = 120;
    public static final int HEIGHT = 80;
    /** 默认种子。改它会得到另一座岛（所有布局常量不变，只是噪声不同），发布后不要改。 */
    public static final long DEFAULT_SEED = 20261218L;

    /** 浅水减速系数 */
    public static final float SHALLOW_SPEED = 0.6f;
    /** 深水游泳（潜水装备）减速系数 */
    public static final float SWIM_SPEED = 0.5f;
    /** 沿悬崖锚点攀爬的速度系数 */
    public static final float CLIMB_SPEED = 0.45f;
    /** 水下内景（沉船舱室）里的速度系数 */
    public static final float UNDERWATER_SPEED = 0.7f;

    private final int width, height;
    /** 整个场景在水下（沉船舱室）：统一减速 */
    private final boolean underwater;
    /** 内景（越界视为墙而不是海） */
    private final boolean interior;
    private final Map<String, GridPoint2> markers;

    private final TileType[][] tiles;
    private final Region[][] regions;
    private final boolean[][] solid;
    private final List<Prop> props;
    private final EnumMap<Landmark, GridPoint2> landmarks;
    private final EnumMap<Landmark, GridPoint2> approaches;
    private final GridPoint2 spawnTile;

    IslandMap(IslandGenerator g) {
        this.width = WIDTH;
        this.height = HEIGHT;
        this.underwater = false;
        this.interior = false;
        this.markers = new HashMap<>(g.markers);
        this.tiles = g.tile;
        this.regions = g.region;
        this.solid = g.solid;
        this.props = Collections.unmodifiableList(g.props);
        this.landmarks = g.mark;
        this.approaches = g.approach;
        this.spawnTile = g.approach.get(Landmark.HOUSE_DOOR);
    }

    /** 内景用：任意尺寸，无地标；spawn = 入口标记（"entry"）。 */
    IslandMap(TileType[][] tiles, Region[][] regions, boolean[][] solid, List<Prop> props,
              Map<String, GridPoint2> markers, boolean underwater) {
        this.width = tiles.length;
        this.height = tiles[0].length;
        this.underwater = underwater;
        this.interior = true;
        this.tiles = tiles;
        this.regions = regions;
        this.solid = solid;
        this.props = Collections.unmodifiableList(props);
        this.landmarks = new EnumMap<>(Landmark.class);
        this.approaches = new EnumMap<>(Landmark.class);
        this.markers = markers;
        this.spawnTile = markers.getOrDefault("entry", new GridPoint2(1, 1));
    }

    public static IslandMap generate() {
        return generate(DEFAULT_SEED);
    }

    public static IslandMap generate(long seed) {
        IslandGenerator g = new IslandGenerator(seed);
        g.run();
        return new IslandMap(g);
    }

    // ===== 尺寸 =====
    public int getWidthTiles() { return width; }
    public int getHeightTiles() { return height; }
    public int getWidthPx() { return width * TILE; }
    public int getHeightPx() { return height * TILE; }
    public boolean isUnderwater() { return underwater; }
    public boolean isInterior() { return interior; }

    public boolean inBounds(int tx, int ty) {
        return tx >= 0 && ty >= 0 && tx < width && ty < height;
    }

    /** 像素 → 格（向下取整，负数也正确） */
    public static int toTile(float px) {
        return (int) Math.floor(px / TILE);
    }

    // ===== 地形 / 区域查询 =====
    /** 越界：主岛视为深水（地图外是海），内景视为墙。 */
    public TileType tileAt(int tx, int ty) {
        if (inBounds(tx, ty)) return tiles[tx][ty];
        return interior ? TileType.ROCK : TileType.DEEP_WATER;
    }

    public Region regionAt(int tx, int ty) {
        return inBounds(tx, ty) ? regions[tx][ty] : Region.OCEAN;
    }

    /** 物体占地（树干、房子、沉船、塔等）是否占据此格。 */
    public boolean isSolid(int tx, int ty) {
        return inBounds(tx, ty) && solid[tx][ty];
    }

    /** 此格需要哪种探索能力才能进入（仅描述地形门控，不看物体占地）。 */
    public Gate gateAt(int tx, int ty) {
        return switch (tileAt(tx, ty)) {
            case DEEP_WATER -> Gate.DIVE;
            case CLIFF_ANCHOR, PLATEAU -> Gate.CLIMB;
            case CAVE_ENTRANCE, DARK_DECK -> Gate.LIGHT;
            default -> Gate.NONE;
        };
    }

    public boolean isWalkable(int tx, int ty) {
        return isWalkable(tx, ty, MoveAbilities.NONE);
    }

    /**
     * 门控接口：深水需要 canDive，悬崖锚点需要 canClimb，暗舱需要 canSeeDark；物体占地始终阻挡。
     * 拖着手推车（hauling，批4）时：浅水/深水/锚点都不能走（推车轮子会陷进水里、拖不上悬崖）。
     */
    public boolean isWalkable(int tx, int ty, MoveAbilities abilities) {
        if (!inBounds(tx, ty) || solid[tx][ty]) return false;
        return switch (tiles[tx][ty]) {
            case SHALLOW_WATER -> !abilities.hauling;
            case DEEP_WATER -> abilities.canDive && !abilities.hauling;
            case CLIFF_ANCHOR -> abilities.canClimb && !abilities.hauling;
            case DARK_DECK -> abilities.canSeeDark;
            default -> tiles[tx][ty].walkable;
        };
    }

    /** 世界像素矩形是否被阻挡（默认能力）。 */
    public boolean isBlocked(Rectangle box) {
        return isBlocked(box, MoveAbilities.NONE);
    }

    public boolean isBlocked(Rectangle box, MoveAbilities abilities) {
        if (box.x < 0 || box.y < 0 || box.x + box.width > getWidthPx() || box.y + box.height > getHeightPx()) {
            return true;
        }
        int x0 = toTile(box.x), x1 = toTile(box.x + box.width - 0.001f);
        int y0 = toTile(box.y), y1 = toTile(box.y + box.height - 0.001f);
        for (int ty = y0; ty <= y1; ty++) {
            for (int tx = x0; tx <= x1; tx++) {
                if (!isWalkable(tx, ty, abilities)) return true;
            }
        }
        return false;
    }

    /** 站在此处的移动速度系数：浅水 0.6，深水游泳 0.5，锚点攀爬 0.45，水下内景 0.7，其余 1。 */
    public float speedFactorAt(float px, float py) {
        float base = underwater ? UNDERWATER_SPEED : 1f;
        return switch (tileAt(toTile(px), toTile(py))) {
            case SHALLOW_WATER -> base * SHALLOW_SPEED;
            case DEEP_WATER -> base * SWIM_SPEED;
            case CLIFF_ANCHOR -> base * CLIMB_SPEED;
            default -> base;
        };
    }

    // ===== 地标 / 出生点 =====
    /** 地标所在格（建筑门格、锚点格等，具体含义见 docs 地图定稿）。 */
    public GridPoint2 landmarkTile(Landmark l) {
        return landmarks.get(l);
    }

    public float landmarkCenterX(Landmark l) { return (landmarks.get(l).x + 0.5f) * TILE; }
    public float landmarkCenterY(Landmark l) { return (landmarks.get(l).y + 0.5f) * TILE; }

    /** 玩家站在哪格能操作此地标（门控地标是“门外”的位置；塔在崖顶，需要攀爬能力才可达）。 */
    public GridPoint2 approachTile(Landmark l) {
        return approaches.get(l);
    }

    /** 新开局出生点（像素，玩家贴图左下角；脚底碰撞盒正好落在房门口下方一格）。内景 = 入口格。 */
    public int getSpawnX() { return spawnTile.x * TILE - 8; }
    public int getSpawnY() { return spawnTile.y * TILE; }

    /** 让玩家脚底碰撞盒正好落在 (tx,ty) 格时的贴图左下角 x（与 getSpawnX 同一换算）。 */
    public static int playerXForTile(int tx) { return tx * TILE - 8; }
    public static int playerYForTile(int ty) { return ty * TILE; }

    /** 命名标记点（内景：entry / headlamp / camera / mural ...；主岛：批3 的道具与拍照点）；没有返回 null。 */
    public GridPoint2 marker(String name) {
        return markers.get(name);
    }

    /** 包内：主岛生成后补登记标记点 */
    void putMarker(String name, GridPoint2 p) {
        markers.put(name, p);
    }

    // ===== 区域查询 =====
    public List<Prop> getProps() { return props; }

    public int countTiles(TileType t) {
        int n = 0;
        for (int x = 0; x < width; x++) for (int y = 0; y < height; y++) if (tiles[x][y] == t) n++;
        return n;
    }

    public int countTiles(Region r) {
        int n = 0;
        for (int x = 0; x < width; x++) for (int y = 0; y < height; y++) if (regions[x][y] == r) n++;
        return n;
    }

    /** 某区域的全部格（后续刷物/埋藏点选址用）。 */
    public List<GridPoint2> tilesIn(Region r) {
        List<GridPoint2> out = new ArrayList<>();
        for (int x = 0; x < width; x++) for (int y = 0; y < height; y++) if (regions[x][y] == r) out.add(new GridPoint2(x, y));
        return out;
    }

    /** 从 (sx,sy) 出发，按给定能力 4 邻域可达的格（格级别，不考虑 16px 盒的对齐）。 */
    public boolean[][] reachableFrom(int sx, int sy, MoveAbilities abilities) {
        boolean[][] seen = new boolean[width][height];
        if (!isWalkable(sx, sy, abilities)) return seen;
        int[] queue = new int[width * height];
        int head = 0, tail = 0;
        queue[tail++] = sx * height + sy;
        seen[sx][sy] = true;
        int[] dx = {1, -1, 0, 0}, dy = {0, 0, 1, -1};
        while (head < tail) {
            int cur = queue[head++];
            int cx = cur / height, cy = cur % height;
            for (int i = 0; i < 4; i++) {
                int nx = cx + dx[i], ny = cy + dy[i];
                if (inBounds(nx, ny) && !seen[nx][ny] && isWalkable(nx, ny, abilities)) {
                    seen[nx][ny] = true;
                    queue[tail++] = nx * height + ny;
                }
            }
        }
        return seen;
    }
}
