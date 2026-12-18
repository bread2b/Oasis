package com.WOA.Oasis.island;

/** 岛上的命名地标。坐标由 {@link IslandMap#landmarkTile} 查询；后续批次（道具、埋藏点、展示）按它定位。 */
public enum Landmark {
    HOUSE_DOOR("House", 'H', true),
    TOOL_SHED("Tool shed", 'S', true),
    /** 悬崖攀爬锚点（锚点格本身；玩家站在它南侧） */
    CLIFF_ANCHOR("Cliff anchor", 'A', true),
    WATCHTOWER("Watchtower", 'T', true),
    SHIPWRECK("Shipwreck", 'W', true),
    CAVE_ENTRANCE("Cave", 'C', true),
    RADIO_STATION("Radio station", 'R', true),
    /** 海滩棕榈树（埋藏缓存位置，批4 挂内容）；不上小地图 */
    BEACH_CACHE("Beach palm", 'B', false);

    public final String label;
    public final char letter;
    public final boolean onMinimap;

    Landmark(String label, char letter, boolean onMinimap) {
        this.label = label;
        this.letter = letter;
        this.onMinimap = onMinimap;
    }
}
