package com.WOA.Oasis.tools;

import java.util.EnumSet;
import java.util.Set;

/**
 * 已获得的道具 + 当前手持道具。道具不可堆叠、不可丢弃、永久拥有（取代旧农场版的 Bag/ItemStack）。
 * 未获得的道具不能被选中。
 */
public class ToolBelt {

    private final EnumSet<ToolType> owned = EnumSet.noneOf(ToolType.class);
    private ToolType selected;

    /** @return 是否是新获得（已有则 false） */
    public boolean grant(ToolType tool) {
        if (tool == null) return false;
        boolean isNew = owned.add(tool);
        if (isNew && selected == null) selected = tool;
        return isNew;
    }

    public boolean has(ToolType tool) {
        return tool != null && owned.contains(tool);
    }

    /**
     * 按热键选择道具。
     * @return 选中成功返回 true；该道具尚未获得返回 false（选择不变）
     */
    public boolean select(ToolType tool) {
        if (!has(tool)) return false;
        selected = tool;
        return true;
    }

    /** 当前手持道具，可能为 null（还没有任何道具） */
    public ToolType getSelected() {
        return selected;
    }

    public Set<ToolType> getOwned() {
        return EnumSet.copyOf(owned);   // EnumSet 重载，空集合也安全
    }

    public void clear() {
        owned.clear();
        selected = null;
    }
}
