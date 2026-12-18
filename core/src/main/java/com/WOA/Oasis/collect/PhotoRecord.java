package com.WOA.Oasis.collect;

/**
 * 一张照片（进相册、进存档 v3）。public 字段 + 无参构造：供 libGDX Json 反射。
 * day = 0 表示时间未知（从 v2 存档迁移来的、只有 id 的照片）。
 */
public class PhotoRecord {

    public String subjectId;
    public int day;
    public float timeOfDay;
    /** 第几张（1 起） */
    public int order;

    public PhotoRecord() {}

    public PhotoRecord(String subjectId, int day, float timeOfDay) {
        this.subjectId = subjectId;
        this.day = day;
        this.timeOfDay = timeOfDay;
    }

    /** "Day 3, 14:20"；时间未知时 "-" */
    public String formatTime() {
        if (day <= 0) return "-";
        float p = timeOfDay / com.WOA.Oasis.island.GameClock.DAY_LENGTH_SECONDS;
        int minutes = (int) (p * 24f * 60f);
        return String.format("Day %d, %02d:%02d", day, (minutes / 60) % 24, minutes % 60);
    }
}
