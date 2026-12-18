package com.WOA.Oasis.interact;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** 交互点集合：找玩家附近最近的可用交互点，按 E 触发。 */
public class InteractionSystem {

    private final List<Interactable> all = new ArrayList<>();

    public Interactable add(Interactable i) {
        all.add(i);
        return i;
    }

    public List<Interactable> getAll() {
        return Collections.unmodifiableList(all);
    }

    public Interactable byId(String id) {
        for (Interactable i : all) if (i.id.equals(id)) return i;
        return null;
    }

    /** 以 (px,py)（玩家脚底中心）为准，返回范围内最近的已启用交互点，没有则 null。 */
    public Interactable nearest(float px, float py) {
        Interactable best = null;
        float bestD = Float.MAX_VALUE;
        for (Interactable i : all) {
            if (!i.isEnabled() || !i.contains(px, py)) continue;
            float d = i.distanceSq(px, py);
            if (d < bestD) {
                bestD = d;
                best = i;
            }
        }
        return best;
    }
}
