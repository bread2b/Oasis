package com.WOA.Oasis.island;

/**
 * 可行走的场景。ISLAND 是主岛（120x80）；WRECK/CAVE 是经传送点进入的小型内景（{@link InteriorLayouts}）。
 * 存档里存 name()。
 */
public enum AreaId {
    ISLAND("Island", false, false),
    /** 沉船舱室：整体在水下（减速、氧气、蓝绿色调），东南角有暗舱 */
    WRECK("Shipwreck", true, true),
    /** 黑暗洞穴：全黑，靠头灯光圈 */
    CAVE("Dark cave", true, false);

    public final String label;
    public final boolean interior;
    public final boolean underwater;

    AreaId(String label, boolean interior, boolean underwater) {
        this.label = label;
        this.interior = interior;
        this.underwater = underwater;
    }

    public static AreaId byName(String name) {
        if (name == null) return null;
        for (AreaId a : values()) if (a.name().equals(name)) return a;
        return null;
    }
}
