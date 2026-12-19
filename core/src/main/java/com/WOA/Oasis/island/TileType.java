package com.WOA.Oasis.island;

/**
 * 地形类型（岛屿地图每格一个）。{@link #rgba} 是占位美术的基础色（渲染与小地图共用），批6 换正式瓦片。
 * {@link #walkable} 是“默认能力”下的可走性；门控（深水=潜水、悬崖锚点=攀爬）见 {@link IslandMap#isWalkable}。
 * 树干、房子、沉船等物体的碰撞不在这里，见 {@link IslandMap#isSolid}。
 */
public enum TileType {
    DEEP_WATER(0x1F6F9AFF, false),
    SHALLOW_WATER(0x58C4C6FF, true),
    SAND(0xF0D590FF, true),
    GRASS(0x62B04EFF, true),
    /** 密林：阻挡（茂密灌木/树冠）。小径 PATH 穿过它。 */
    JUNGLE(0x2C7339FF, false),
    CLIFF(0x7C6B5BFF, false),
    /** 悬崖壁上的攀爬锚点：默认阻挡，有攀爬绳时可通行（批3）。 */
    CLIFF_ANCHOR(0x7C6B5BFF, false),
    /** 崖顶高地：本身可走，但只能经锚点到达。 */
    PLATEAU(0x8FC25CFF, true),
    ROCK(0x80838CFF, false),
    PATH(0xCFA96EFF, true),
    /** 混凝土地面（废弃建筑区、电台站内） */
    FLOOR(0xAAA9A0FF, true),
    WALL(0x5B5458FF, false),
    /** 洞穴入口（岛上的黑洞口；本身不可走，站在门前按 E 经传送点进入洞穴内景，头灯门控）。 */
    CAVE_ENTRANCE(0x0B0A10FF, false),
    // —— 内景（批3）——
    /** 洞穴内景地面 */
    CAVE_FLOOR(0x4A4250FF, true),
    /** 沉船甲板/舱室地板（水下） */
    DECK(0x6B5238FF, true),
    /** 沉船暗舱地板：漆黑，需要头灯才能进入（门控 LIGHT，见 IslandMap#isWalkable） */
    DARK_DECK(0x3A2C20FF, false),
    /** 沉船船壳/舱壁 */
    HULL(0x3B2A1CFF, false),
    // —— 批4 ——
    /** 礁湖码头木栈道（架在浅水上；推车可以走，摩托艇靠在它的西端） */
    DOCK(0x9C7448FF, true);

    public final int rgba;
    public final boolean walkable;

    TileType(int rgba, boolean walkable) {
        this.rgba = rgba;
        this.walkable = walkable;
    }

    public boolean isWater() {
        return this == DEEP_WATER || this == SHALLOW_WATER;
    }
}
