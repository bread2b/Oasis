package com.WOA.Oasis.island;

/** 门控类型：某格需要哪种探索能力才能进入。 */
public enum Gate {
    NONE,
    /** 潜水装备：深水 */
    DIVE,
    /** 攀爬绳：悬崖锚点与崖顶高地 */
    CLIMB,
    /** 头灯：洞穴入口 */
    LIGHT
}
