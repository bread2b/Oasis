package com.WOA.Oasis.island;

import com.badlogic.gdx.math.GridPoint2;

/**
 * 场景间的传送点（纯数据）：站在 from 场景的 stand 格附近（radius 像素内）按 E，若能力满足 gate，
 * 就到 to 场景的 arrival 格。交互点（interact 包）与跨场景可达性（{@link World#reachable}）共用这份数据，
 * 所以“游戏里能不能进”和“测试算出能不能到”是同一条规则。
 */
public final class Portal {
    public final String id;
    public final AreaId from;
    public final GridPoint2 stand;
    /** 触发半径（世界像素，以 stand 格中心为圆心） */
    public final float radius;
    public final AreaId to;
    public final GridPoint2 arrival;
    public final Gate gate;

    public Portal(String id, AreaId from, GridPoint2 stand, float radius, AreaId to, GridPoint2 arrival, Gate gate) {
        this.id = id;
        this.from = from;
        this.stand = stand;
        this.radius = radius;
        this.to = to;
        this.arrival = arrival;
        this.gate = gate;
    }

    public float centerX() { return (stand.x + 0.5f) * IslandMap.TILE; }
    public float centerY() { return (stand.y + 0.5f) * IslandMap.TILE; }
}
