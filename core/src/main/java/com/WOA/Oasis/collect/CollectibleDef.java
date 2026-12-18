package com.WOA.Oasis.collect;

import com.WOA.Oasis.tools.ToolType;

/**
 * 收藏品定义（静态数据，不含获取状态）。30 件登记在 {@link CollectibleCatalog}。
 * UI 显示英文（默认字体无中文），nameZh 只存档案/以后换字体用。
 */
public final class CollectibleDef {

    public final String id;
    public final String name;
    public final String nameZh;
    public final CollectibleCategory category;
    public final Rarity rarity;
    public final String model;
    public final String year;
    public final String condition;
    /** 唯一编号 */
    public final String serial;
    /** 1–2 句英文描述 */
    public final String description;
    /** 大型物品：不能放进背包，需手推车拖运回家（批4） */
    public final boolean large;

    // ---- 获取（批4 按这些字段摆放；图鉴用 locationHint 当线索）----
    public final CollectLocation location;
    /** 获取方式（写进 AcquisitionRecord.method 的默认值） */
    public final String method;
    /** 未获得时图鉴显示的线索（只有方向，没有坐标） */
    public final String locationHint;
    /** 获取所需道具，null = 无门控 */
    public final ToolType requiredTool;
    /** 额外需要的道具（如沉船暗舱要头灯），可空 */
    public final ToolType extraTool;

    /** 图标路径（相对 core/assets）；批6 按此规则放正式图，目前文件不存在，UI 用类别色块占位。 */
    public final String iconPath;

    private CollectibleDef(Builder b) {
        this.id = b.id;
        this.name = b.name;
        this.nameZh = b.nameZh;
        this.category = b.category;
        this.rarity = b.rarity;
        this.model = b.model;
        this.year = b.year;
        this.condition = b.condition;
        this.serial = b.serial;
        this.description = b.description;
        this.large = b.large;
        this.location = b.location;
        this.method = b.method;
        this.locationHint = b.hint;
        this.requiredTool = b.location == null ? null : b.location.gate;
        this.extraTool = b.extraTool;
        this.iconPath = "collectibles/" + b.id + ".png";
    }

    public boolean isGated() {
        return requiredTool != null || extraTool != null;
    }

    /** 链式构造，让 30 条数据一眼能读懂。 */
    public static final class Builder {
        private final String id;
        private final CollectibleCategory category;
        private String name, nameZh, model, year, condition, serial, description, method, hint;
        private Rarity rarity;
        private boolean large;
        private CollectLocation location;
        private ToolType extraTool;

        public Builder(String id, CollectibleCategory category) {
            this.id = id;
            this.category = category;
        }

        public Builder name(String en, String zh) { this.name = en; this.nameZh = zh; return this; }
        public Builder rarity(Rarity r) { this.rarity = r; return this; }
        public Builder large() { this.large = true; return this; }
        public Builder spec(String model, String year, String condition, String serial) {
            this.model = model; this.year = year; this.condition = condition; this.serial = serial;
            return this;
        }
        public Builder desc(String d) { this.description = d; return this; }
        /** 获取地点 + 方式 + 图鉴线索；所需道具取自地点的门控 */
        public Builder found(CollectLocation loc, String method, String hint) {
            this.location = loc; this.method = method; this.hint = hint;
            return this;
        }
        public Builder alsoNeeds(ToolType t) { this.extraTool = t; return this; }

        public CollectibleDef build() { return new CollectibleDef(this); }
    }
}
