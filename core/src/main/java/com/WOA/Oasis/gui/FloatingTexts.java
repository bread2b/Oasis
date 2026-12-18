package com.WOA.Oasis.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array;

/**
 * 世界坐标下的飘字（例如 "+ Spanish Coin"、"Signal!"）。
 * 单例，方便各处直接调用 add。从旧农场版 Ui/FloatingTexts 原样迁移。
 */
public class FloatingTexts {

    private static FloatingTexts instance;
    public static FloatingTexts getInstance() {
        if (instance == null) instance = new FloatingTexts();
        return instance;
    }

    public static final Color GOLD = new Color(1f, 0.85f, 0.2f, 1f);
    public static final Color ITEM = new Color(0.6f, 1f, 0.6f, 1f);
    public static final Color COST = new Color(1f, 0.45f, 0.4f, 1f);
    public static final Color GOOD = new Color(0.5f, 0.9f, 1f, 1f);

    private static final float LIFETIME = 1.2f;
    private static final float RISE_SPEED = 24f;   // 世界像素 / 秒

    private static class Entry {
        float x, y, age;
        String text;
        Color color;
    }

    private final Array<Entry> entries = new Array<>();
    private final BitmapFont font = new BitmapFont();

    private FloatingTexts() {
        font.getData().setScale(0.6f);
        font.setUseIntegerPositions(false);
    }

    public void add(float x, float y, String text, Color color) {
        Entry e = new Entry();
        e.x = x;
        e.y = y;
        e.text = text;
        e.color = color;
        entries.add(e);
    }

    public void update(float delta) {
        for (int i = entries.size - 1; i >= 0; i--) {
            Entry e = entries.get(i);
            e.age += delta;
            e.y += RISE_SPEED * delta;
            if (e.age >= LIFETIME) entries.removeIndex(i);
        }
    }

    /** 在世界 batch（已设置相机投影）内调用 */
    public void render(SpriteBatch batch) {
        for (Entry e : entries) {
            float a = Math.min(1f, (LIFETIME - e.age) / (LIFETIME * 0.5f));
            font.setColor(e.color.r, e.color.g, e.color.b, a);
            font.draw(batch, e.text, e.x, e.y);
        }
        font.setColor(Color.WHITE);
    }
}
