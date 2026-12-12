package com.WOA.Oasis.Combat;

/**
 * 体力：与 Health（战斗血量）完全独立。体力只由农活消耗，耗尽的后果由 GameScreen 处理（晕倒结束当天）。
 */
public class Stamina {

    private final int max;
    private int current;

    public Stamina(int max) {
        this.max = Math.max(1, max);
        this.current = this.max;
    }

    public int getMax() { return max; }
    public int getCurrent() { return current; }
    public boolean isEmpty() { return current <= 0; }

    public void spend(int amount) {
        if (amount <= 0) return;
        current = Math.max(0, current - amount);
    }

    public void restore(int amount) {
        if (amount <= 0) return;
        current = Math.min(max, current + amount);
    }

    public void setCurrent(int value) {
        current = Math.max(0, Math.min(max, value));
    }
}
