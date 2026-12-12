package com.WOA.Oasis.World.Crop;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.WOA.Oasis.Balance;
import com.badlogic.gdx.utils.Array;

public class CropManager {

    private final Array<Crop> crops = new Array<>();

    // ✅ 新增：供 WorldManager 使用
    public void addCrop(Crop crop) {
        crops.add(crop);
    }

    public void update(float delta) {
        for (Crop crop : crops) {
            crop.update(delta);
        }
    }

    public void render(SpriteBatch batch) {
        for (Crop crop : crops) {
            crop.render(batch);
        }
    }

    /** 传入玩家中心点；与作物地块中心（16x16）比较 */
    public boolean tryHarvest(float playerCenterX, float playerCenterY) {
        float r = Balance.CROP_INTERACT_RADIUS;
        for (int i = crops.size - 1; i >= 0; i--) {
            Crop crop = crops.get(i);
            float dx = playerCenterX - (crop.getX() + 8f);
            float dy = playerCenterY - (crop.getY() + 8f);
            if (crop.isMature() && dx * dx + dy * dy <= r * r) {

                crop.harvest();
                crops.removeIndex(i);
                return true;
            }
        }
        return false;
    }


    public boolean tryPlant(Crop crop) {

    for (Crop c : crops) {
        if (Math.abs(c.getX() - crop.getX()) < 16 &&
            Math.abs(c.getY() - crop.getY()) < 16) {
            return false;
        }
    }

    crops.add(crop);
    return true;
}


    public Array<Crop> getCrops() {
        return crops;
    }
}
