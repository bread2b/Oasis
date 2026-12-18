package com.WOA.Oasis.collect;

/** 收藏品 8 大类（定版）。数量为第一版计划件数，合计 30。 */
public enum CollectibleCategory {
    ELECTRONICS("Electronics", 4),        // 电子设备
    VEHICLES("Vehicles", 3),              // 交通工具
    LUXURY("Luxury", 4),                  // 奢侈品
    ANTIQUES("Antiques", 4),              // 古董
    NATURE("Natural Finds", 4),           // 自然收藏
    PRO_GEAR("Pro Gear", 3),              // 专业装备
    ENTERTAINMENT("Entertainment", 4),    // 娱乐物品
    SPECIAL("Special", 4);                // 特殊收藏

    public final String displayName;
    /** 第一版计划件数 */
    public final int plannedCount;

    CollectibleCategory(String displayName, int plannedCount) {
        this.displayName = displayName;
        this.plannedCount = plannedCount;
    }

    public static int totalPlanned() {
        int n = 0;
        for (CollectibleCategory c : values()) n += c.plannedCount;
        return n;
    }
}
