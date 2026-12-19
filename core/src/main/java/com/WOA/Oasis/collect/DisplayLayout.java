package com.WOA.Oasis.collect;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * 私人博物馆/收藏室的展示布局：展位 id → 收藏品 id（一个展位放一件，一件只占一个展位）。
 * 展位目录见 {@link DisplaySlots}。所有放置都经 {@link #tryPlace} 校验：展位存在、收藏品存在且已拥有、
 * 类型匹配（大件只能上地台）、展位空着、这件没有摆在别处。读档也走同一条校验。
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

    /** 放置结果 */
    public enum Result {
        OK("Placed"),
        UNKNOWN_SLOT("No such display spot"),
        UNKNOWN_ITEM("Unknown item"),
        NOT_OWNED("You don't own that yet"),
        TYPE_MISMATCH("That doesn't fit this spot"),
        SLOT_OCCUPIED("This spot is already taken"),
        ALREADY_DISPLAYED("That piece is already on display elsewhere");

        public final String text;

        Result(String text) {
            this.text = text;
        }
    }

    private final Map<String, String> slots = new LinkedHashMap<>();

    /**
     * 放置一件收藏品。任何一项校验不过都不改状态。
     * @param owned 判断是否已拥有（CollectionState::isOwned）
     */
    public Result tryPlace(String slotId, String collectibleId, Predicate<String> owned) {
        DisplaySlot slot = DisplaySlots.get(slotId);
        if (slot == null) return Result.UNKNOWN_SLOT;
        CollectibleDef def = CollectibleCatalog.get(collectibleId);
        if (def == null) return Result.UNKNOWN_ITEM;
        if (!owned.test(collectibleId)) return Result.NOT_OWNED;
        if (!slot.accepts(def)) return Result.TYPE_MISMATCH;
        if (slots.containsKey(slotId)) return Result.SLOT_OCCUPIED;
        if (slots.containsValue(collectibleId)) return Result.ALREADY_DISPLAYED;
        slots.put(slotId, collectibleId);
        return Result.OK;
    }

    /** 取下；返回被取下的收藏品 id，展位本来就空返回 null。 */
    public String remove(String slotId) {
        return slots.remove(slotId);
    }

    public String get(String slotId) {
        return slots.get(slotId);
    }

    public boolean isDisplayed(String collectibleId) {
        return slots.containsValue(collectibleId);
    }

    /** 这件摆在哪个展位；没摆返回 null */
    public String slotOf(String collectibleId) {
        for (Map.Entry<String, String> e : slots.entrySet()) {
            if (e.getValue().equals(collectibleId)) return e.getKey();
        }
        return null;
    }

    /** 已展示件数 */
    public int count() {
        return slots.size();
    }

    public int count(DisplaySlot.Type type) {
        int n = 0;
        for (String slotId : slots.keySet()) {
            DisplaySlot s = DisplaySlots.get(slotId);
            if (s != null && s.type == type) n++;
        }
        return n;
    }

    /** 展示完成度百分比：已展示 / 收藏品总数（30），向下取整，30/30 才是 100 */
    public int getPercent() {
        return slots.size() * 100 / CollectibleCatalog.size();
    }

    public boolean isComplete() {
        return slots.size() >= CollectibleCatalog.size();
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
