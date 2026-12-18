package com.WOA.Oasis.collect;

/**
 * 一件收藏品的获取记录（进图鉴、进存档）。
 * public 字段 + 无参构造：供 libGDX Json 反射序列化。
 */
public class AcquisitionRecord {

    public String collectibleId;
    /** 发现地点 id（如 "beach_cache"、"shipwreck"），批1/批4 定义 */
    public String locationId;
    /** 获取方式简述（如 "dug up with Metal Detector"） */
    public String method;
    /** 获取时的游戏日与当天秒数 */
    public int day;
    public float timeOfDay;

    public AcquisitionRecord() {}

    public AcquisitionRecord(String collectibleId, String locationId, String method, int day, float timeOfDay) {
        this.collectibleId = collectibleId;
        this.locationId = locationId;
        this.method = method;
        this.day = day;
        this.timeOfDay = timeOfDay;
    }
}
