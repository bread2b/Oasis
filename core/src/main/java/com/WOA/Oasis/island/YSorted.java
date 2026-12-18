package com.WOA.Oasis.island;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;

/** 参与 y 排序绘制的实体（玩家、以后的动物等）。sortY 越大越靠后（先画）。 */
public interface YSorted {
    float sortY();

    void draw(SpriteBatch batch);
}
