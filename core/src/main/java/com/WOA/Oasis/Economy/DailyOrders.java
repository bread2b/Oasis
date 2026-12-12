package com.WOA.Oasis.Economy;

import com.badlogic.gdx.math.MathUtils;

import com.WOA.Oasis.Balance;
import com.WOA.Oasis.Player;
import com.WOA.Oasis.Inventory.Bag;
import com.WOA.Oasis.Inventory.Item;
import com.WOA.Oasis.Inventory.ItemStack;
import com.WOA.Oasis.Ui.FloatingTexts;

/**
 * 天数计时 + 每日收购订单 + 卖货。
 */
public class DailyOrders {

    private int day = 1;
    private float dayTimer = 0f;
    private final Market market = new Market();

    private Item orderItem;
    private int orderAmount;
    private int orderUnitPrice;

    private String message = "";
    private float messageTimer = 0f;

    public DailyOrders() {
        newOrder();
    }

    public void update(float delta) {
        dayTimer += delta;   // 不在此处跨天；由 GameScreen 检测 isDayOver() 后统一走 endDay()
        if (messageTimer > 0f) messageTimer -= delta;
    }

    public boolean isDayOver() {
        return dayTimer >= Balance.DAY_LENGTH_SECONDS;
    }

    /** 跨天时的经济部分：天数+1、计时归零、刷新价格与订单（未完成订单作废） */
    public void startNewDay() {
        dayTimer = 0f;
        day++;
        market.rollDaily();
        newOrder();
    }

    private void newOrder() {
        orderItem = Balance.ORDER_ITEMS[MathUtils.random(Balance.ORDER_ITEMS.length - 1)];
        orderAmount = MathUtils.random(Balance.ORDER_MIN_AMOUNT, Balance.ORDER_MAX_AMOUNT);
        orderUnitPrice = market.sellPrice(orderItem) * Balance.ORDER_PRICE_MULTIPLIER;   // 基于当天价
    }

    /** 卖掉当前选中格的整组物品（避免误卖订单所需物品） */
    public void sellSelected(Player player) {
        ItemStack s = player.Getbag().getSelected();
        if (s == null || s.Isempty()) {
            showMessage("Nothing selected to sell");
            return;
        }
        int price = market.sellPrice(s.Item);
        if (price <= 0) {
            showMessage(s.Item.Id + " cannot be sold");
            return;
        }
        int total = price * s.Amount;
        s.Clear();
        player.Getwallet().add(CurrencyType.GOLD, total);
        showMessage("Sold for " + total + " gold");
        FloatingTexts.getInstance().add(player.getX(), player.getY() + player.getHeight() + 6f,
                "+" + total + "g", FloatingTexts.GOLD);
    }

    /** 用金币买 1 个种子 */
    public void buySeed(Player player, Item seed) {
        int price = Balance.buyPrice(seed);
        if (price <= 0) return;
        Bag bag = player.Getbag();
        if (!bag.CanAdd(seed, 1)) {
            showMessage("Bag full");
            return;
        }
        if (!player.Getwallet().spend(CurrencyType.GOLD, price)) {
            showMessage("Need " + price + " gold");
            return;
        }
        bag.Additem(seed, 1);
        showMessage("Bought " + seed.Id + " -" + price + " gold");
        FloatingTexts.getInstance().add(player.getX(), player.getY() + player.getHeight() + 6f,
                "-" + price + "g", FloatingTexts.COST);
    }

    /** 交付当前订单 */
    public void deliver(Player player) {
        Bag bag = player.Getbag();
        if (!bag.Remove(orderItem, orderAmount)) {
            showMessage("Order not complete: need " + orderAmount + " " + orderItem.Id);
            return;
        }
        int reward = orderAmount * orderUnitPrice;
        player.Getwallet().add(CurrencyType.GOLD, reward);
        showMessage("Order delivered! +" + reward + " gold");
        FloatingTexts.getInstance().add(player.getX(), player.getY() + player.getHeight() + 6f,
                "+" + reward + "g", FloatingTexts.GOLD);
        newOrder();
    }

    public void showMessage(String msg) {
        message = msg;
        messageTimer = 3f;
    }

    public Market getMarket() { return market; }
    /** 当天进度 0~1（0 = 清晨，1 = 夜晚结束） */
    public float getDayProgress() {
        return Math.min(1f, dayTimer / Balance.DAY_LENGTH_SECONDS);
    }
    public int getDay() { return day; }
    public int getSecondsLeftInDay() {
        return Math.max(0, (int) Math.ceil(Balance.DAY_LENGTH_SECONDS - dayTimer));
    }
    public Item getOrderItem() { return orderItem; }
    public int getOrderAmount() { return orderAmount; }
    public int getOrderUnitPrice() { return orderUnitPrice; }
    public String getMessage() { return messageTimer > 0f ? message : ""; }
}
