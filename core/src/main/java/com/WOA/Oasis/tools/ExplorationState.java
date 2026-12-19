package com.WOA.Oasis.tools;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 探索进度（批3，进存档）：已挖开的埋藏点 id、世界旗标（如绳子已固定在锚点上）。
 * 旗标是开放的字符串集合，批4/5 可直接加新旗标，不用改存档格式。
 */
public class ExplorationState {

    /** 绳子已固定在悬崖锚点上（第一次攀爬后，锚点上画出绳子） */
    public static final String FLAG_ROPE_FIXED = "rope_fixed";
    /** 宝库门已经用 3 张线索照片打开过（批4：门画成敞开，提示变成“进入宝库”） */
    public static final String FLAG_VAULT_OPEN = "vault_open";

    private final Set<String> dug = new LinkedHashSet<>();
    private final Set<String> flags = new LinkedHashSet<>();

    /** @return 是否是第一次挖开 */
    public boolean markDug(String siteId) {
        return siteId != null && dug.add(siteId);
    }

    public boolean isDug(String siteId) {
        return dug.contains(siteId);
    }

    public Set<String> getDug() {
        return Collections.unmodifiableSet(dug);
    }

    /** @return 是否是新设置的旗标 */
    public boolean setFlag(String flag) {
        return flag != null && flags.add(flag);
    }

    public boolean hasFlag(String flag) {
        return flags.contains(flag);
    }

    public Set<String> getFlags() {
        return Collections.unmodifiableSet(flags);
    }

    public void clear() {
        dug.clear();
        flags.clear();
    }
}
