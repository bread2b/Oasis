package com.WOA.Oasis.transport;

import com.badlogic.gdx.math.GridPoint2;

import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.MoveAbilities;

/**
 * 手推车（批4，纯数据 + 规则，不依赖 GL，headless 可测；进存档）。
 *
 * 规则：
 * - 新开局停在房子西侧（主岛标记 cart_home）。走到车旁按 E 挂上，挂着时按 E（附近没有别的交互点）放下。
 * - 挂着时推车跟在玩家身后（绳长 {@link #ROPE}），玩家移动变慢（空车 {@link #SPEED_EMPTY}，装货 {@link #SPEED_LOADED}），
 *   移动能力变为 {@link MoveAbilities#withCart()}：不能涉水/潜水/攀爬/进洞（宝库门可以）。
 * - 大型收藏品不能直接拿：推车停在旁边（{@link #LOAD_RADIUS} 内，挂着或放下都行）按 E 装车；一次装一件。
 * - 推到房子门口（{@link #UNLOAD_RADIUS} 内）按 E 卸下 → 走 acquire 流程正式入藏。
 * 坐标 x,y = 推车着地点中心（世界像素），与玩家脚底中心同一套。
 */
public final class HandCart {

    /** 挂着时与玩家脚底中心的距离（像素） */
    public static final float ROPE = 18f;
    /** 站在推车这么近才能挂上 */
    public static final float HITCH_RADIUS = 26f;
    /** 推车离大型物品站位这么近才能装车 */
    public static final float LOAD_RADIUS = 48f;
    /** 推车离房子门口这么近才能卸货 */
    public static final float UNLOAD_RADIUS = 64f;
    public static final float SPEED_EMPTY = 0.75f;
    public static final float SPEED_LOADED = 0.55f;

    private AreaId area = AreaId.ISLAND;
    private float x, y;
    private boolean hitched;
    /** 车上的大型收藏品 id，null = 空车 */
    private String load;

    /** 回到停放点：空车、没挂上 */
    public void reset(GridPoint2 homeTile) {
        area = AreaId.ISLAND;
        x = (homeTile.x + 0.5f) * IslandMap.TILE;
        y = (homeTile.y + 0.5f) * IslandMap.TILE;
        hitched = false;
        load = null;
    }

    public void place(AreaId area, float x, float y) {
        this.area = area == null ? AreaId.ISLAND : area;
        this.x = x;
        this.y = y;
    }

    public AreaId getArea() { return area; }
    public float getX() { return x; }
    public float getY() { return y; }
    public boolean isHitched() { return hitched; }
    public boolean isLoaded() { return load != null; }
    public String getLoad() { return load; }

    public boolean isCarrying(String collectibleId) {
        return load != null && load.equals(collectibleId);
    }

    public boolean within(AreaId a, float px, float py, float r) {
        if (a != area) return false;
        float dx = px - x, dy = py - y;
        return dx * dx + dy * dy <= r * r;
    }

    /** 玩家（脚底中心）够得着推车、可以挂上 */
    public boolean canHitch(AreaId a, float px, float py) {
        return !hitched && within(a, px, py, HITCH_RADIUS);
    }

    public void hitch() { hitched = true; }

    /**
     * 放下推车。如果推车此刻的着地格推车不能停（绳子拖过水边/墙角），就停在玩家脚下。
     * @param map 当前场景
     */
    public void unhitch(IslandMap map, float playerX, float playerY) {
        hitched = false;
        int tx = IslandMap.toTile(x), ty = IslandMap.toTile(y);
        if (map != null && !map.isWalkable(tx, ty, MoveAbilities.NONE.withCart())) {
            x = playerX;
            y = playerY;
        }
    }

    /** 挂着时每帧跟随：保持在玩家身后 ROPE 距离（像拉着一辆车） */
    public void follow(AreaId a, float px, float py) {
        if (!hitched) return;
        if (a != area) { place(a, px, py - ROPE); return; }
        float dx = x - px, dy = y - py;
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        if (d > ROPE) {
            x = px + dx / d * ROPE;
            y = py + dy / d * ROPE;
        } else if (d < 0.001f) {
            y = py - ROPE;
        }
    }

    /** 装车：只接受目录里的大型物品，且车是空的。@return 是否装上 */
    public boolean load(String collectibleId) {
        CollectibleDef d = CollectibleCatalog.get(collectibleId);
        if (load != null || d == null || !d.large) return false;
        load = collectibleId;
        return true;
    }

    /** 卸货：返回卸下的 id（空车返回 null） */
    public String unload() {
        String id = load;
        load = null;
        return id;
    }

    /** 挂着时玩家的速度系数 */
    public float speedFactor() {
        if (!hitched) return 1f;
        return load != null ? SPEED_LOADED : SPEED_EMPTY;
    }

    /** 读档用：直接恢复状态（校验由 SaveManager 做） */
    public void restore(AreaId area, float x, float y, boolean hitched, String load) {
        place(area, x, y);
        this.hitched = hitched;
        this.load = load;
    }
}
