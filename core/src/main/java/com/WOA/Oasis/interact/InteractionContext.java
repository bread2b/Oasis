package com.WOA.Oasis.interact;

import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.tools.ToolBelt;

/**
 * 交互动作能拿到的游戏状态（由 GameScreen 提供）。后续批次需要什么就往这里加，
 * 不用改 Interactable 的签名：批3 发放道具用 {@link #tools()}，批4 发放收藏品用 {@link #collection()}。
 */
public interface InteractionContext {
    /** 底部提示消息 */
    void message(String text);

    ToolBelt tools();

    CollectionState collection();

    /**
     * 获得一件收藏品（批3/4 的交互动作调用）：生成获取记录（当前游戏日/时间）、登记、飘字 + 提示。
     * @param method 获取方式；null 则用目录里的默认方式
     * @return 是否首次获得（已拥有/未知 id 返回 false，不改状态）
     */
    boolean acquire(String collectibleId, String locationId, String method);
}
