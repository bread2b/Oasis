package com.WOA.Oasis.island;

import com.badlogic.gdx.graphics.Color;

/**
 * 游戏内时间与昼夜循环。
 *
 * 一天 = DAY_LENGTH_SECONDS 现实秒，时间连续流动、不强制跨天结算（新方向没有体力/订单）。
 * 昼夜色调关键帧沿用旧农场版 Hud.drawDayNightOverlay 的配色思路，改为按 24 小时钟点取值，
 * 以后头灯/夜视镜按 {@link #getDarkness()} 判断“天黑”。
 */
public class GameClock {

    /** 一个游戏日的现实秒数（10 分钟）。调参入口。 */
    public static final float DAY_LENGTH_SECONDS = 600f;
    /** 新开局时刻：早上 8 点。 */
    public static final float START_HOUR = 8f;

    private int day = 1;
    /** 当天已过去的现实秒数 [0, DAY_LENGTH_SECONDS) */
    private float timeOfDay = START_HOUR / 24f * DAY_LENGTH_SECONDS;

    /**
     * 色调关键帧：{一天进度(0=00:00), r, g, b, a}。a 即“暗度”。
     * 夜 → 黎明(05:00–07:00) → 白天 → 黄昏(18:00–19:00 橙) → 夜(20:30 后深蓝)。
     */
    private static final float[][] TINT_KEYS = {
        {0.000f, 0.05f, 0.07f, 0.25f, 0.60f},
        {0.208f, 0.05f, 0.07f, 0.25f, 0.60f},   // 05:00
        {0.250f, 0.20f, 0.25f, 0.50f, 0.35f},   // 06:00 清晨蓝灰
        {0.292f, 1.00f, 0.85f, 0.60f, 0.00f},   // 07:00 白天无色调
        {0.750f, 1.00f, 0.85f, 0.60f, 0.00f},   // 18:00
        {0.792f, 0.95f, 0.45f, 0.15f, 0.30f},   // 19:00 黄昏橙
        {0.854f, 0.05f, 0.07f, 0.25f, 0.55f},   // 20:30 夜晚深蓝
        {1.000f, 0.05f, 0.07f, 0.25f, 0.60f},
    };

    /** 时段（HUD 显示用）。与色调关键帧对应：夜 20:30–05:00，黎明 05:00–07:00，白天 07:00–18:00，黄昏 18:00–20:30。 */
    public enum Period {
        NIGHT("Night"), DAWN("Dawn"), DAY("Day"), DUSK("Dusk");
        public final String label;
        Period(String label) { this.label = label; }
    }

    public Period getPeriod() {
        float p = getProgress();
        if (p < 0.208f || p >= 0.854f) return Period.NIGHT;
        if (p < 0.292f) return Period.DAWN;
        if (p < 0.750f) return Period.DAY;
        return Period.DUSK;
    }

    public void update(float delta) {
        timeOfDay += delta;
        while (timeOfDay >= DAY_LENGTH_SECONDS) {
            timeOfDay -= DAY_LENGTH_SECONDS;
            day++;
        }
    }

    /** 读档用 */
    public void restore(int day, float timeOfDay) {
        this.day = Math.max(1, day);
        this.timeOfDay = Math.max(0f, Math.min(timeOfDay, DAY_LENGTH_SECONDS - 0.01f));
    }

    public int getDay() { return day; }
    public float getTimeOfDay() { return timeOfDay; }

    /** 当天进度 [0,1)，0 = 00:00 */
    public float getProgress() { return timeOfDay / DAY_LENGTH_SECONDS; }

    public int getHour() { return (int) (getProgress() * 24f); }
    public int getMinute() { return (int) (getProgress() * 24f * 60f) % 60; }

    /** "Day 3  08:05  Day" */
    public String format() {
        return String.format("Day %d  %02d:%02d  %s", day, getHour(), getMinute(), getPeriod().label);
    }

    /** 当前色调写入 out（rgb = 色调，a = 暗度 0..1），返回 out。 */
    public Color getTint(Color out) {
        float p = getProgress();
        for (int i = 0; i < TINT_KEYS.length - 1; i++) {
            float[] a = TINT_KEYS[i], b = TINT_KEYS[i + 1];
            if (p >= a[0] && p <= b[0]) {
                float t = b[0] > a[0] ? (p - a[0]) / (b[0] - a[0]) : 0f;
                return out.set(
                    a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t,
                    a[3] + (b[3] - a[3]) * t, a[4] + (b[4] - a[4]) * t);
            }
        }
        float[] last = TINT_KEYS[TINT_KEYS.length - 1];
        return out.set(last[1], last[2], last[3], last[4]);
    }

    /** 暗度 0（白天）..约 0.6（深夜）。头灯/夜视等后续按此判断。 */
    public float getDarkness() {
        return getTint(tmp).a;
    }

    private final Color tmp = new Color();
}
