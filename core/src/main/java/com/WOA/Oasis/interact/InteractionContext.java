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
}
