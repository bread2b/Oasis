package com.WOA.Oasis.interact;

import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * 可交互点：位置（世界像素中心）、触发半径、提示文字、触发动作。
 * 玩家脚底中心进入半径后，HUD 在头顶显示 "E: " + prompt，按 E 执行 action。
 *
 * 可扩展：
 * - prompt 是 Supplier，可随状态变化（例如拿到道具后换提示）；
 * - action / enabled 可在运行时替换（批4 在已有交互点上挂“拾取收藏品”）；
 * - id 稳定，用于存档与按 id 查找（{@link InteractionSystem#byId}）。
 */
public final class Interactable {

    /** 触发动作 */
    @FunctionalInterface
    public interface Action {
        void run(InteractionContext ctx);
    }

    public final String id;
    public final float x, y, radius;
    private Supplier<String> prompt;
    private Action action;
    private boolean enabled = true;
    /** 额外的启用条件（随游戏状态变化，例如“有头灯才看得见暗舱宝箱”）；null = 无条件 */
    private BooleanSupplier enabledWhen;

    public Interactable(String id, float x, float y, float radius, String prompt, Action action) {
        this(id, x, y, radius, () -> prompt, action);
    }

    public Interactable(String id, float x, float y, float radius, Supplier<String> prompt, Action action) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.radius = radius;
        this.prompt = prompt;
        this.action = action;
    }

    public String getPrompt() { return prompt.get(); }
    public Interactable setPrompt(Supplier<String> prompt) { this.prompt = prompt; return this; }
    public Interactable setAction(Action action) { this.action = action; return this; }
    public boolean isEnabled() { return enabled && (enabledWhen == null || enabledWhen.getAsBoolean()); }
    public Interactable setEnabled(boolean enabled) { this.enabled = enabled; return this; }
    public Interactable setEnabledWhen(BooleanSupplier condition) { this.enabledWhen = condition; return this; }

    public boolean contains(float px, float py) {
        float dx = px - x, dy = py - y;
        return dx * dx + dy * dy <= radius * radius;
    }

    public float distanceSq(float px, float py) {
        float dx = px - x, dy = py - y;
        return dx * dx + dy * dy;
    }

    public void trigger(InteractionContext ctx) {
        if (isEnabled() && action != null) action.run(ctx);
    }
}
