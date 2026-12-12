package com.WOA.Oasis.Quest;

import com.WOA.Oasis.Balance;
import com.WOA.Oasis.Player;
import com.WOA.Oasis.Economy.CurrencyType;
import com.WOA.Oasis.Economy.DailyOrders;
import com.WOA.Oasis.Ui.FloatingTexts;

/**
 * 新手任务链 + 长期目标。
 * 任务链：砍树 → 种地 → 浇水 → 收获或卖货，依次推进，每步给金币奖励；全部完成后显示一段时间横幅再消失。
 * 长期目标：累计赚到的金币达到 Balance.LONG_GOALS 的各阶梯。
 * 进度（tutorialStep / chopHits / goalIndex）进存档。
 */
public class QuestManager {

    public enum Event { CHOP, PLANT, WATER, HARVEST, SELL }

    /** 与 Balance.TUTORIAL_REWARDS 等长 */
    private static final String[] TUTORIAL_TEXT = {
        "Chop a tree with the axe [Space]",
        "Plant a seed on farmland [Left Click]",
        "Water your crop [Q]",
        "Harvest a crop [E] or sell something [F]"
    };

    private int step = 0;        // 0..TUTORIAL_REWARDS.length；等于长度表示已完成
    private int chopHits = 0;    // 第 0 步的砍击进度
    private int goalIndex = 0;   // 0..LONG_GOALS.length；等于长度表示全部达成
    private float bannerTimer = 0f;

    private static int stepCount() { return Balance.TUTORIAL_REWARDS.length; }

    public boolean isTutorialDone() { return step >= stepCount(); }

    /** 每个逻辑帧调用：横幅计时 + 长期目标检查 */
    public void update(float delta, Player player, DailyOrders orders) {
        if (bannerTimer > 0f) bannerTimer -= delta;

        int earned = player.Getwallet().getTotalEarnedGold();
        while (goalIndex < Balance.LONG_GOALS.length && earned >= Balance.LONG_GOALS[goalIndex]) {
            orders.showMessage("Goal reached: earned " + Balance.LONG_GOALS[goalIndex] + " gold!");
            goalIndex++;
        }
    }

    /** 玩家做了某个动作；若正好是当前任务要求的，推进并发奖励 */
    public void onEvent(Event e, Player player, DailyOrders orders) {
        if (isTutorialDone()) return;

        boolean done;
        switch (step) {
            case 0 -> {
                if (e != Event.CHOP) return;
                chopHits++;
                done = chopHits >= Balance.TUTORIAL_CHOP_HITS;
            }
            case 1 -> done = e == Event.PLANT;
            case 2 -> done = e == Event.WATER;
            default -> done = e == Event.HARVEST || e == Event.SELL;
        }
        if (!done) return;

        int reward = Balance.TUTORIAL_REWARDS[step];
        step++;
        chopHits = 0;
        player.Getwallet().add(CurrencyType.GOLD, reward);
        FloatingTexts.getInstance().add(player.getX(), player.getY() + player.getHeight() + 22f,
                "Quest! +" + reward + "g", FloatingTexts.GOLD);

        if (isTutorialDone()) {
            bannerTimer = Balance.TUTORIAL_DONE_BANNER_SECONDS;
            orders.showMessage("Tutorial complete! +" + reward + " gold");
        } else {
            orders.showMessage("Quest done! +" + reward + "g. Next: " + TUTORIAL_TEXT[step]);
        }
    }

    /** HUD 任务行；任务链已完成且横幅过期则返回 null（不再显示） */
    public String tutorialText() {
        if (!isTutorialDone()) {
            String progress = step == 0 ? " (" + chopHits + "/" + Balance.TUTORIAL_CHOP_HITS + ")" : "";
            return "Quest " + (step + 1) + "/" + stepCount() + ": " + TUTORIAL_TEXT[step] + progress
                    + "  [+" + Balance.TUTORIAL_REWARDS[step] + "g]";
        }
        return bannerTimer > 0f ? "All starter quests complete! Well done." : null;
    }

    /** HUD 长期目标行 */
    public String goalText(Player player) {
        if (goalIndex >= Balance.LONG_GOALS.length) return "Goals: all complete!";
        int target = Balance.LONG_GOALS[goalIndex];
        int earned = Math.min(target, player.Getwallet().getTotalEarnedGold());
        return "Goal " + (goalIndex + 1) + "/" + Balance.LONG_GOALS.length
                + ": Earn " + target + " gold (" + earned + "/" + target + ")";
    }

    // ===== 存档 =====
    public int getStep() { return step; }
    public int getChopHits() { return chopHits; }
    public int getGoalIndex() { return goalIndex; }

    public void restore(int step, int chopHits, int goalIndex) {
        this.step = Math.max(0, Math.min(step, stepCount()));
        this.chopHits = Math.max(0, chopHits);
        this.goalIndex = Math.max(0, Math.min(goalIndex, Balance.LONG_GOALS.length));
        this.bannerTimer = 0f;
    }
}
