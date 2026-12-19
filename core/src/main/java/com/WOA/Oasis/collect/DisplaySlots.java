package com.WOA.Oasis.collect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 收藏室（房子内景，{@code AreaId.HOUSE}）的展位目录（批5）：32 个展位 = 14 墙面 + 12 小件展台 + 6 大件地台，
 * 足够摆 30 件（非大件 25 件 ≤ 26 个小/墙位，大件 5 件 ≤ 6 个地台）。
 * 房间地图（InteriorLayouts.HOUSE）按这份目录生成：展台/地台占地是实心格，墙面展位在北墙上。
 *
 * 房间 32x17 格；y 向上：北墙 y=15..16（墙面展位在 y=15，玩家站在 y=14 面向它），
 * 展台两排 y=11 / y=8，地台 y=4..5（2x2），入口在南侧 (15,2)。
 */
public final class DisplaySlots {

    public static final int ROOM_W = 32, ROOM_H = 17;
    public static final int ENTRY_X = 15, ENTRY_Y = 2;

    private static final List<DisplaySlot> ALL;
    private static final Map<String, DisplaySlot> BY_ID = new LinkedHashMap<>();

    static {
        List<DisplaySlot> l = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            l.add(new DisplaySlot("wall_" + (i + 1), DisplaySlot.Type.WALL, 2 + 2 * i, 15, 1, 1));
        }
        int[] xs = {4, 9, 14, 19, 24, 28};
        int n = 1;
        for (int y : new int[] {11, 8}) {
            for (int x : xs) l.add(new DisplaySlot("stand_" + n++, DisplaySlot.Type.SMALL, x, y, 1, 1));
        }
        for (int i = 0; i < 6; i++) {
            l.add(new DisplaySlot("plinth_" + (i + 1), DisplaySlot.Type.LARGE, 2 + 5 * i, 4, 2, 2));
        }
        ALL = Collections.unmodifiableList(l);
        for (DisplaySlot s : ALL) BY_ID.put(s.id, s);
    }

    private DisplaySlots() {}

    public static List<DisplaySlot> all() {
        return ALL;
    }

    public static DisplaySlot get(String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static int size() {
        return ALL.size();
    }

    public static int count(DisplaySlot.Type type) {
        int n = 0;
        for (DisplaySlot s : ALL) if (s.type == type) n++;
        return n;
    }
}
