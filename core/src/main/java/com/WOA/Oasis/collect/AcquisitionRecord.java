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
    /** 第几件获得的（1 起，存档 v2 新增；v1 存档读入时按顺序补）。 */
    public int order;

    public AcquisitionRecord() {}

    public AcquisitionRecord(String collectibleId, String locationId, String method, int day, float timeOfDay) {
        this.collectibleId = collectibleId;
        this.locationId = locationId;
        this.method = method;
        this.day = day;
        this.timeOfDay = timeOfDay;
    }

    /** "Day 3, 14:20"（timeOfDay 是现实秒，按 GameClock 的 24h 换算） */
    public String formatTime() {
        float p = timeOfDay / com.WOA.Oasis.island.GameClock.DAY_LENGTH_SECONDS;
        int minutes = (int) (p * 24f * 60f);
        return String.format("Day %d, %02d:%02d", day, (minutes / 60) % 24, minutes % 60);
    }
}
