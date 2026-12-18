package com.WOA.Oasis.island;

/** 岛屿区域（每格一个）。区域与地形正交：区域描述“这是岛的哪一块”，用于布景、刷物、展示等查询。 */
public enum Region {
    OCEAN,
    LAGOON,
    BEACH,
    /** 房子周边草地 */
    MEADOW,
    JUNGLE,
    /** 崖顶高地（含崖壁环） */
    HIGHLAND,
    /** 废弃建筑区（电台站、车库遗迹） */
    RUINS,
    /** 洞穴所在岩丘 */
    CAVE
}
