package com.WOA.Oasis.tools;

/**
 * 5 种功能性道具（定版，顺序 = 门控链顺序 = 热键 1–5）。
 * 门控链：金属探测器 → 埋藏保险箱(攀爬绳) → 瞭望塔木箱(潜水装备) → 沉船(头灯) → 黑暗洞穴(照相机) → 照片线索揭示宝库。
 * 行为见 {@link ToolSystem}（探测/挖掘/拍照/能力）与 interact.IslandInteractables（攀爬/潜入/进洞/发放）。
 */
public enum ToolType {
    METAL_DETECTOR(1, "Metal Detector", "DET",
            "Hold it (1) and follow the signal meter. F digs when it peaks. Try the lone palm on the south beach"),
    CLIMBING_ROPE(2, "Climbing Rope", "ROPE",
            "The rope fits the iron anchors on the east cliff (follow the jungle path east, press E)"),
    DIVING_GEAR(3, "Diving Gear", "DIVE",
            "You can swim in deep water now. The wreck in the west lagoon has a hatch on its deep side"),
    HEADLAMP(4, "Headlamp", "LAMP",
            "F toggles the lamp (hold it with 4). The dark cave in the northwest is waiting"),
    CAMERA(5, "Camera", "CAM",
            "F takes photos. The mural, the tower view and the wreck nameplate hide a secret (P: album)");

    /** 热键编号 1–5 */
    public final int slot;
    public final String displayName;
    /** 道具栏的缩写（占位图标下方） */
    public final String abbrev;
    /** 获得时的“下一步”提示（教程引导） */
    public final String nextHint;

    ToolType(int slot, String displayName, String abbrev, String nextHint) {
        this.slot = slot;
        this.displayName = displayName;
        this.abbrev = abbrev;
        this.nextHint = nextHint;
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
