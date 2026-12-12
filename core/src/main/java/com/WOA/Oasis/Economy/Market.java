package com.WOA.Oasis.Economy;

import java.util.HashMap;
import java.util.Map;

import com.badlogic.gdx.math.MathUtils;

import com.WOA.Oasis.Balance;
import com.WOA.Oasis.Inventory.Item;

/**
 * 当天的出售价：基础价 * 每日随机倍数（幅度见 Balance.PRICE_FLUCTUATION）。
 * 每天跨天时由 rollDaily() 重新抽取。
 */
public class Market {

    private final Map<Item, Float> multipliers = new HashMap<>();

    public Market() {
        rollDaily();
    }

    public void rollDaily() {
        multipliers.clear();
        for (Item item : Balance.ORDER_ITEMS) {
            multipliers.put(item, 1f + MathUtils.random(-Balance.PRICE_FLUCTUATION, Balance.PRICE_FLUCTUATION));
        }
        multipliers.put(com.WOA.Oasis.Inventory.ItemRegistry.Wood,
                1f + MathUtils.random(-Balance.PRICE_FLUCTUATION, Balance.PRICE_FLUCTUATION));
    }

    /** 当天出售单价；0 = 不可出售 */
    public int sellPrice(Item item) {
        int base = Balance.sellPrice(item);
        if (base <= 0) return 0;
        Float m = multipliers.get(item);
        return Math.max(1, Math.round(base * (m == null ? 1f : m)));
    }

    /** 当天倍数表（存档用） */
    public Map<Item, Float> getMultipliers() { return multipliers; }

    /** 读档还原某物品的当天倍数 */
    public void setMultiplier(Item item, float m) { multipliers.put(item, m); }

    /** 当天价相对基础价：1 = 涨，-1 = 跌，0 = 持平 */
    public int trend(Item item) {
        return Integer.signum(sellPrice(item) - Balance.sellPrice(item));
    }
}
