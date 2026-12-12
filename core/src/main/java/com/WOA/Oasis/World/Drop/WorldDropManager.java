package com.WOA.Oasis.World.Drop;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array;
import com.WOA.Oasis.Balance;
import com.WOA.Oasis.Player;
import com.WOA.Oasis.Inventory.ItemRegistry;
import com.WOA.Oasis.Ui.FloatingTexts;

/**
 * WorldDropManager
 * 统一管理世界中的掉落物
 */
public class WorldDropManager {
    private static WorldDropManager instance;
    public static WorldDropManager getInstance() {
        if (instance == null) {
            instance = new WorldDropManager();
        }
        return instance;
    }

    private final Array<DropItem> drops = new Array<>();

    // 生成掉落物（树 / 敌人 / 箱子 都用这个）
    public void Spawn(DropItem drop) {
        drops.add(drop);
    }

    /** 清空地上所有掉落物（新开局 / 读档时用，单例不随 GameScreen 重建） */
    public void clear() {
        drops.clear();
        fullWarnCooldown = 0f;
    }

    private float fullWarnCooldown = 0f;

    // ⭐ 每帧更新（靠近拾取 + 掉落保护）
    public void Update(Player player, float delta) {

    if (fullWarnCooldown > 0f) fullWarnCooldown -= delta;

    float pickupRadius = player.getPickupRadius();
    float pickupRadius2 = pickupRadius * pickupRadius;

    // ⭐ 吸附参数
    final float ATTRACT_RADIUS = pickupRadius * 1.2f; // 吸附半径
    final float ATTRACT_RADIUS2 = ATTRACT_RADIUS * ATTRACT_RADIUS;
    final float ATTRACT_SPEED = 0.21f;                // 吸附速度
    final float PICK_DISTANCE2 = 6f * 6f;              // 贴近即拾取

    for (int i = drops.size - 1; i >= 0; i--) {

    DropItem drop = drops.get(i);

    // 生存时间
    drop.Update(delta);
    if (drop.AliveTime < DropItem.PICKUP_GRACE) continue;

    float dropCx = drop.Position.x + DropItem.SIZE / 2f;
    float dropCy = drop.Position.y + DropItem.SIZE / 2f;

    float dx = player.getCenterX() - dropCx;
    float dy = player.getCenterY() - dropCy;
    float dist2 = dx * dx + dy * dy;

    // ========== 吸附判定 ==========
    boolean canPickup;
    if (drop instanceof DropCurrency) {
        canPickup = true;
    } else {
        canPickup = player.Getbag().CanAdd(drop.Item, drop.Amount);
    }

    // 背包放不下：靠近时给出明确提示（冷却限频，避免刷屏）
    if (!canPickup && dist2 <= pickupRadius2 && fullWarnCooldown <= 0f) {
        fullWarnCooldown = Balance.BAG_FULL_WARN_COOLDOWN;
        FloatingTexts.getInstance().add(player.getX(), player.getY() + player.getHeight() + 6f,
                "Bag full! Can't pick up " + ItemRegistry.displayName(drop.Item), FloatingTexts.COST);
    }

    if (canPickup && dist2 <= ATTRACT_RADIUS2) {
        drop.IsAttracting = true;
    }

    if (drop.IsAttracting) {
        drop.AttractTo(
            player.getCenterX() - DropItem.SIZE / 2f,
            player.getCenterY() - DropItem.SIZE / 2f,
            ATTRACT_SPEED
        );
    }

    // ========== 真正拾取 ==========
    if (dist2 <= PICK_DISTANCE2) {

        if (drop instanceof DropCurrency) {
            drop.onPickup(player);
            FloatingTexts.getInstance().add(player.getX(), player.getY() + player.getHeight() + 6f,
                    "+" + drop.Amount + "g", FloatingTexts.GOLD);
            drops.removeIndex(i);
            continue;
        }

        // 普通物品
        int added = player.Getbag().Additem(drop.Item, drop.Amount);
        if (added > 0) {
            FloatingTexts.getInstance().add(player.getX(), player.getY() + player.getHeight() + 6f,
                    "+" + added + " " + ItemRegistry.displayName(drop.Item), FloatingTexts.ITEM);
        }
        drop.Amount -= added;
        if (drop.Amount <= 0) {
            drops.removeIndex(i);
        }
    }
}

}

    // 渲染掉落物
    public void Render(SpriteBatch batch) {
        for (DropItem drop : drops) {
            drop.Render(batch);
        }
    }
}
