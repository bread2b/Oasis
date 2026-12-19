package com.WOA.Oasis.art;

import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.tools.ToolType;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * 批6 美术资源路径（相对 core/assets，单一数据源，GL 无关）。
 * 生成脚本在 tools/collectathon/（gen_all.py 一键复跑）；{@link #all()} 给资产存在性检查用。
 * 旧资产（trees_c / buildings_c / player_c / ui_c / oasis_terrain）是调色输入，原样保留。
 */
public final class ArtPaths {

    private ArtPaths() {}

    public static final String ROOT = "collectathon/";
    public static final String TERRAIN = ROOT + "terrain/terrain.png";

    public static final String PALM = ROOT + "trees/palm.png";
    public static final String MANGO = ROOT + "trees/mango.png";
    public static final String BANANA = ROOT + "trees/banana.png";

    public static final String HOUSE_DAY = ROOT + "buildings/house_day.png";
    public static final String HOUSE_NIGHT = ROOT + "buildings/house_night.png";
    public static final String SHED = ROOT + "buildings/shed.png";
    public static final String WATCHTOWER = ROOT + "buildings/watchtower.png";
    public static final String RADIO_MAST = ROOT + "buildings/radio_mast.png";
    public static final String SHIPWRECK = ROOT + "buildings/shipwreck.png";
    public static final String PLANE_WRECK = ROOT + "buildings/plane_wreck.png";
    public static final String CART = ROOT + "buildings/cart.png";
    public static final String CRATE = ROOT + "buildings/crate.png";
    public static final String BARREL = ROOT + "buildings/barrel.png";
    public static final String SACKS = ROOT + "buildings/sacks.png";
    public static final String BUCKET = ROOT + "buildings/bucket.png";
    public static final String WOODPILE = ROOT + "buildings/woodpile.png";

    public static final String TOOLBAR = ROOT + "ui/toolbar.png";
    public static final String SLOT_SELECT = ROOT + "ui/slot_select.png";

    public static final String[] PLAYER_DIRS = {"down", "up", "left", "right"};

    /** 玩家行走帧 dir ∈ {down, up, left, right}，i ∈ 0..3 */
    public static String player(String dir, int i) {
        return ROOT + "player/player" + dir + i + ".png";
    }

    /** 道具图标 24x24（道具栏 2 倍绘制） */
    public static String tool(ToolType t) {
        return ROOT + "tools/" + t.name().toLowerCase(Locale.ROOT) + ".png";
    }

    /** 收藏品图标 32x32 = {@link CollectibleDef#iconPath}（collectibles/&lt;id&gt;.png） */
    public static String collectibleIcon(CollectibleDef d) {
        return d.iconPath;
    }

    /** 世界里 / 展台上的 16x16 版本 */
    public static String collectibleWorld(String id) {
        return "collectibles/world/" + id + ".png";
    }

    /** 大件的世界精灵（地上与大件地台） */
    public static String collectibleLarge(String id) {
        return "collectibles/large/" + id + ".png";
    }

    /** 游戏会加载的全部路径（资产存在性检查用） */
    public static List<String> all() {
        List<String> l = new ArrayList<>(List.of(TERRAIN, PALM, MANGO, BANANA, HOUSE_DAY, HOUSE_NIGHT, SHED, WATCHTOWER,
                RADIO_MAST, SHIPWRECK, PLANE_WRECK, CART, CRATE, BARREL, SACKS, BUCKET, WOODPILE, TOOLBAR, SLOT_SELECT));
        for (String d : PLAYER_DIRS) for (int i = 0; i < 4; i++) l.add(player(d, i));
        for (ToolType t : ToolType.values()) l.add(tool(t));
        for (CollectibleDef d : CollectibleCatalog.all()) {
            l.add(collectibleIcon(d));
            l.add(collectibleWorld(d.id));
            if (d.large) l.add(collectibleLarge(d.id));
        }
        return l;
    }
}
