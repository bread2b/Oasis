package com.WOA.Oasis.gui;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import com.WOA.Oasis.tools.ToolType;

/**
 * 5 种道具的占位图标（12x12 “像素格”色块拼成，按 size 缩放；批6 换正式像素图标）。
 * 1990s 电子/工业风配色：米灰塑料、橙黄警示、黑色橡胶。
 * 批6：优先画正式图标 collectathon/tools/&lt;tool&gt;.png（24x24，{@link Art}）；未获得时压暗成剪影。缺图时退回色块。
 */
public final class ToolIcons {

    private ToolIcons() {}

    /** 在 (x,y) 画边长 size 的图标；dim = 未获得（暗剪影） */
    public static void draw(SpriteBatch b, Texture px, ToolType t, float x, float y, float size, boolean dim) {
        Texture icon = Art.get().tool(t);
        if (icon != null) {
            if (dim) b.setColor(0.16f, 0.15f, 0.19f, 0.9f);
            else b.setColor(1f, 1f, 1f, 1f);
            b.draw(icon, Math.round(x), Math.round(y), Math.round(size), Math.round(size));
            b.setColor(1f, 1f, 1f, 1f);
            return;
        }
        float u = size / 12f;
        switch (t) {
            case METAL_DETECTOR -> {
                c(b, dim, 0x2B2B2BFF); r(b, px, x, y, u, 5, 2, 1, 9);       // 杆
                c(b, dim, 0xD8D2C0FF); r(b, px, x, y, u, 3, 9, 4, 2);        // 手柄壳
                c(b, dim, 0xF2B233FF); r(b, px, x, y, u, 4, 8, 2, 1);        // 橙色按钮
                c(b, dim, 0x2B2B2BFF); r(b, px, x, y, u, 1, 0, 9, 3);        // 探盘
                c(b, dim, 0xF2B233FF); r(b, px, x, y, u, 2, 1, 7, 1);
            }
            case CLIMBING_ROPE -> {
                c(b, dim, 0xC9A76AFF); r(b, px, x, y, u, 2, 2, 8, 8);
                c(b, dim, 0x8A6A3AFF); r(b, px, x, y, u, 4, 4, 4, 4);
                c(b, dim, 0xE2C68AFF); r(b, px, x, y, u, 2, 6, 8, 1); r(b, px, x, y, u, 2, 3, 8, 1);
                c(b, dim, 0x5A5A5AFF); r(b, px, x, y, u, 9, 9, 3, 3);        // 铁钩
            }
            case DIVING_GEAR -> {
                c(b, dim, 0x2B2B2BFF); r(b, px, x, y, u, 1, 4, 10, 6);       // 面罩框
                c(b, dim, 0x6FD3E0FF); r(b, px, x, y, u, 2, 5, 3, 4); r(b, px, x, y, u, 7, 5, 3, 4);   // 镜片
                c(b, dim, 0xF2B233FF); r(b, px, x, y, u, 9, 0, 2, 5);        // 呼吸管
                r(b, px, x, y, u, 7, 0, 3, 1);
            }
            case HEADLAMP -> {
                c(b, dim, 0x2B2B2BFF); r(b, px, x, y, u, 0, 4, 12, 2);       // 头带
                c(b, dim, 0xD8D2C0FF); r(b, px, x, y, u, 3, 3, 6, 5);        // 灯壳
                c(b, dim, 0xFFF2A8FF); r(b, px, x, y, u, 4, 4, 4, 3);        // 灯面
                c(b, dim, 0xFFE070FF); r(b, px, x, y, u, 5, 9, 2, 2); r(b, px, x, y, u, 2, 9, 1, 2); r(b, px, x, y, u, 9, 9, 1, 2);
            }
            case CAMERA -> {
                c(b, dim, 0xD8D2C0FF); r(b, px, x, y, u, 0, 2, 12, 7);       // 机身
                c(b, dim, 0x2B2B2BFF); r(b, px, x, y, u, 0, 6, 12, 1); r(b, px, x, y, u, 4, 3, 5, 5);   // 黑皮带 + 镜头框
                c(b, dim, 0x5FA8D8FF); r(b, px, x, y, u, 5, 4, 3, 3);        // 镜片
                c(b, dim, 0xF2B233FF); r(b, px, x, y, u, 9, 9, 2, 1);        // 快门
            }
        }
        b.setColor(1f, 1f, 1f, 1f);
    }

    private static void c(SpriteBatch b, boolean dim, int rgba) {
        float r = ((rgba >>> 24) & 0xFF) / 255f, g = ((rgba >>> 16) & 0xFF) / 255f, bl = ((rgba >>> 8) & 0xFF) / 255f;
        if (dim) b.setColor(0.22f, 0.20f, 0.24f, 1f);
        else b.setColor(r, g, bl, 1f);
    }

    private static void r(SpriteBatch b, Texture px, float x, float y, float u, int gx, int gy, int gw, int gh) {
        b.draw(px, Math.round(x + gx * u), Math.round(y + gy * u), Math.round(gw * u), Math.round(gh * u));
    }
}
