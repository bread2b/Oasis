package com.WOA.Oasis.island;

/** 门控类型：某格 / 某传送点需要哪种探索能力才能进入。 */
public enum Gate {
    NONE,
    /** 潜水装备：深水 */
    DIVE,
    /** 攀爬绳：悬崖锚点与崖顶高地 */
    CLIMB,
    /** 头灯：洞穴入口、沉船暗舱 */
    LIGHT,
    /** 照相机线索（批4）：拍齐 3 张线索照片后电台站宝库门才能打开。只用于传送点，不对应地形。 */
    CLUES
}
