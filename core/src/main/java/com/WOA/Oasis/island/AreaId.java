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
    CAVE("Dark cave", true, false),
    /** 电台站宝库（批4）：拍齐 3 张线索照片后从电台站西北角的门进入；手推车可以推进来 */
    VAULT("Radio vault", true, false),
    /** 自己的房子内景（批5）：收藏室，展位见 collect.DisplaySlots */
    HOUSE("Your house", true, false);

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
