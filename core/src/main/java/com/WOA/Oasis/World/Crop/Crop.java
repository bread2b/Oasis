package com.WOA.Oasis.World.Crop;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.WOA.Oasis.Balance;
import com.WOA.Oasis.Inventory.Item;
import com.WOA.Oasis.World.Drop.DropItem;
import com.WOA.Oasis.World.Drop.WorldDropManager;

public abstract class Crop {

    protected CropType type;
    protected float x, y;          // 地块左下角坐标
    protected int stage = 0;
    protected float timer = 0f;

    // === 尺寸定义 ===
    protected static final int TILE_SIZE = 16;   // 地块大小
    protected static final int CROP_HEIGHT = 32; // 作物高度（16x32）

    public Crop(CropType type, float x, float y) {
        this.type = type;
        this.x = x;
        this.y = y;
    }

    // 土壤湿度：种下时是干的，浇水后才生长；跨天变干（见 dry()）
    protected boolean watered = false;

    public boolean isWatered() {
        return watered;
    }

    public void water() {
        watered = true;
    }

    /** 跨天调用：土壤变干，需重新浇水 */
    public void dry() {
        watered = false;
    }

    /** 收获时按 Balance.SEED_DROP_CHANCE 概率掉对应种子 */
    protected void dropSeeds(Item seed) {
        if (MathUtils.random() < Balance.SEED_DROP_CHANCE) {
            int n = MathUtils.random(1, Balance.SEED_DROP_MAX);
            WorldDropManager.getInstance().Spawn(new DropItem(x, y, seed, n));
        }
    }

    // 🌱 作物生长逻辑（未浇水不生长）
    public void update(float delta) {
        if (!watered) return;
        timer += delta;
        if (timer >= type.growTime && stage < type.stages - 1) {
            timer = 0;
            stage++;
        }
    }

    // 是否成熟
    public boolean isMature() {
        return stage >= type.stages - 1;
    }

    // ⭐ 关键：渲染用 Y（让 16x32 的作物贴地）
    protected float getRenderY() {
        return y;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    public CropType getType() {
        return type;
    }

    public int getStage() { return stage; }
    public float getTimer() { return timer; }

    /** 读档还原生长状态（阶段会被限制在合法范围内） */
    public void restoreState(int stage, float timer, boolean watered) {
        this.stage = Math.max(0, Math.min(stage, type.stages - 1));
        this.timer = Math.max(0f, timer);
        this.watered = watered;
    }

    // 子类实现
    public abstract void render(SpriteBatch batch);
    public abstract void harvest();
}
