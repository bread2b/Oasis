package com.WOA.Oasis.Inventory.Items.crops;

import com.badlogic.gdx.graphics.Texture;
import com.WOA.Oasis.Inventory.Item;

public class BananaItem extends Item {

    public BananaItem() {
        super(
            "banana",
            new Texture("items/mango.png"), // 暂无香蕉贴图，临时复用芒果
            20
        );
    }
}
