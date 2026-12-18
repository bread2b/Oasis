package com.WOA.Oasis.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;

/**
 * 共享的 1x1 白色纹理：画占位色块、昼夜色调、面板底色（配合 batch.setColor 着色）。
 * 运行时生成，不依赖美术资源。由 MainGame.dispose() 统一释放。
 */
public final class Pixel {

    private static Texture texture;

    private Pixel() {}

    public static Texture get() {
        if (texture == null) {
            Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
            pm.setColor(Color.WHITE);
            pm.fill();
            texture = new Texture(pm);
            pm.dispose();
        }
        return texture;
    }

    public static void dispose() {
        if (texture != null) {
            texture.dispose();
            texture = null;
        }
    }
}
