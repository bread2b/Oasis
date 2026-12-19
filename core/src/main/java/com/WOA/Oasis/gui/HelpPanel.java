package com.WOA.Oasis.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;

import com.WOA.Oasis.tools.ToolSystem;

import java.util.List;

/**
 * 操作说明 / 教程面板（批6，H 打开；新开局自动弹一次）：
 * 左边是目标链（工具棚 → 探测 → 攀爬 → 潜水 → 头灯 → 拍线索 → 宝库 → 集齐 → 展示），已完成打勾、当前步骤高亮并写出做法；
 * 右边是完整按键表。数据来自 {@link ToolSystem#goalChain()}，面板只负责画。
 */
public class HelpPanel {

    private static final Color BG = new Color(0.10f, 0.08f, 0.12f, 0.94f);
    private static final Color BG_INNER = new Color(0.16f, 0.13f, 0.18f, 0.95f);
    private static final Color ACCENT = new Color(1.00f, 0.82f, 0.48f, 1f);
    private static final Color TEXT_DIM = new Color(0.62f, 0.60f, 0.66f, 1f);
    private static final Color GOOD = new Color(0.55f, 0.95f, 0.55f, 1f);
    private static final Color TEAL = new Color(0.35f, 0.82f, 0.78f, 1f);

    /** 按键表：{按键, 作用}（README 的按键表与此一致） */
    static final String[][] KEYS = {
        {"W A S D", "Move"},
        {"E", "Interact: pick up, open, climb, enter / exit, hitch / park the cart, place on display"},
        {"F", "Use the selected tool (dig, lamp on/off, take photo)"},
        {"1 - 5", "Select tool: Detector, Rope, Diving Gear, Headlamp, Camera"},
        {"Tab / I", "Collection codex (arrows / WASD browse, Q / E switch category)"},
        {"In house", "E at a stand: Up / Down pick a find, E / Enter place it. E on a placed find: its card, E again takes it down"},
        {"P", "Photo album and vault clues"},
        {"M", "Minimap"},
        {"H", "This help: goals and controls"},
        {"F5", "Save game"},
        {"Esc", "Close panel / map (quit the game when nothing is open)"},
        {"Ctrl + Enter", "Toggle fullscreen"},
    };

    private final GlyphLayout layout = new GlyphLayout();
    private boolean welcome;

    /** 新开局时以“欢迎”标题打开 */
    public void setWelcome(boolean welcome) { this.welcome = welcome; }

    public void render(SpriteBatch batch, BitmapFont font, Texture px, List<ToolSystem.GoalStep> chain, int sw, int sh) {
        float w = Math.min(980f, sw - 40f), h = Math.min(560f, sh - 40f);
        float x = Math.round((sw - w) / 2f), y = Math.round((sh - h) / 2f), top = y + h;
        rect(batch, px, BG, x, y, w, h);
        rect(batch, px, ACCENT, x, top - 3, w, 3);
        rect(batch, px, TEAL, x, y, w, 2);

        font.setColor(ACCENT);
        font.draw(batch, welcome ? "WELCOME TO OASIS ISLAND" : "HELP - GOALS & CONTROLS", x + 16, top - 14);
        font.setColor(TEXT_DIM);
        String sub = welcome
                ? "Explore, unlock 5 tools one by one, find 30 retro treasures and show them off at home."
                : "Your progress through the island's tool chain, and every key.";
        font.draw(batch, sub, x + 16, top - 36);

        // —— 左：目标链 ——
        float colW = Math.round(w * 0.56f);
        float lx = x + 16, ly = top - 64, lw = colW - 24, lh = h - 64 - 40;
        rect(batch, px, BG_INNER, lx, ly - lh, lw, lh);
        font.setColor(ACCENT);
        font.draw(batch, "GOAL CHAIN", lx + 12, ly - 8);
        int cur = chain == null ? 0 : ToolSystem.currentStep(chain);
        float ry = ly - 32;
        if (chain != null) {
            for (int i = 0; i < chain.size(); i++) {
                ToolSystem.GoalStep s = chain.get(i);
                boolean now = i == cur;
                if (now) rect(batch, px, new Color(0.30f, 0.24f, 0.14f, 1f), lx + 4, ry - 18 - 36, lw - 8, 58);
                // 勾选框
                rect(batch, px, s.done() ? GOOD : now ? ACCENT : TEXT_DIM, lx + 12, ry - 12, 12, 12);
                if (!s.done()) rect(batch, px, now ? new Color(0.30f, 0.24f, 0.14f, 1f) : BG_INNER, lx + 14, ry - 10, 8, 8);
                else { rect(batch, px, BG_INNER, lx + 15, ry - 7, 2, 2); rect(batch, px, BG_INNER, lx + 17, ry - 9, 2, 2); rect(batch, px, BG_INNER, lx + 19, ry - 7, 3, 2); }
                font.setColor(s.done() ? TEXT_DIM : now ? Color.WHITE : TEXT_DIM);
                font.draw(batch, (i + 1) + ". " + s.title(), lx + 32, ry);
                if (now) {
                    font.getData().setScale(0.85f);
                    font.setColor(ACCENT);
                    font.draw(batch, s.how(), lx + 32, ry - 20, lw - 44, Align.left, true);
                    font.getData().setScale(1f);
                    ry -= 38;
                }
                ry -= 22;
            }
            if (cur >= chain.size()) {
                font.setColor(GOOD);
                font.draw(batch, "Everything done - enjoy your island museum!", lx + 12, ry - 4);
            }
        }

        // —— 右：按键表 ——
        float kx = x + colW, ky = ly, kw = w - colW - 16;
        rect(batch, px, BG_INNER, kx, ky - lh, kw, lh);
        font.setColor(ACCENT);
        font.draw(batch, "CONTROLS", kx + 12, ky - 8);
        float row = ky - 32;
        font.getData().setScale(0.85f);
        for (String[] k : KEYS) {
            layout.setText(font, k[0]);
            rect(batch, px, new Color(0.85f, 0.82f, 0.74f, 1f), kx + 12, row - 14, Math.max(20, layout.width + 10), 17);
            font.setColor(new Color(0.12f, 0.10f, 0.14f, 1f));
            font.draw(batch, k[0], kx + 17, row);
            font.setColor(Color.WHITE);
            layout.setText(font, k[1], Color.WHITE, kw - 130, Align.left, true);
            font.draw(batch, k[1], kx + 118, row, kw - 130, Align.left, true);
            row -= Math.max(22, layout.height + 9);
        }
        font.getData().setScale(1f);

        font.setColor(TEXT_DIM);
        font.draw(batch, welcome ? "Press H or Esc to start exploring  -  H opens this again any time"
                : "H / Esc: close", x + 16, y + 24);
        font.setColor(Color.WHITE);
        batch.setColor(Color.WHITE);
    }

    private static void rect(SpriteBatch batch, Texture px, Color c, float x, float y, float w, float h) {
        batch.setColor(c);
        batch.draw(px, x, y, w, h);
    }
}
