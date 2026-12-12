package com.WOA.Oasis.World.Tree;

import com.WOA.Oasis.World.Drop.DropCurrency;
import com.WOA.Oasis.World.Drop.DropItem;
import com.WOA.Oasis.World.Drop.Dropresult;
import com.WOA.Oasis.World.Drop.WorldDropManager;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.WOA.Oasis.Balance;
import com.WOA.Oasis.Economy.CurrencyType;
import com.WOA.Oasis.Inventory.Item;
import com.WOA.Oasis.Inventory.Items.tool.Axeitem;
import com.WOA.Oasis.Inventory.Items.tool.Pickitem;
import com.WOA.Oasis.World.Drop.DropType;
import com.badlogic.gdx.utils.Array;


public abstract class TreeBase {

    public enum State {
        SAPLING,
        GROWN,
        ADULT,
        HARVESTED,
        STUMP,
        CLEARED   // 树桩已清理，等待在原地重新长出
    }

    protected float x, y;
    protected State state;
    protected int hp;
    private float regrowTimer = 0f;

    // ⭐ 子类必须提供贴图
    protected abstract Texture getSaplingTex();
    protected abstract Texture getAdultTex();
    protected abstract Texture getHarvestedTex();
    protected abstract Texture getStumpTex();

    // ⭐ 子类可自定义文案
    protected abstract String getHarvestMessage();
    protected abstract String getChopMessage();

    // 多掉落系统（支持金币 + 物品）
    public abstract Array<Dropresult> getDrops(DropType type);


    protected TreeBase(float x, float y, State state) {
        this.x = x;
        this.y = y;
        this.state = state;
        
        System.out.println("🌳 Tree created: state=" + state + ", hp=" + hp);
        // 可砍状态统一 5 HP
        if (state == State.ADULT || state == State.HARVESTED) {
            this.hp = 3;
        } else {
            this.hp = 1;
        }
    }

    /**
 * 使用物品与树交互
 * @return true = 这棵树需要被从世界中移除
 */
    public boolean interact(Item item) {
        if (item == null) return false;

        // 🪓 斧子：砍树
        if (item instanceof Axeitem) {
            if (canChop()) {
                chopOnce();
            }
            return false;
        }
        // ⛏ 镐子：清树桩
        if (item instanceof Pickitem) {
            if (state == State.STUMP) {
                // 清理树桩：树对象保留在原地，计时后重新长出（不再从世界移除）
                state = State.CLEARED;
                regrowTimer = 0f;
            }
        }
        return false;
    }

    public void update(float delta) {
        if (state == State.HARVESTED) {
            regrowTimer += delta;
            if (regrowTimer >= Balance.FRUIT_REGROW_SECONDS) {
                regrowTimer = 0f;
                state = State.ADULT;
            }
        } else if (state == State.CLEARED) {
            regrowTimer += delta;
            if (regrowTimer >= Balance.STUMP_REGROW_SECONDS) {
                regrowTimer = 0f;
                hp = 3;
                state = State.ADULT;
            }
        }
    }

    /** 树干碰撞盒（写入 out）；已清理的树没有碰撞 */
    public boolean getTrunkRect(Rectangle out) {
        if (state == State.CLEARED) return false;
        float w = getAdultTex().getWidth();
        out.set(x + (w - Balance.TRUNK_WIDTH) / 2f, y, Balance.TRUNK_WIDTH, Balance.TRUNK_HEIGHT);
        return true;
    }

    public void render(SpriteBatch batch) {
        if (state == State.CLEARED) return;
        Texture tex = switch (state) {
            case SAPLING -> getSaplingTex();
            case GROWN, ADULT -> getAdultTex();
            case HARVESTED -> getHarvestedTex();
            case STUMP, CLEARED -> getStumpTex();
        };

        batch.draw(tex, x, y);
    }

    // ⭐ 采摘
    public void harvest() {
        if (state != State.ADULT) return;

        spawnDrops(DropType.HARVEST);
        state = State.HARVESTED;
        System.out.println(getHarvestMessage());
    }

    // ⭐ 砍树
    public void chopOnce() {
        if (state == State.STUMP || state == State.SAPLING) return;

        hp--;
        System.out.println(getChopMessage() + " HP 剩余：" + hp);

        if (hp <= 0) {
            spawnDrops(DropType.CHOP);
            state = State.STUMP;
            System.out.println("🌴 树被砍倒！");
        }
    }

    // ⭐ 交互范围：传入玩家中心点，与树干底部中心比较
    public boolean isNear(float playerCenterX, float playerCenterY) {
        if (state == State.CLEARED) return false;
        float tx = x + getAdultTex().getWidth() / 2f;
        float ty = y + Balance.TRUNK_HEIGHT / 2f;
        float dx = playerCenterX - tx;
        float dy = playerCenterY - ty;
        float r = Balance.TREE_INTERACT_RADIUS;
        return dx * dx + dy * dy <= r * r;
    }

    // 对外判断
    public boolean canHarvest() {
        return state == State.ADULT;
    }

    public boolean canChop() {
        return state == State.ADULT || state == State.HARVESTED;
    }

    public boolean canRemoveStump() {
        return state == State.STUMP;
    }

    public float getX() {
        return x;
    }

    public float getY() {
        return y;
    }

    protected void spawnDrops(DropType type) {

    Array<Dropresult> drops = getDrops(type);
    if (drops == null) return;

    for (Dropresult drop : drops) {

        for (int i = 0; i < drop.amount; i++) {

            float dx = MathUtils.random(-15, 15);
            float dy = MathUtils.random(-15, 15);

            if (drop.type == DropType.GOLD) {
                WorldDropManager.getInstance().Spawn(
                    new DropCurrency(x + dx, y + dy, CurrencyType.GOLD, 1)
                );
            } else {
                WorldDropManager.getInstance().Spawn(
                    new DropItem(x + dx, y + dy, drop.item, 1)
                );
            }
        }
    }
}




}
