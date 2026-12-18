package com.WOA.Oasis.tools;

import com.WOA.Oasis.collect.CollectLocation;
import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.IslandMap;

import java.util.List;

/**
 * 一个埋藏点（金属探测器的目标，纯数据）。
 *
 * 可扩展：批4 往 {@link #collectibles} 里填收藏品 id 即可（挖开时逐件 acquire）。
 * 一个点“挖空”的条件是：已挖过 且 奖励道具已拥有 且 列表里的收藏品都已拥有（{@link ToolSystem#isExhausted}）。
 * 所以批3 存档里已经挖过的点，批4 加了收藏品后会重新有信号、可以再挖一次，不会漏拿。
 */
public final class DigSite {

    public final String id;
    public final AreaId area;
    /** 埋藏格 */
    public final int tx, ty;
    /** 收藏品获取地点（获取记录用） */
    public final CollectLocation location;
    /** 挖出来的道具（可为 null） */
    public final ToolType tool;
    /** 挖出来的收藏品 id（批4 填） */
    public final List<String> collectibles;
    /** 挖开时的描述（挖到了什么） */
    public final String findText;

    public DigSite(String id, AreaId area, int tx, int ty, CollectLocation location, ToolType tool,
                   List<String> collectibles, String findText) {
        this.id = id;
        this.area = area;
        this.tx = tx;
        this.ty = ty;
        this.location = location;
        this.tool = tool;
        this.collectibles = List.copyOf(collectibles);
        this.findText = findText;
    }

    public float centerX() { return (tx + 0.5f) * IslandMap.TILE; }
    public float centerY() { return (ty + 0.5f) * IslandMap.TILE; }
}
