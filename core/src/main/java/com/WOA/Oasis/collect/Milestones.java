package com.WOA.Oasis.collect;

import java.util.ArrayList;
import java.util.List;

/**
 * 获取里程碑（批4）：刚获得一件收藏品后，是否因此集齐了它的地点 / 类别 / 全部 30 件。
 * 纯逻辑，GameScreen 把结果显示成大字横幅；headless 测试直接调用。
 */
public final class Milestones {

    public enum Type { LOCATION, HIDDEN_LOCATION, CATEGORY, COMPLETE }

    public static final class Milestone {
        public final Type type;
        public final String title;
        public final String subtitle;

        Milestone(Type type, String title, String subtitle) {
            this.type = type;
            this.title = title;
            this.subtitle = subtitle;
        }

        @Override
        public String toString() { return type + ": " + title + " / " + subtitle; }
    }

    private Milestones() {}

    /**
     * 刚获得 collectibleId 之后调用（collection 已包含它）。只有一件的地点不算“集齐地点”（避免每件都弹）。
     * 顺序：地点 → 类别 → 全部。
     */
    public static List<Milestone> after(CollectionState collection, String collectibleId) {
        List<Milestone> out = new ArrayList<>();
        CollectibleDef d = CollectibleCatalog.get(collectibleId);
        if (d == null || !collection.isOwned(collectibleId)) return out;

        CollectLocation loc = d.location;
        int locTotal = collection.getTotalCount(loc);
        if (locTotal > 1 && collection.isLocationComplete(loc)) {
            boolean hidden = loc.isHiddenSpot();
            out.add(new Milestone(hidden ? Type.HIDDEN_LOCATION : Type.LOCATION,
                    hidden ? "HIDDEN LOCATION CLEARED" : "LOCATION CLEARED",
                    loc.label + "  " + locTotal + "/" + locTotal + (hidden ? "  - every secret found here" : "")));
        }
        if (collection.isCategoryComplete(d.category)) {
            int n = collection.getTotalCount(d.category);
            out.add(new Milestone(Type.CATEGORY, "CATEGORY COMPLETE",
                    d.category.displayName + "  " + n + "/" + n));
        }
        if (collection.isComplete()) {
            int n = collection.getTotalCount();
            out.add(new Milestone(Type.COMPLETE, "COLLECTION COMPLETE  " + n + "/" + n,
                    "Every treasure on the island is yours. Congratulations, collector!"));
        }
        return out;
    }
}
