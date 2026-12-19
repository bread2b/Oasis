package com.WOA.Oasis.tools;

import com.WOA.Oasis.collect.CollectLocation;
import com.WOA.Oasis.island.AreaId;

import java.util.List;

/**
 * 埋藏点目录（批3）。坐标是主岛格坐标（见 docs 第 5 节地图），headless 测试校验它们都在无道具可达的沙/草地上。
 *
 * - palm_cache：南岸孤棕榈（地标 BEACH_CACHE (46,12)）南侧那格。埋藏保险箱 → 攀爬绳（门控链第 1 环）
 *   + 缓存的 3 件收藏品（磁带随身听、金质钢笔、西班牙金币，批4）。
 * - dune_dig：房子东南的沙丘。复古掌上游戏机（批4）+ 一张指向棕榈缓存的纸条。
 * - lagoon_bottle：礁湖东岸沙滩。漂流瓶，提示沉船舱口在深水一侧。
 */
public final class DigSites {

    private DigSites() {}

    private static final List<DigSite> ALL = List.of(
        new DigSite("palm_cache", AreaId.ISLAND, 46, 11, CollectLocation.BEACH_CACHE, ToolType.CLIMBING_ROPE,
                List.of("cassette_player", "gold_fountain_pen", "spanish_coin"),
                "A rusted strongbox under the palm roots! Rope, a cassette player, a gold pen and a doubloon"),
        new DigSite("dune_dig", AreaId.ISLAND, 72, 14, CollectLocation.DUNE_DIG, null, List.of("handheld_console"),
                "A dented tin: a handheld console in a bread bag, and a note: 'X = the lone palm on the south shore'"),
        new DigSite("lagoon_bottle", AreaId.ISLAND, 32, 45, CollectLocation.BEACH, null, List.of(),
                "A message in a bottle: 'The captain's hatch faces the deep water, west side'")
    );

    public static List<DigSite> all() {
        return ALL;
    }

    public static DigSite get(String id) {
        for (DigSite s : ALL) if (s.id.equals(id)) return s;
        return null;
    }
}
