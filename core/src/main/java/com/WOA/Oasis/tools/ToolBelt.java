package com.WOA.Oasis.tools;

import java.util.EnumSet;
import java.util.Set;

/**
 * 已获得的道具 + 当前手持道具 + 头灯开关。道具不可堆叠、不可丢弃、永久拥有（取代旧农场版的 Bag/ItemStack）。
 * 未获得的道具不能被选中。头灯是戴在头上的：开关状态与当前手持哪件道具无关（拿着相机也照明）。
 */
public class ToolBelt {

    private final EnumSet<ToolType> owned = EnumSet.noneOf(ToolType.class);
    private ToolType selected;
    private boolean headlampOn;

    /** 获得道具（不改手持）。@return 是否是新获得（已有则 false） */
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

    public boolean isSelected(ToolType tool) {
        return tool != null && tool == selected;
    }

    public Set<ToolType> getOwned() {
        return EnumSet.copyOf(owned);   // EnumSet 重载，空集合也安全
    }

    public int getOwnedCount() {
        return owned.size();
    }

    /** 头灯是否亮着（没有头灯时恒为 false） */
    public boolean isHeadlampOn() {
        return headlampOn && has(ToolType.HEADLAMP);
    }

    /** 设置头灯开关；没有头灯时忽略。@return 设置后的状态 */
    public boolean setHeadlampOn(boolean on) {
        headlampOn = on && has(ToolType.HEADLAMP);
        return headlampOn;
    }

    public void clear() {
        owned.clear();
        selected = null;
        headlampOn = false;
    }
}
