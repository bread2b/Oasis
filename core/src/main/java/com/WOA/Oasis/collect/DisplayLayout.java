package com.WOA.Oasis.collect;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 私人博物馆/收藏室的展示布局：展位 id → 收藏品 id（一个展位放一件）。
 * 展位本身（位置、尺寸、是否能放大型物品）由批5 的房子地图定义，这里只存“放了什么”。
 */
public class DisplayLayout {

    /** 存档用扁平结构 */
    public static class Placement {
        public String slotId;
        public String collectibleId;

        public Placement() {}

        public Placement(String slotId, String collectibleId) {
            this.slotId = slotId;
            this.collectibleId = collectibleId;
        }
    }

    private final Map<String, String> slots = new LinkedHashMap<>();

    /** 放置；同一件收藏品只能在一个展位上，旧位置自动清空。 */
    public void place(String slotId, String collectibleId) {
        if (slotId == null || collectibleId == null) return;
        slots.values().remove(collectibleId);
        slots.put(slotId, collectibleId);
    }

    public String remove(String slotId) {
        return slots.remove(slotId);
    }

    public String get(String slotId) {
        return slots.get(slotId);
    }

    public List<Placement> toPlacements() {
        List<Placement> out = new ArrayList<>();
        for (Map.Entry<String, String> e : slots.entrySet()) {
            out.add(new Placement(e.getKey(), e.getValue()));
        }
        return out;
    }

    public void clear() {
        slots.clear();
    }
}
