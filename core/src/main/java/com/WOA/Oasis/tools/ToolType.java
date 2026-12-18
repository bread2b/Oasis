package com.WOA.Oasis.tools;

/**
 * 5 种功能性道具（定版，顺序 = 门控链顺序 = 热键 1–5）。
 * 门控链：金属探测器 → 埋藏保险箱(攀爬绳) → 瞭望塔木箱(潜水装备) → 沉船(头灯) → 黑暗洞穴(照相机) → 照片线索揭示宝库。
 * 具体效果在批3实现（tools/ 下每种道具一个行为类）。
 */
public enum ToolType {
    METAL_DETECTOR(1, "Metal Detector"),
    CLIMBING_ROPE(2, "Climbing Rope"),
    DIVING_GEAR(3, "Diving Gear"),
    HEADLAMP(4, "Headlamp"),
    CAMERA(5, "Camera");

    /** 热键编号 1–5 */
    public final int slot;
    public final String displayName;

    ToolType(int slot, String displayName) {
        this.slot = slot;
        this.displayName = displayName;
    }

    /** @return 热键编号对应的道具；越界返回 null */
    public static ToolType bySlot(int slot) {
        for (ToolType t : values()) {
            if (t.slot == slot) return t;
        }
        return null;
    }

    /** 存档反序列化用；未知名字返回 null（不抛异常）。 */
    public static ToolType byName(String name) {
        if (name == null) return null;
        for (ToolType t : values()) {
            if (t.name().equals(name)) return t;
        }
        return null;
    }
}
