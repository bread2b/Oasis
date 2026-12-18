package com.WOA.Oasis.collect;

/**
 * 收藏品定义（静态数据，不含获取状态）。批2 建 CollectibleRegistry 登记全部 30 件。
 * 稀有件填写 model/year/condition/serial；普通件可留 null。
 */
public class CollectibleDef {

    public final String id;
    public final String name;
    public final CollectibleCategory category;
    /** 大型物品：不能放进背包，需手推车拖运回家（批4） */
    public final boolean large;
    public final boolean rare;
    public final String model;
    public final String year;
    public final String condition;
    public final String serial;
    /** 贴图路径（相对 core/assets），批2/批6 填 */
    public final String iconPath;

    public CollectibleDef(String id, String name, CollectibleCategory category, boolean large, boolean rare,
                          String model, String year, String condition, String serial, String iconPath) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.large = large;
        this.rare = rare;
        this.model = model;
        this.year = year;
        this.condition = condition;
        this.serial = serial;
        this.iconPath = iconPath;
    }
}
