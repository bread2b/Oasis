package com.WOA.Oasis.collect;

import com.badlogic.gdx.math.GridPoint2;

import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.IslandMap;

/**
 * 一件收藏品在世界里的摆放（批4，纯数据）：在哪个场景哪一格、玩家（和推车）站哪一格去拿、用什么方式拿。
 * 全部 30 件见 {@link CollectibleSpots}；交互点由 interact.IslandInteractables 按它生成，渲染由 GameScreen 按它画占位图。
 */
public final class CollectibleSpot {

    /** 获取方式 */
    public enum Kind {
        /** 走近按 E 直接拿（可能要先满足 {@link Visibility}） */
        PICKUP,
        /** 大型物品：不能直接拿，推车停在旁边按 E 装车，推回房子门口按 E 卸下才算入藏 */
        LARGE,
        /** 埋在地下：金属探测器找信号、挖出来（{@link #sourceId} = DigSite id） */
        DIG,
        /** 在某个容器里，开容器时一起拿到（{@link #sourceId} = 容器交互点 id，如 tower_chest） */
        CHEST,
        /** 要沿梯子爬到高处才拿得到（瞭望塔顶，需攀爬绳） */
        LADDER
    }

    /** 什么时候看得见 / 拿得到 */
    public enum Visibility {
        ALWAYS,
        /** 只在夜里出现（稀有蝴蝶） */
        NIGHT,
        /** 头灯开着才看得见（洞穴、沉船暗舱） */
        LAMP_ON
    }

    public final String collectibleId;
    public final AreaId area;
    /** 物品所在格（画在这里） */
    public final GridPoint2 tile;
    /** 玩家/推车站的格（可达性测试按它算；大多数等于 tile，摩托艇是码头尽头、塔顶物品是梯子脚） */
    public final GridPoint2 stand;
    public final Kind kind;
    /** DIG：埋藏点 id；CHEST：容器 id；其余 null */
    public final String sourceId;
    public final Visibility visibility;
    /** 提示动词（"Pick up"、"Net"、"Pry out" ...），头顶提示 = 动词 + 名称 */
    public final String verb;
    /** 物品在容器/地下里（世界里只画闪光，不画物品本身） */
    public final boolean hidden;

    CollectibleSpot(String collectibleId, AreaId area, GridPoint2 tile, GridPoint2 stand, Kind kind, String sourceId,
                    Visibility visibility, String verb, boolean hidden) {
        this.collectibleId = collectibleId;
        this.area = area;
        this.tile = new GridPoint2(tile);
        this.stand = new GridPoint2(stand);
        this.kind = kind;
        this.sourceId = sourceId;
        this.visibility = visibility;
        this.verb = verb;
        this.hidden = hidden;
    }

    public CollectibleDef def() { return CollectibleCatalog.get(collectibleId); }

    /** 按时段/头灯判断此刻是否看得见（不看是否已拥有） */
    public boolean isVisible(boolean night, boolean lampOn) {
        return switch (visibility) {
            case ALWAYS -> true;
            case NIGHT -> night;
            case LAMP_ON -> lampOn;
        };
    }

    public float centerX() { return (tile.x + 0.5f) * IslandMap.TILE; }
    public float centerY() { return (tile.y + 0.5f) * IslandMap.TILE; }
    public float standX() { return (stand.x + 0.5f) * IslandMap.TILE; }
    public float standY() { return (stand.y + 0.5f) * IslandMap.TILE; }

    @Override
    public String toString() {
        return collectibleId + "@" + area + "(" + tile.x + "," + tile.y + ")/" + kind;
    }
}
