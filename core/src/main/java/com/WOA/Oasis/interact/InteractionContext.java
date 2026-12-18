package com.WOA.Oasis.interact;

import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.island.Portal;
import com.WOA.Oasis.tools.ExplorationState;
import com.WOA.Oasis.tools.ToolBelt;
import com.WOA.Oasis.tools.ToolType;

/**
 * 交互动作能拿到的游戏状态（由 GameScreen 提供；headless 测试用假实现）。后续批次需要什么就往这里加，
 * 不用改 Interactable 的签名：批3 发放道具 {@link #grantTool}、场景切换 {@link #travel}、攀爬 {@link #climb}；
 * 批4 发放收藏品用 {@link #acquire}。
 */
public interface InteractionContext {
    /** 底部提示消息 */
    void message(String text);

    ToolBelt tools();

    CollectionState collection();

    ExplorationState exploration();

    /**
     * 获得一件收藏品（批3/4 的交互动作调用）：生成获取记录（当前游戏日/时间）、登记、飘字 + 提示。
     * @param method 获取方式；null 则用目录里的默认方式
     * @return 是否首次获得（已拥有/未知 id 返回 false，不改状态）
     */
    boolean acquire(String collectibleId, String locationId, String method);

    /**
     * 获得一件道具：登记、切到手持、飘字 + 提示 + 下一步线索。
     * @return 是否首次获得
     */
    boolean grantTool(ToolType tool);

    /** 经传送点去另一个场景（调用方已检查门控） */
    void travel(Portal portal);

    /** 沿悬崖锚点攀爬（up = 向上到崖顶，false = 下到崖脚）；调用方已检查有绳 */
    void climb(boolean up);
}
