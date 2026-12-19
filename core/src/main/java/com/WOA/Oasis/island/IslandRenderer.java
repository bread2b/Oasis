package com.WOA.Oasis.island;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.GridPoint2;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

import com.WOA.Oasis.art.PropArt;
import com.WOA.Oasis.art.TileArt;
import com.WOA.Oasis.gui.Art;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;

/**
 * 岛屿渲染（占位级美术，批6 换正式瓦片）：
 * 地形 = 色块 + 按格哈希的细微明暗/斑点；水面 = 随时间变化的颜色 + 波纹高光 + 与陆地交界处的泡沫边；
 * 实体（树、建筑、装饰、玩家）统一按 y 排序绘制，玩家能走到树后/房后被遮挡。
 * 树/房子/装饰复用 trees_c / buildings_c 贴图，塔、沉船、工具棚、电台天线是色块拼的占位。
 *
 * 批3：可切换当前场景（{@link #setMap}，主岛/沉船舱室/洞穴共用一个渲染器）；内景地形（洞穴地面、甲板、
 * 暗舱、船壳）；道具链的世界变化（{@link #setDecor}：挖开的坑、固定在锚点上的绳子、显形的宝库舱门、
 * 壁画/铭牌/暗舱宝箱）。暗舱地板在头灯没开时画成全黑（看不见里面）。
 * 批4：码头栈道瓦片、陨坑/坠机点地面、机身残骸、塔梯、宝库门（敞开状态）与宝库内的基座/货架。
 * 收藏品与手推车本身由 gui.WorldSprites 画，作为 extras 参与 y 排序。
 * 批6：热带复古正式美术——地形用图集（选块规则 {@link TileArt}），建筑/植被用 {@link PropArt} 指定的贴图
 * （tools/collectathon/ 生成）；水面在图集瓦片上再叠代码驱动的起伏、波光与泡沫。资源缺失时退回下面的色块占位。
 */
public class IslandRenderer {

    private static final int T = IslandMap.TILE;
    private static final Color TMP = new Color();

    private IslandMap map;
    private final Texture pixel;
    private final Array<Texture> textures = new Array<>();
    private final EnumMap<PropType, Texture> propTex = new EnumMap<>(PropType.class);
    private final Texture houseDay;
    private final Texture houseNight;
    private float time;

    // —— 道具链的世界状态（GameScreen 每帧设置）——
    private boolean lampOn;
    private boolean ropeFixed;
    private boolean vaultRevealed;
    private boolean vaultOpen;
    private final List<GridPoint2> holes = new ArrayList<>();
    private final Art art = Art.get();
    private final int[] overlayBuf = new int[12];

    public IslandRenderer(IslandMap map, Texture pixel) {
        this.map = map;
        this.pixel = pixel;
        propTex.put(PropType.PALM, load("trees_c/coconuttree.png"));
        propTex.put(PropType.MANGO, load("trees_c/mangotree.png"));
        propTex.put(PropType.CRATE, load("buildings_c/crate.png"));
        propTex.put(PropType.BARREL, load("buildings_c/barrel.png"));
        propTex.put(PropType.SACKS, load("buildings_c/sacks.png"));
        propTex.put(PropType.BUCKET, load("buildings_c/bucket.png"));
        propTex.put(PropType.WOODPILE, load("buildings_c/woodpile.png"));
        houseDay = load("buildings_c/house_day.png");     // 白天：窗户不亮
        houseNight = load("buildings_c/house.png");       // 夜里：窗户亮灯
    }

    private Texture load(String path) {
        Texture t = new Texture(Gdx.files.internal(path));
        t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        textures.add(t);
        return t;
    }

    public void update(float delta) {
        time += delta;
    }

    public float getTime() { return time; }

    /** 切换要画的场景（进出沉船/洞穴时） */
    public void setMap(IslandMap map) {
        this.map = map;
    }

    /**
     * 道具链相关的世界状态。
     * @param lampOn 头灯开着（暗舱可见）
     * @param ropeFixed 绳子已固定在悬崖锚点上（第一次攀爬后）
     * @param vaultRevealed 3 张线索照片拍齐，宝库门显形
     * @param vaultOpen 宝库门已打开（批4，画成敞开的坡道口）
     * @param dugTiles 当前场景里已挖开的埋藏点（格坐标）
     */
    public void setDecor(boolean lampOn, boolean ropeFixed, boolean vaultRevealed, boolean vaultOpen, Collection<GridPoint2> dugTiles) {
        this.lampOn = lampOn;
        this.ropeFixed = ropeFixed;
        this.vaultRevealed = vaultRevealed;
        this.vaultOpen = vaultOpen;
        holes.clear();
        holes.addAll(dugTiles);
    }

    // ===================== 地形 =====================
    public void renderTerrain(SpriteBatch batch, OrthographicCamera cam) {
        int x0 = Math.max(0, IslandMap.toTile(cam.position.x - cam.viewportWidth * cam.zoom / 2f));
        int y0 = Math.max(0, IslandMap.toTile(cam.position.y - cam.viewportHeight * cam.zoom / 2f));
        int x1 = Math.min(map.getWidthTiles() - 1, IslandMap.toTile(cam.position.x + cam.viewportWidth * cam.zoom / 2f));
        int y1 = Math.min(map.getHeightTiles() - 1, IslandMap.toTile(cam.position.y + cam.viewportHeight * cam.zoom / 2f));

        for (int ty = y0; ty <= y1; ty++) {
            for (int tx = x0; tx <= x1; tx++) {
                drawTile(batch, tx, ty, map.tileAt(tx, ty));
            }
        }
        // 泡沫边与水面高光画在所有地形之上（只在水格内部，不会盖住陆地）
        for (int ty = y0; ty <= y1; ty++) {
            for (int tx = x0; tx <= x1; tx++) {
                if (map.tileAt(tx, ty).isWater()) drawWaterDetail(batch, tx, ty);
            }
        }
        batch.setColor(Color.WHITE);
    }

    private static float hash(int x, int y, int salt) {
        int h = x * 374761393 + y * 668265263 + salt * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFF) / 65535f;
    }

    private void rect(SpriteBatch b, float x, float y, float w, float h) {
        b.draw(pixel, x, y, w, h);
    }

    private void rect(SpriteBatch b, int rgba, float x, float y, float w, float h) {
        b.setColor(TMP.set(rgba));
        b.draw(pixel, x, y, w, h);
    }

    /** 正式瓦片：基础块 + 叠加件；水面再叠一层随时间起伏的明暗 */
    private boolean drawTileArt(SpriteBatch b, int tx, int ty, TileType t) {
        if (!art.hasTerrain()) return false;
        float px = tx * T, py = ty * T;
        if (t == TileType.DARK_DECK && !lampOn) {
            rect(b, 0x020304FF, px, py, T, T);   // 没开头灯：漆黑一片，看不见里面
            return true;
        }
        int frame = ((int) (time / 0.45f)) & 1;
        b.setColor(Color.WHITE);
        b.draw(art.cell(TileArt.base(map, tx, ty, frame)), px, py);
        if (t.isWater()) {
            float wave = MathUtils.sin(time * 1.2f + tx * 0.45f + ty * 0.30f) * 0.5f
                       + MathUtils.sin(time * 0.7f - tx * 0.20f + ty * 0.55f) * 0.5f;
            if (wave > 0) b.setColor(1f, 1f, 1f, wave * 0.10f);
            else b.setColor(0.05f, 0.15f, 0.3f, -wave * 0.12f);
            rect(b, px, py, T, T);
            b.setColor(Color.WHITE);
        }
        int n = TileArt.overlays(map, tx, ty, frame, overlayBuf);
        for (int i = 0; i < n; i++) {
            TextureRegion r = art.cell(overlayBuf[i]);
            if (r != null) b.draw(r, px, py);
        }
        return true;
    }

    private void drawTile(SpriteBatch b, int tx, int ty, TileType t) {
        if (drawTileArt(b, tx, ty, t)) return;
        float px = tx * T, py = ty * T;
        float v = 1f + (hash(tx, ty, 1) - 0.5f) * 0.07f;   // 细微明暗，打破棋盘感
        switch (t) {
            case DEEP_WATER, SHALLOW_WATER -> {
                // 水面颜色：基础色随时间/位置缓慢起伏
                float wave = MathUtils.sin(time * 1.2f + tx * 0.45f + ty * 0.30f) * 0.04f
                           + MathUtils.sin(time * 0.7f - tx * 0.20f + ty * 0.55f) * 0.03f;
                TMP.set(t.rgba);
                b.setColor(MathUtils.clamp(TMP.r + wave, 0, 1), MathUtils.clamp(TMP.g + wave, 0, 1),
                        MathUtils.clamp(TMP.b + wave * 1.3f, 0, 1), 1f);
                rect(b, px, py, T, T);
                if (t == TileType.SHALLOW_WATER) {   // 浅水能看见沙底
                    b.setColor(0.94f, 0.84f, 0.56f, 0.16f + 0.05f * MathUtils.sin(time + tx));
                    rect(b, px, py, T, T);
                }
            }
            case SAND -> {
                shaded(b, t, v, px, py);
                if (hash(tx, ty, 2) < 0.18f) rect(b, 0xD9B96EFF, px + hash(tx, ty, 3) * 12, py + hash(tx, ty, 4) * 12, 2, 1);
            }
            case GRASS, PLATEAU -> {
                shaded(b, t, v, px, py);
                if (hash(tx, ty, 2) < 0.35f) {
                    int tuft = t == TileType.GRASS ? 0x4C9540FF : 0x73A84AFF;
                    float tx2 = px + 2 + hash(tx, ty, 3) * 10, ty2 = py + 2 + hash(tx, ty, 4) * 9;
                    rect(b, tuft, tx2, ty2, 1, 3);
                    rect(b, tuft, tx2 + 2, ty2, 1, 2);
                }
            }
            case JUNGLE -> {
                shaded(b, t, v, px, py);
                rect(b, 0x1F5A2DFF, px, py, T, 4);                         // 根部阴影
                rect(b, 0x3F8E43FF, px + 1 + hash(tx, ty, 3) * 3, py + 7, 6, 5);   // 树冠亮斑
                rect(b, 0x3F8E43FF, px + 8 + hash(tx, ty, 4) * 3, py + 3, 5, 5);
                rect(b, 0x58AA4FFF, px + 3 + hash(tx, ty, 3) * 3, py + 10, 3, 2);
            }
            case CLIFF, CLIFF_ANCHOR -> {
                shaded(b, t, v, px, py);
                boolean southOpen = map.tileAt(tx, ty - 1) != TileType.CLIFF && map.tileAt(tx, ty - 1) != TileType.CLIFF_ANCHOR;
                boolean northOpen = map.tileAt(tx, ty + 1) != TileType.CLIFF && map.tileAt(tx, ty + 1) != TileType.CLIFF_ANCHOR;
                rect(b, 0x6A5A4CFF, px, py + 6, T, 1);                       // 岩层纹
                rect(b, 0x6A5A4CFF, px + 5, py + 11, T - 5, 1);
                if (northOpen) rect(b, 0xA8977FFF, px, py + T - 3, T, 3);   // 崖顶高光
                if (southOpen) rect(b, 0x4E4137FF, px, py, T, 5);           // 崖脚阴影
                if (t == TileType.CLIFF_ANCHOR) {                           // 橙色警示条 + 铁环
                    int stripe = ((int) (time * 2f) & 1) == 0 ? 0xF0A030FF : 0xFFE08AFF;
                    rect(b, stripe, px + 2, py + 4, T - 4, 2);
                    rect(b, 0x30302CFF, px + 6, py + 8, 4, 4);
                    rect(b, 0x8A8A84FF, px + 7, py + 9, 2, 2);
                }
            }
            case ROCK -> {
                shaded(b, t, v, px, py);
                rect(b, 0x9A9DA6FF, px + 2, py + 8, 7, 5);
                rect(b, 0x5E616AFF, px, py, T, 3);
            }
            case PATH -> {
                shaded(b, t, v, px, py);
                if (hash(tx, ty, 2) < 0.25f) rect(b, 0xB89158FF, px + hash(tx, ty, 3) * 12, py + hash(tx, ty, 4) * 12, 2, 2);
            }
            case FLOOR -> {
                shaded(b, t, v, px, py);
                if (((tx + ty) & 1) == 0) rect(b, 0x9C9B92FF, px, py, T, T);
                rect(b, 0x8C8B84FF, px, py, T, 1);
            }
            case WALL -> {
                shaded(b, t, v, px, py);
                rect(b, 0x7A7075FF, px, py + T - 4, T, 4);                  // 墙顶
                rect(b, 0x433D41FF, px, py, T, 3);
                if (hash(tx, ty, 2) < 0.3f) rect(b, 0x6D6F63FF, px + 3, py + 5, 5, 4);   // 青苔
            }
            case CAVE_ENTRANCE -> {
                rect(b, t.rgba, px, py, T, T);
                rect(b, 0x1C1A24FF, px, py + T - 3, T, 3);
            }
            case CAVE_FLOOR -> {
                shaded(b, t, v, px, py);
                if (hash(tx, ty, 2) < 0.30f) rect(b, 0x3A3340FF, px + hash(tx, ty, 3) * 11, py + hash(tx, ty, 4) * 11, 3, 2);
                if (hash(tx, ty, 5) < 0.06f) rect(b, 0x7FD6C8FF, px + 6, py + 7, 2, 2);   // 发光矿点
                if (map.tileAt(tx, ty + 1) == TileType.ROCK) rect(b, 0x2A2530FF, px, py + T - 4, T, 4);   // 岩壁投影
            }
            case DECK -> {
                shaded(b, t, v, px, py);
                rect(b, 0x5A432EFF, px, py + 5, T, 1);   // 木板缝
                rect(b, 0x5A432EFF, px, py + 11, T, 1);
                if (hash(tx, ty, 2) < 0.2f) rect(b, 0x4F7A62FF, px + hash(tx, ty, 3) * 10, py + 1, 4, 3);   // 海藻
            }
            case DARK_DECK -> {
                if (!lampOn) {
                    rect(b, 0x020304FF, px, py, T, T);   // 没开头灯：漆黑一片，看不见里面
                } else {
                    shaded(b, t, v, px, py);
                    rect(b, 0x2C2118FF, px, py + 5, T, 1);
                    rect(b, 0x2C2118FF, px, py + 11, T, 1);
                }
            }
            case HULL -> {
                shaded(b, t, v, px, py);
                rect(b, 0x2E2015FF, px, py, T, 2);
                for (int i = 0; i < 2; i++) rect(b, 0x5A4129FF, px + 3 + i * 8, py + 6, 2, 2);   // 铆钉
                if (map.tileAt(tx, ty - 1) != TileType.HULL) rect(b, 0x22170EFF, px, py, T, 4);
            }
            case DOCK -> {
                // 木栈道：竖向木板 + 板缝 + 系缆桩；下方露出一点水
                shaded(b, t, v, px, py);
                for (int i = 0; i < 4; i++) rect(b, 0x7A5634FF, px + i * 4, py, 1, T);
                if (hash(tx, ty, 2) < 0.3f) rect(b, 0x6A4A2CFF, px + 5, py + 6, 3, 2);   // 木节
                if (map.tileAt(tx, ty - 1).isWater()) rect(b, 0x4A341EFF, px, py, T, 3);
                if (map.tileAt(tx - 1, ty).isWater() && ((ty & 1) == 0)) {
                    rect(b, 0x3A2A1AFF, px + 1, py + 4, 4, 8);                      // 系缆桩
                    rect(b, 0xD8C8A0FF, px + 1, py + 10, 4, 2);
                }
            }
        }
    }

    // ===================== 道具链的世界变化 =====================
    /** 在地形之后、实体之前调用：挖开的坑、锚点上的绳子、宝库舱门、壁画/铭牌/暗舱宝箱、水下气泡。 */
    public void renderDecor(SpriteBatch b) {
        for (GridPoint2 h : holes) {
            float x = h.x * T, y = h.y * T;
            rect(b, 0xB89A5EFF, x + 1, y + 2, 14, 10);   // 翻出的土
            rect(b, 0x5A4528FF, x + 3, y + 4, 10, 6);    // 坑
            rect(b, 0x3B2C18FF, x + 4, y + 5, 8, 3);
        }
        GridPoint2 top = map.marker("climb_top"), base = map.marker("climb_base");
        if (ropeFixed && top != null && base != null) {
            float rx = top.x * T + 7;
            float y0 = base.y * T + 10, y1 = top.y * T + 6;
            rect(b, 0x30302CFF, rx - 3, y1, 8, 3);            // 顶部铁环
            for (float y = y0; y < y1; y += 4) {              // 绳子：两色交替的麻绳
                rect(b, ((int) (y / 4) & 1) == 0 ? 0xD8B878FF : 0xB8955AFF, rx + (((int) (y / 8) & 1) == 0 ? 0 : 1), y, 2, 4);
            }
            rect(b, 0xC9A76AFF, rx - 4, y0 - 4, 10, 4);      // 底部绳圈
        }
        GridPoint2 vault = map.marker("vault");
        if (vaultRevealed && vault != null && vaultOpen) {
            float x = vault.x * T, y = vault.y * T;
            rect(b, 0x4A4C52FF, x, y, T, T);                 // 敞开的门框
            rect(b, 0x0E0E12FF, x + 2, y + 1, 12, 13);       // 黑洞洞的坡道口
            for (int i = 0; i < 3; i++) rect(b, 0x2A2A30FF, x + 3, y + 3 + i * 4, 10, 1);   // 坡道防滑条
            rect(b, 0xF2B233FF, x, y + T - 2, T, 2);
        } else if (vaultRevealed && vault != null) {
            float x = vault.x * T, y = vault.y * T;
            float pulse = 0.5f + 0.5f * MathUtils.sin(time * 4f);
            rect(b, 0x4A4C52FF, x, y, T, T);
            rect(b, 0x6E7078FF, x + 2, y + 2, 12, 12);
            for (int i = 0; i < 3; i++) rect(b, 0xF2B233FF, x + 2 + i * 5, y + 2, 2, 12);   // 警示条
            b.setColor(1f, 0.85f, 0.3f, 0.25f + 0.35f * pulse);
            rect(b, x - 2, y - 2, T + 4, 2);
            rect(b, x - 2, y + T, T + 4, 2);
            rect(b, x - 2, y, 2, T);
            rect(b, x + T, y, 2, T);
        }
        GridPoint2 mural = map.marker("mural");
        if (mural != null) {
            float x = mural.x * T - T, y = mural.y * T;   // 壁画横跨 3 格
            rect(b, 0x6A5C52FF, x + 2, y + 2, 3 * T - 4, T - 3);
            rect(b, 0xC0643AFF, x + 6, y + 4, 3, 8);       // 塔
            rect(b, 0xC0643AFF, x + 4, y + 11, 7, 2);
            rect(b, 0xD9A04AFF, x + 18, y + 5, 10, 3);     // 船
            rect(b, 0xD9A04AFF, x + 22, y + 8, 2, 5);
            rect(b, 0xE8D8B0FF, x + 36, y + 5, 6, 6);      // 螺旋/太阳
            rect(b, 0x6A5C52FF, x + 38, y + 7, 2, 2);
        }
        GridPoint2 plate = map.marker("nameplate");
        if (plate != null) {
            float x = plate.x * T, y = plate.y * T;
            rect(b, 0x7A5A2AFF, x + 1, y + 3, 14, 9);
            rect(b, 0xC9A24AFF, x + 2, y + 4, 12, 7);
            rect(b, 0x7A5A2AFF, x + 4, y + 7, 8, 1);       // 刻字
            rect(b, 0x7A5A2AFF, x + 4, y + 5, 6, 1);
        }
        GridPoint2 chest = map.marker("dark_chest");
        if (chest != null && lampOn) {
            float x = chest.x * T, y = chest.y * T;
            rect(b, 0x4A3018FF, x + 1, y + 1, 14, 11);
            rect(b, 0x6B4A2EFF, x + 2, y + 2, 12, 6);
            rect(b, 0xC9A24AFF, x + 7, y + 6, 2, 3);       // 锁扣
        }
        GridPoint2 locker = map.marker("dark_locker");
        if (locker != null && lampOn) {                    // 暗舱装备柜（潜水头盔）
            float x = locker.x * T, y = locker.y * T;
            rect(b, 0x3E4A4AFF, x + 2, y + 1, 12, 14);
            rect(b, 0x2A3232FF, x + 7, y + 2, 1, 12);
            rect(b, 0x8A9A9AFF, x + 5, y + 8, 1, 2);
            rect(b, 0x8A9A9AFF, x + 9, y + 8, 1, 2);
        }
        // —— 批4：收藏地点的地面布景 ——
        GridPoint2 crater = map.marker("crater");
        if (crater != null) {                              // 陨坑：焦土圆坑 + 外圈翻起的土
            float cx = (crater.x + 0.5f) * T, cy = (crater.y + 0.5f) * T;
            for (int dy = -3; dy <= 3; dy++) {
                for (int dx = -3; dx <= 3; dx++) {
                    float d = (float) Math.sqrt(dx * dx + dy * dy);
                    if (d > 3.3f) continue;
                    int c = d > 2.6f ? 0x8A6E48FF : d > 1.6f ? 0x5A4A3AFF : 0x3A3028FF;
                    rect(b, c, cx - T / 2f + dx * T, cy - T / 2f + dy * T, T, T);
                }
            }
            float glow = 0.35f + 0.2f * MathUtils.sin(time * 2.2f);
            b.setColor(1f, 0.45f, 0.15f, glow);            // 坑底余温
            rect(b, cx - 6, cy - 5, 12, 9);
        }
        GridPoint2 crash = map.marker("crash_item");
        if (crash != null) {                               // 坠机点：烧焦的地面 + 散落的碎片
            for (int i = 0; i < 9; i++) {
                float sx = (crash.x - 4 + hash(i, 1, 40) * 6) * T, sy = (crash.y - 1 + hash(i, 2, 41) * 3) * T;
                rect(b, 0x3C3A30FF, sx, sy, 10 + hash(i, 3, 42) * 10, 4 + hash(i, 4, 43) * 5);
            }
            for (int i = 0; i < 6; i++) {
                rect(b, 0x9AA0A6FF, (crash.x - 3 + hash(i, 5, 44) * 5) * T, (crash.y + hash(i, 6, 45) * 2) * T, 3, 2);
            }
        }
        GridPoint2 plinth = map.marker("statue");
        if (plinth != null) {                              // 宝库：雕像基座 + 两侧货架
            float x = plinth.x * T, y = plinth.y * T;
            rect(b, 0x5A5A60FF, x - 4, y - 2, T + 8, 8);
            rect(b, 0x7A7A80FF, x - 3, y + 4, T + 6, 2);
        }
        for (String shelf : new String[]{"camcorder", "sonar"}) {
            GridPoint2 p = map.marker(shelf);
            if (p == null) continue;
            float x = p.x * T, y = p.y * T;
            rect(b, 0x6A5A44FF, x - 2, y + 2, T + 4, 3);
            rect(b, 0x4A3E30FF, x - 1, y - 2, 2, 4);
            rect(b, 0x4A3E30FF, x + T - 1, y - 2, 2, 4);
        }
        GridPoint2 guitar = map.marker("hall_guitar");
        if (guitar != null) {                              // 电台站大厅的小舞台
            float x = (guitar.x - 2) * T, y = guitar.y * T;
            rect(b, 0x5A4636FF, x, y - 2, 4 * T, T);
            rect(b, 0x7A5E46FF, x, y + T - 4, 4 * T, 2);
        }
        if (map.isUnderwater()) {   // 水下：缓缓上升的气泡
            for (int i = 0; i < 18; i++) {
                float bx = hash(i, 3, 11) * map.getWidthPx();
                float speed = 12f + hash(i, 4, 12) * 18f;
                float by = (hash(i, 5, 13) * map.getHeightPx() + time * speed) % map.getHeightPx();
                b.setColor(0.8f, 0.95f, 1f, 0.35f);
                rect(b, bx + MathUtils.sin(time * 2f + i) * 2f, by, 2, 2);
            }
        }
        b.setColor(Color.WHITE);
    }

    private void shaded(SpriteBatch b, TileType t, float v, float px, float py) {
        TMP.set(t.rgba);
        b.setColor(MathUtils.clamp(TMP.r * v, 0, 1), MathUtils.clamp(TMP.g * v, 0, 1), MathUtils.clamp(TMP.b * v, 0, 1), 1f);
        rect(b, px, py, T, T);
    }

    /** 波纹高光 + 与陆地相邻侧的泡沫边（来回涌动）。 */
    private void drawWaterDetail(SpriteBatch b, int tx, int ty) {
        float px = tx * T, py = ty * T;
        // 波纹：每格按哈希错开相位，周期性出现一小段亮线
        float phase = time * 0.9f + hash(tx, ty, 6) * 6.283f;
        float s = MathUtils.sin(phase);
        if (s > 0.82f && hash(tx, ty, 7) < 0.5f) {
            b.setColor(1f, 1f, 1f, (s - 0.82f) * 3f);
            rect(b, px + 3 + hash(tx, ty, 8) * 5, py + 4 + hash(tx, ty, 9) * 8, 6, 1);
        }
        // 泡沫：水格某一边是陆地就沿这条边画一条涌动的白边
        float surge = 1.5f + 1.5f * MathUtils.sin(time * 2.0f + tx * 0.3f + ty * 0.3f);
        float a = 0.55f + 0.25f * MathUtils.sin(time * 2.0f + tx * 0.3f + ty * 0.3f);
        b.setColor(1f, 1f, 1f, a);
        if (isLand(tx, ty + 1)) rect(b, px, py + T - 2 - surge, T, 2 + surge * 0.5f);
        if (isLand(tx, ty - 1)) rect(b, px, py + 0, T, 2 + surge * 0.5f);
        if (isLand(tx - 1, ty)) rect(b, px, py, 2 + surge * 0.5f, T);
        if (isLand(tx + 1, ty)) rect(b, px + T - 2 - surge, py, 2 + surge * 0.5f, T);
    }

    private boolean isLand(int tx, int ty) {
        return map.inBounds(tx, ty) && !map.tileAt(tx, ty).isWater();
    }

    // ===================== 实体（y 排序）=====================
    /**
     * 画所有实体并与 extras（玩家等）按 y 排序合并：sortY 大的（更靠北）先画。
     * @param darkness 当前暗度，夜里房子换成亮灯贴图
     */
    public void renderEntities(SpriteBatch batch, OrthographicCamera cam, List<? extends YSorted> extras, float darkness) {
        float left = cam.position.x - cam.viewportWidth * cam.zoom / 2f - 96f;
        float right = cam.position.x + cam.viewportWidth * cam.zoom / 2f + 96f;
        float bottom = cam.position.y - cam.viewportHeight * cam.zoom / 2f - 160f;   // 高物体（塔）底边可在屏幕外
        float top = cam.position.y + cam.viewportHeight * cam.zoom / 2f + 96f;

        List<Prop> props = map.getProps();   // 已按 ty 降序
        int ei = 0;
        // extras 需要按 sortY 降序；调用方通常只有 1~2 个，这里用简单选择
        Array<YSorted> pending = new Array<>(extras.size());
        for (YSorted e : extras) pending.add(e);
        pending.sort((a, c) -> Float.compare(c.sortY(), a.sortY()));

        for (Prop p : props) {
            while (ei < pending.size && pending.get(ei).sortY() >= p.sortY()) {
                pending.get(ei++).draw(batch);
            }
            float px = p.tx * T, py = p.ty * T;
            if (px < left || px > right || py < bottom || py > top) continue;
            drawProp(batch, p, darkness);
        }
        while (ei < pending.size) pending.get(ei++).draw(batch);
        batch.setColor(Color.WHITE);
    }

    private void drawProp(SpriteBatch b, Prop p, float darkness) {
        float px = p.tx * T, py = p.ty * T;
        b.setColor(Color.WHITE);
        PropArt.Placement pl = PropArt.of(p, darkness > 0.15f);
        Texture tex = art.tex(pl.path);
        if (tex != null) {
            float x = pl.centerX ? px + T / 2f - tex.getWidth() / 2f : px + pl.dx;
            float y = py + pl.dy;
            if (p.type == PropType.SHIPWRECK) {             // 半沉的船身随浪起伏 + 水线
                y += Math.round(MathUtils.sin(time * 1.1f) * 0.8f);
                b.draw(tex, x, y);
                b.setColor(1f, 1f, 1f, 0.45f);
                rect(b, px, py + 2, 96, 2);
            } else {
                b.draw(tex, x, y);
            }
            if (p.type == PropType.RADIO_MAST && ((int) (time * 1.5f) & 1) == 0) {   // 航空障碍灯闪烁
                b.setColor(1f, 0.35f, 0.25f, 0.85f);
                rect(b, x + 10, y + 69, 4, 3);
            }
            b.setColor(Color.WHITE);
            return;
        }
        switch (p.type) {
            case PALM, MANGO -> {
                Texture t = propTex.get(p.type);
                b.draw(t, px + T / 2f - t.getWidth() / 2f, py);   // 树干居中在占位格，底边与格底对齐
            }
            case HOUSE -> b.draw(darkness > 0.15f ? houseNight : houseDay, px, py);
            case CRATE, BARREL, SACKS, BUCKET, WOODPILE -> b.draw(propTex.get(p.type), px, py);
            case SHED -> drawShed(b, px, py);
            case WATCHTOWER -> drawTower(b, px, py);
            case SHIPWRECK -> drawWreck(b, px, py);
            case RADIO_MAST -> drawMast(b, px, py);
            case PLANE_WRECK -> drawPlaneWreck(b, px, py);
        }
        b.setColor(Color.WHITE);
    }

    /** 工具棚占位：48x32 木棚 + 斜顶 + 门 + 橙黄警示牌（1990s 工业风）。 */
    private void drawShed(SpriteBatch b, float x, float y) {
        rect(b, 0x7A5736FF, x, y, 48, 28);                 // 墙
        rect(b, 0x5E4129FF, x, y, 48, 3);
        for (int i = 1; i < 6; i++) rect(b, 0x6A4A30FF, x + i * 8, y + 3, 1, 25);   // 木板缝
        rect(b, 0x3A2A1CFF, x + 18, y, 12, 18);            // 门
        rect(b, 0xB8B2A2FF, x + 20, y + 2, 8, 1);
        rect(b, 0x8C4A2EFF, x - 3, y + 26, 54, 8);         // 屋顶
        rect(b, 0xA85C38FF, x - 3, y + 31, 54, 3);
        rect(b, 0xF2B233FF, x + 36, y + 10, 8, 8);         // 警示牌
        rect(b, 0x2B2B2BFF, x + 36, y + 13, 8, 2);
    }

    /** 瞭望塔占位：石基 + 四根木柱 + 平台 + 尖顶，约 3x7 格高。 */
    private void drawTower(SpriteBatch b, float x, float y) {
        rect(b, 0x7D7A74FF, x, y, 48, 14);                 // 石基
        rect(b, 0x5C5A55FF, x, y, 48, 3);
        rect(b, 0x6B4D32FF, x + 6, y + 14, 4, 46);         // 柱
        rect(b, 0x6B4D32FF, x + 38, y + 14, 4, 46);
        rect(b, 0x55391FFF, x + 10, y + 20, 28, 3);        // 横梁
        rect(b, 0x55391FFF, x + 10, y + 38, 28, 3);
        rect(b, 0x8A6540FF, x - 4, y + 58, 56, 6);         // 平台
        rect(b, 0x6B4D32FF, x - 4, y + 64, 56, 2);
        rect(b, 0x9A3F2AFF, x + 2, y + 78, 44, 6);         // 屋顶
        rect(b, 0x7C2F20FF, x + 10, y + 84, 28, 6);
        rect(b, 0x6B4D32FF, x + 4, y + 66, 3, 12);
        rect(b, 0x6B4D32FF, x + 41, y + 66, 3, 12);
        rect(b, 0xF2B233FF, x + 20, y + 14, 8, 6);         // 塔下木箱（潜水装备 + 3 件收藏品）
        rect(b, 0x8A6540FF, x + 19, y + 13, 10, 2);
        // 西侧的梯子（批4，塔顶要用绳子补上断掉的横档）
        rect(b, 0x5A3E24FF, x - 13, y, 2, 60);
        rect(b, 0x5A3E24FF, x - 5, y, 2, 60);
        for (int i = 0; i < 9; i++) {
            if (i >= 6) continue;                         // 上面三根横档断了（要用攀爬绳补）
            rect(b, 0x7A5634FF, x - 12, y + 4 + i * 6, 8, 2);
        }
    }

    /** 坠机点机身占位：断成两截的银灰机身 + 一侧机翼 + 红色机号条，64x16。 */
    private void drawPlaneWreck(SpriteBatch b, float x, float y) {
        rect(b, 0x2A2A28FF, x - 2, y - 2, 70, 4);            // 阴影
        rect(b, 0x9AA0A6FF, x, y, 40, 12);                  // 前段机身
        rect(b, 0x7E848AFF, x, y, 40, 3);
        rect(b, 0x4C6A80FF, x + 4, y + 7, 6, 3);            // 舷窗
        rect(b, 0x4C6A80FF, x + 14, y + 7, 6, 3);
        rect(b, 0xB83A2AFF, x + 24, y + 5, 14, 2);          // 机号条
        rect(b, 0x8A9096FF, x + 44, y + 2, 20, 9);          // 断开的尾段
        rect(b, 0x9AA0A6FF, x + 58, y + 9, 6, 10);          // 垂尾
        rect(b, 0xA8AEB4FF, x + 10, y + 12, 22, 5);         // 机翼（翘起）
        rect(b, 0x2B2B2BFF, x + 40, y + 3, 4, 6);           // 断口
    }

    /** 沉船占位：倾斜的船体 + 折断桅杆，96x48，半没在水里。 */
    private void drawWreck(SpriteBatch b, float x, float y) {
        float bob = MathUtils.sin(time * 1.1f) * 0.8f;
        rect(b, 0x4A3322FF, x + 2, y + 4 + bob, 92, 14);
        rect(b, 0x6B4A2EFF, x + 6, y + 14 + bob, 84, 14);
        rect(b, 0x8A6240FF, x + 10, y + 26 + bob, 70, 4);
        for (int i = 0; i < 8; i++) rect(b, 0x4A3322FF, x + 12 + i * 10, y + 15 + bob, 1, 12);   // 肋板
        rect(b, 0x3A2818FF, x + 60, y + 28 + bob, 30, 6);  // 翘起的船尾残骸
        rect(b, 0x5A4028FF, x + 40, y + 28 + bob, 4, 22);  // 折断桅杆
        rect(b, 0xC9C2AEFF, x + 44, y + 40 + bob, 10, 6);  // 破帆
        b.setColor(1f, 1f, 1f, 0.5f);
        rect(b, x, y + 2, 96, 2);                          // 船身周围的水线
    }

    /** 电台天线占位：橙白相间的格构桅杆（警示色），约 1x4 格高。 */
    private void drawMast(SpriteBatch b, float x, float y) {
        rect(b, 0x6F6D66FF, x + 2, y, 12, 4);
        for (int i = 0; i < 6; i++) {
            rect(b, (i & 1) == 0 ? 0xF07A2AFF : 0xF2F0E6FF, x + 6, y + 4 + i * 8, 4, 8);
        }
        rect(b, 0xD9D6CAFF, x + 1, y + 40, 14, 2);
        rect(b, 0xD9D6CAFF, x + 3, y + 48, 10, 2);
        rect(b, 0xE04030FF, x + 6, y + 52, 4, 4);
    }

    public void dispose() {
        for (Texture t : textures) t.dispose();
        textures.clear();
    }
}
