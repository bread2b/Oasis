package com.WOA.Oasis;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import com.WOA.Oasis.gui.Art;
import com.WOA.Oasis.gui.Pixel;

/** 入口：持有共享 SpriteBatch，启动 GameScreen。以后的标题画面/读档选择也从这里切 Screen。 */
public class MainGame extends Game {

    public SpriteBatch batch;

    @Override
    public void create() {
        batch = new SpriteBatch();
        setScreen(new GameScreen(this));
    }

    @Override
    public void render() {
        super.render();
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        if (batch != null) batch.dispose();
        Pixel.dispose();
        Art.dispose();
    }
}
