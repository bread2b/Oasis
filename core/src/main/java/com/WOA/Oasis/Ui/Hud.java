package com.WOA.Oasis.Ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.WOA.Oasis.Balance;
import com.WOA.Oasis.Inventory.Item;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.WOA.Oasis.Player;
import com.WOA.Oasis.Economy.CurrencyType;
import com.WOA.Oasis.Economy.DailyOrders;
import com.WOA.Oasis.Inventory.Bag;
import com.WOA.Oasis.Inventory.ItemRegistry;
import com.WOA.Oasis.Inventory.ItemStack;
import com.WOA.Oasis.Quest.QuestManager;
import com.badlogic.gdx.Gdx;

public class Hud {

    private OrthographicCamera camera;

    private Texture toolbarTex;
    private Texture selectTex;
    
    private Texture bagTex;
    private boolean bagVisible = false;

    private BitmapFont countFont;
    private final GlyphLayout layout = new GlyphLayout();

    private int screenWidth;
    private int screenHeight;

    private Texture goldIcon;
    private Texture pixel;

    // ===== Health UI =====
    private Texture heartFull;
    private Texture heartHalf;
    private Texture heartEmpty;



    // =========================
    // UI 全局参数
    // =========================
    private static final float UI_SCALE = 2.0f;
    private static final float COUNT_PAD_PX = 2.0f;

    // === Drag & Drop ===
    private ItemStack draggingStack = null;
    private int dragFromIndex = -1;
    private boolean isDragging = false;
    private float mouseX, mouseY;


    // =========================
    // Toolbar 布局数据（已校准）
    // =========================
    private final ToolbarLayout toolbarLayout = new ToolbarLayout(
            322, 42,   // toolbar.png 尺寸
            1, 0,      // innerX, innerY（Y 不再用，仅占位）
            311, 38,   // innerWidth, innerHeight（39px slot）
            8,         // slot 数量
            40,        // slot 步进
            32         // item 尺寸
    );

    private final ToolbarLayout bagLayout = new ToolbarLayout(
        402, 102,     // 背包整体尺寸
        2, 5,        // innerX / innerY（和 toolbar 一样）
        391, 80,     // 内部区域
        10,          // 20 格
        40,          // slot 间距
        32           // 物品尺寸
    );

    public Hud(int screenWidth, int screenHeight) {
        this.screenWidth = screenWidth;
        this.screenHeight = screenHeight;

        camera = new OrthographicCamera();
        camera.setToOrtho(false, screenWidth, screenHeight);

        countFont = new BitmapFont();
        countFont.getData().setScale(1.1f);

        toolbarTex = new Texture("ui/toolbar.png");
        selectTex  = new Texture("ui/slot_select.png");
        bagTex = new Texture("ui/bagbar.png");
        goldIcon = new Texture("items/goldcoin.png");
        heartFull = new Texture("ui/heart_full.png");
        heartHalf = new Texture("ui/heart_half.png");
        heartEmpty = new Texture("ui/heart_empty.png");

        // 1x1 白色纹理：画体力条与昼夜色调（运行时生成，无新美术）
        Pixmap pm = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        pm.setColor(Color.WHITE);
        pm.fill();
        pixel = new Texture(pm);
        pm.dispose();

        // ⭐ 像素风必须：禁用线性采样
        toolbarTex.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        selectTex.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        bagTex.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        goldIcon.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        heartFull.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        heartHalf.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        heartEmpty.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
    }

    // =====================================================
    // Render
    // =====================================================
    public void render(SpriteBatch batch, Player player, DailyOrders orders, QuestManager quests) {

        batch.setProjectionMatrix(camera.combined);
        batch.begin();

        drawDayNightOverlay(batch, orders);   // 先画色调，HUD 画在其上不被染色

        float toolbarW = toolbarTex.getWidth()  * UI_SCALE;
        float toolbarH = toolbarTex.getHeight() * UI_SCALE;

        // ⭐ 像素对齐
        float toolbarX = snap((screenWidth - toolbarW) / 2f);
        float toolbarY = snap(8f);

        batch.draw(toolbarTex, toolbarX, toolbarY, toolbarW, toolbarH);

        drawHotbar(batch, player, toolbarX, toolbarY);
        if (bagVisible) {
            drawBag(batch, player);
        }
        drawCurrency(batch, player);
        drawHealthBar(batch, player);
        drawEnergyBar(batch, player);
        drawDebugInfo(batch, player);
        drawOrders(batch, player, orders);
        drawQuests(batch, player, quests);
        drawItemInfo(batch, player, orders);


        if (isDragging && draggingStack != null && draggingStack.Item != null) {
    float size = toolbarLayout.slotSize * UI_SCALE;
    batch.draw(
        draggingStack.Item.Icon,
        mouseX - size / 2f,
        mouseY - size / 2f,
        size,
        size
    );
}

        batch.end();
    }

    // =====================================================
    // Hotbar（最终稳定版）
    // =====================================================
    private void drawHotbar(SpriteBatch batch, Player player,
                            float toolbarX, float toolbarY) {

        if (player == null) return;
        Bag bag = player.Getbag();
        if (bag == null) return;

        float scale = UI_SCALE;

        // ===== 内部 slot 区域 =====
        float innerX = snap(toolbarX + toolbarLayout.innerX * scale);

        // ⭐ 关键：Y 方向用“垂直居中”，不信 innerY
        float innerY = snap(
                toolbarY
                + (toolbarTex.getHeight() - toolbarLayout.innerHeight)
                / 2f * scale
        );

        float step       = toolbarLayout.slotStep * scale;
        float slotHeight = toolbarLayout.innerHeight * scale;
        float slotSize   = toolbarLayout.slotSize * scale;

        float itemOffset =
                (toolbarLayout.slotStep - toolbarLayout.slotSize) / 2f * scale;

        float cursorSize = selectTex.getWidth() * scale;
        float countPad   = COUNT_PAD_PX * scale;

        for (int i = 0; i < toolbarLayout.slotCount; i++) {

            float slotX = snap(innerX + i * step);
            float slotY = innerY;

            float itemX = snap(slotX + itemOffset);
            float itemY = snap(slotY + (slotHeight - slotSize) / 2f);

            // ===== 光标（像素对齐）=====
            if (i == bag.getSelectedHotbarIndex()) {
                float cx = snap(slotX + (step - cursorSize) / 2f);
                float cy = snap(slotY + (slotHeight - cursorSize) / 2f);
                batch.draw(selectTex, cx, cy, cursorSize, cursorSize);
            }

            // ===== item =====
            ItemStack stack = bag.get(i);
            if (stack == null || stack.Isempty()) continue;
            if (stack.Item == null || stack.Item.Icon == null) continue;

            batch.draw(stack.Item.Icon, itemX, itemY, slotSize, slotSize);

            // ===== 数量 =====
            if (stack.Amount > 1) {
                String txt = String.valueOf(stack.Amount);
                layout.setText(countFont, txt);

                float textX = snap(itemX + slotSize - countPad - layout.width);
                float textY = snap(itemY + countPad + layout.height);

                countFont.draw(batch, layout, textX, textY);
            }
        }
    }

    private void drawBag(SpriteBatch batch, Player player) {

        if (player == null) return;
        Bag bag = player.Getbag();
        if (bag == null) return;
            float scale = UI_SCALE;
        float bagW = bagTex.getWidth() * scale;
        float bagH = bagTex.getHeight() * scale;

        // 居中
        float bagX = snap((screenWidth - bagW) / 2f);
        float bagY = snap((screenHeight - bagH) / 2f);

        batch.draw(bagTex, bagX, bagY, bagW, bagH);
        // ===== 内部区域 =====
        int cols = 10;
        int rows = 2;

        float innerX = snap(bagX + bagLayout.innerX * scale);

        float step = bagLayout.slotStep * scale;

        float slotSize = bagLayout.slotSize * scale;
        float slotHeight = slotSize;

        float innerY = snap(bagY + bagLayout.innerY * scale);

        float itemOffset =
                (bagLayout.slotStep - bagLayout.slotSize) / 2f * scale;
        
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {

                int index = row * cols + col;

                float slotX = snap(innerX + col * step);
                float slotY = snap(innerY + (rows - 1 - row) * step);

                float itemX = snap(slotX + itemOffset);
                float itemY = snap(slotY + (slotHeight - slotSize) / 2f);

                ItemStack stack = bag.get(index);
                if (stack == null || stack.Isempty()) continue;
                if (stack.Item == null || stack.Item.Icon == null) continue;

                batch.draw(stack.Item.Icon, itemX, itemY, slotSize, slotSize);

                if (stack.Amount > 1) {
                    String txt = String.valueOf(stack.Amount);
                    layout.setText(countFont, txt);

                    float textX = snap(itemX + slotSize - COUNT_PAD_PX * scale - layout.width);
                    float textY = snap(itemY + COUNT_PAD_PX * scale + layout.height);

                    countFont.draw(batch, layout, textX, textY);
                }
            }
        }
    }


    private void drawCurrency(SpriteBatch batch, Player player) {
        if (player == null) return;

        int gold = player.Getwallet().get(CurrencyType.GOLD);

        float scale = UI_SCALE;
        
        float iconSize = 16f * scale;
        // 左上角位置
        float x = snap(screenWidth - iconSize - 10f * scale - 40f * scale);
        float y = snap(screenHeight - 10f * scale);

        // 画金币图标
        batch.draw(goldIcon, x, y - iconSize, iconSize, iconSize);

        // 画数量
        String text = String.valueOf(gold);
        layout.setText(countFont, text);

        float textX = x + iconSize + 4 * scale;
        float textY = y - iconSize / 2f + layout.height / 2f;

        countFont.draw(batch, layout, textX, textY);
    }

    /** 左上角（体力条下方）：新手任务 + 长期目标 */
    private void drawQuests(SpriteBatch batch, Player player, QuestManager quests) {
        if (quests == null) return;
        float x = snap(10f * UI_SCALE);
        float y = snap(screenHeight - 50f * UI_SCALE);
        float line = 12f * UI_SCALE;

        String tut = quests.tutorialText();
        if (tut != null) {
            countFont.setColor(1f, 0.92f, 0.45f, 1f);
            layout.setText(countFont, tut);
            countFont.draw(batch, layout, x, y);
            y -= line;
        }
        countFont.setColor(0.6f, 0.9f, 1f, 1f);
        layout.setText(countFont, quests.goalText(player));
        countFont.draw(batch, layout, x, y);
        countFont.setColor(Color.WHITE);
    }

    /**
     * 物品说明：鼠标悬停在背包 / 快捷栏格子上时显示该物品（跟随鼠标）；
     * 否则显示当前选中物品（固定在快捷栏上方）。内容：名称、用途、当天售价。
     */
    private void drawItemInfo(SpriteBatch batch, Player player, DailyOrders orders) {
        Bag bag = player.Getbag();
        float mx = Gdx.input.getX();
        float my = screenHeight - Gdx.input.getY();

        ItemStack stack = null;
        boolean hover = false;
        if (!isDragging) {
            int slot = getBagSlotAt(mx, my);
            if (slot == -1) slot = getToolbarSlotAt(mx, my);
            if (slot != -1) {
                ItemStack s = bag.get(slot);
                if (s != null && !s.Isempty()) { stack = s; hover = true; }
            }
        }
        if (stack == null) {
            stack = bag.getSelected();
            if (stack == null || stack.Isempty()) return;
        }

        Item it = stack.Item;
        java.util.List<String> lines = new java.util.ArrayList<>();
        lines.add(ItemRegistry.displayName(it) + (stack.Amount > 1 ? "  x" + stack.Amount : ""));
        String desc = ItemRegistry.description(it);
        if (!desc.isEmpty()) lines.add(desc);
        int eat = Balance.fruitEnergy(it);
        if (eat > 0) lines.add("Eat [C]: +" + eat + " energy");
        int now = orders.getMarket().sellPrice(it);
        if (now > 0) {
            int base = Balance.sellPrice(it);
            lines.add("Sells for " + now + "g today (base " + base + "g)"
                + (stack.Amount > 1 ? ", stack = " + (now * stack.Amount) + "g" : ""));
        } else {
            lines.add("Cannot be sold");
        }
        int buy = Balance.buyPrice(it);
        if (buy > 0) lines.add("Buy price: " + buy + "g [Z/X]");

        float pad = 6f;
        float lineH = countFont.getLineHeight();
        float w = 0f;
        for (String s : lines) {
            layout.setText(countFont, s);
            w = Math.max(w, layout.width);
        }
        w += pad * 2f;
        float h = lines.size() * lineH + pad * 2f;

        float left, top;
        if (hover) {
            left = Math.min(mx + 16f, screenWidth - w - 4f);
            top = Math.max(my - 16f, h + 4f);
        } else {
            left = snap((screenWidth - w) / 2f);
            top = snap(8f + toolbarTex.getHeight() * UI_SCALE + 8f + h);
        }

        batch.setColor(0f, 0f, 0f, 0.75f);
        batch.draw(pixel, left, top - h, w, h);
        batch.setColor(Color.WHITE);
        for (int i = 0; i < lines.size(); i++) {
            countFont.setColor(i == 0 ? Color.YELLOW : Color.WHITE);
            layout.setText(countFont, lines.get(i));
            countFont.draw(batch, layout, left + pad, top - pad - i * lineH);
        }
        countFont.setColor(Color.WHITE);
    }

    /** 右上角（金币下方）：天数、订单、提示消息 */
    private void drawOrders(SpriteBatch batch, Player player, DailyOrders orders) {
        if (orders == null) return;

        float scale = UI_SCALE;
        float x = snap(screenWidth - 230f * scale);
        float y = snap(screenHeight - 40f * scale);
        float line = 14f * scale;

        String[] lines = {
            "Day " + orders.getDay() + " " + phaseName(orders.getDayProgress())
                + "  (" + orders.getSecondsLeftInDay() + "s left)",
            "Order: " + orders.getOrderAmount() + " x " + ItemRegistry.displayName(orders.getOrderItem())
                + " @ " + orders.getOrderUnitPrice() + "g  ["
                + player.Getbag().Count(orders.getOrderItem()) + "/" + orders.getOrderAmount() + "]",
            "F sell | R deliver | Z/X buy seed | Q water | C eat | N sleep",
            "T drop (Shift=stack) | O sort bag | F5 save | F10 x2 new game",
            orders.getMessage()
        };
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].isEmpty()) continue;
            layout.setText(countFont, lines[i]);
            countFont.draw(batch, layout, x, y - i * line);
        }

        // 今日价格：^ 高于基础价（绿），v 低于基础价（红）
        int row = lines.length;
        layout.setText(countFont, "Today's prices:");
        countFont.draw(batch, layout, x, y - row++ * line);
        for (Item item : Balance.PRICE_BOARD_ITEMS) {
            int base = Balance.sellPrice(item);
            int now = orders.getMarket().sellPrice(item);
            int trend = orders.getMarket().trend(item);
            int pct = Math.round((now - base) * 100f / base);
            String t = ItemRegistry.displayName(item) + " " + now + "g (" + (pct >= 0 ? "+" : "") + pct + "%) "
                + (trend > 0 ? "^" : trend < 0 ? "v" : "-");
            countFont.setColor(trend > 0 ? Color.GREEN : trend < 0 ? Color.SALMON : Color.WHITE);
            layout.setText(countFont, t);
            countFont.draw(batch, layout, x, y - row++ * line);
        }
        countFont.setColor(Color.WHITE);
    }

    private static String phaseName(float p) {
        if (p < Balance.DAWN_END) return "Dawn";
        if (p < Balance.DAY_END) return "Day";
        if (p < Balance.DUSK_END) return "Dusk";
        return "Night";
    }

    // ===== 昼夜色调：关键帧 {进度, r, g, b, a}，相邻关键帧线性插值 =====
    private static final float[][] TINT_KEYS = {
        {0f,                                   0.20f, 0.25f, 0.50f, 0.40f},  // 清晨：蓝灰渐亮
        {Balance.DAWN_END,                     1.00f, 0.85f, 0.60f, 0.00f},  // 白天：无色调
        {Balance.DAY_END,                      1.00f, 0.85f, 0.60f, 0.00f},
        {(Balance.DAY_END + Balance.DUSK_END) / 2f, 0.95f, 0.45f, 0.15f, 0.30f}, // 黄昏：橙
        {Balance.DUSK_END,                     0.05f, 0.07f, 0.25f, 0.55f},  // 夜晚：深蓝
        {1f,                                   0.05f, 0.07f, 0.25f, 0.60f},
    };

    private void drawDayNightOverlay(SpriteBatch batch, DailyOrders orders) {
        if (orders == null) return;
        float p = orders.getDayProgress();
        for (int i = 0; i < TINT_KEYS.length - 1; i++) {
            float[] a = TINT_KEYS[i], b = TINT_KEYS[i + 1];
            if (p >= a[0] && p <= b[0]) {
                float t = b[0] > a[0] ? (p - a[0]) / (b[0] - a[0]) : 0f;
                batch.setColor(
                    a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t,
                    a[3] + (b[3] - a[3]) * t, a[4] + (b[4] - a[4]) * t);
                batch.draw(pixel, 0, 0, screenWidth, screenHeight);
                break;
            }
        }
        batch.setColor(Color.WHITE);
    }

    /** 体力条（新增简单显示，不复用红心：红心 = 血量 Health，体力是独立资源） */
    private void drawEnergyBar(SpriteBatch batch, Player player) {
        if (player == null || player.getStamina() == null) return;
        int cur = player.getStamina().getCurrent();
        int max = player.getStamina().getMax();

        float scale = UI_SCALE;
        float x = snap(10f * scale);
        float barW = 100f * scale;
        float barH = 8f * scale;
        float y = snap(screenHeight - 10f * scale - 16f * scale - 6f * scale - barH);

        float ratio = max > 0 ? (float) cur / max : 0f;
        batch.setColor(0f, 0f, 0f, 0.6f);
        batch.draw(pixel, x - 2, y - 2, barW + 4, barH + 4);
        // 满 = 绿，低 = 红
        batch.setColor(1f - ratio, 0.4f + 0.5f * ratio, 0.15f, 1f);
        batch.draw(pixel, x, y, barW * ratio, barH);
        batch.setColor(Color.WHITE);

        layout.setText(countFont, "EN " + cur + "/" + max);
        countFont.draw(batch, layout, x + barW + 6f * scale, y + barH / 2f + layout.height / 2f);
    }

    private void drawDebugInfo(SpriteBatch batch, Player player) {
    if (player == null) return;

    float x = 10f;
    float y = 60f;

    String posText = "X: " + player.getX() + "  Y: " + player.getY();

    layout.setText(countFont, posText);
    countFont.draw(batch, layout, x, y);
}


    private void drawHealthBar(SpriteBatch batch, Player player) {
        if (player == null || player.getHealth() == null) return;

        int max = player.getHealth().getMax();
        int cur = player.getHealth().getCurrent();

        float scale = UI_SCALE;

        int heartSize = 16;
        int spacing = 2;

        int heartCount = (int) Math.ceil(max / 2f);

        // 放在左上角，金币下面
        float x = snap(10f * scale);
        float y = snap(screenHeight - 10f * scale);

        for (int i = 0; i < heartCount; i++) {
            int value = (i + 1) * 2;

            Texture tex;
            if (cur >= value)
                tex = heartFull;
            else if (cur == value - 1)
                tex = heartHalf;
            else
                tex = heartEmpty;

            batch.draw(
            tex,
            x + i * (heartSize + spacing) * scale,
            y - heartSize * scale,
            heartSize * scale,
            heartSize * scale
        );
        }
}


    // =====================================================
    // 像素对齐（核心工具）
    // =====================================================
    private static float snap(float v) {
        return Math.round(v);
    }

    public void resize(int width, int height) {
        this.screenWidth = width;
        this.screenHeight = height;
        camera.setToOrtho(false, width, height);
    }

    public void dispose() {
        countFont.dispose();
        toolbarTex.dispose();
        selectTex.dispose();
        bagTex.dispose();
        heartFull.dispose();
        heartHalf.dispose();
        heartEmpty.dispose();
        goldIcon.dispose();
        pixel.dispose();
    }


    public void onMouseDown(int screenX, int screenY, int button, Player player) {
        mouseX = screenX;
        mouseY = screenHeight - screenY;

        // 1️⃣ 先判断背包
        int bagSlot = getBagSlotAt(mouseX, mouseY);
        if (bagSlot != -1) {
            ItemStack stack = player.Getbag().get(bagSlot);
            if (stack != null && !stack.Isempty()) {
                draggingStack = stack;
                dragFromIndex = bagSlot;
                isDragging = true;
            }
            return;
        }

        // 2️⃣ 再判断工具栏
        int slot = getToolbarSlotAt(mouseX, mouseY);
        if (slot != -1) {
            player.Getbag().Selecthotbar(slot);
        }
    }



    public void onMouseDrag(int screenX, int screenY) {
        if (!bagVisible || !isDragging) return;

        mouseX = screenX;
        mouseY = screenHeight - screenY;
    }


    public void onMouseUp(int screenX, int screenY, int button, Player player) {
        if (!isDragging) return;

        mouseX = screenX;
        mouseY = screenHeight - screenY;

        int targetSlot = getBagSlotAt(mouseX, mouseY);
        if (targetSlot != -1 && targetSlot != dragFromIndex) {
            player.Getbag().swap(dragFromIndex, targetSlot);
        }

        draggingStack = null;
        dragFromIndex = -1;
        isDragging = false;
    }


    public void setBagVisible(boolean visible) {
        this.bagVisible = visible;
    }
    // Hud.java
    public boolean isBagVisible() {
        return bagVisible;
    }


    private int getToolbarSlotAt(float x, float y) {

        float scale = UI_SCALE;

        float toolbarW = toolbarTex.getWidth() * scale;
        float toolbarH = toolbarTex.getHeight() * scale;

        float toolbarX = (screenWidth - toolbarW) / 2f;
        float toolbarY = 8f;

        float innerX = toolbarX + toolbarLayout.innerX * scale;
        float innerY = toolbarY + (toolbarTex.getHeight() - toolbarLayout.innerHeight) / 2f * scale;

        float step = toolbarLayout.slotStep * scale;
        float size = toolbarLayout.slotSize * scale;

        for (int i = 0; i < toolbarLayout.slotCount; i++) {
            float sx = innerX + i * step;
            float sy = innerY;

            if (x >= sx && x <= sx + size &&
                y >= sy && y <= sy + size) {
                return i;
            }
        }
        return -1;
    }

    private int getBagSlotAt(float x, float y) {
        if (!bagVisible) return -1;

        float scale = UI_SCALE;

        float bagW = bagTex.getWidth() * scale;
        float bagH = bagTex.getHeight() * scale;

        float bagX = (screenWidth - bagW) / 2f;
        float bagY = (screenHeight - bagH) / 2f;

        int cols = 10;
        int rows = 2;

        float innerX = bagX + bagLayout.innerX * scale;
        float innerY = bagY + bagLayout.innerY * scale;

        float step = bagLayout.slotStep * scale;
        float slotSize = bagLayout.slotSize * scale;

        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < cols; col++) {
                int index = row * cols + col;

                float sx = innerX + col * step;
                float sy = innerY + (rows - 1 - row) * step;

                if (x >= sx && x <= sx + slotSize &&
                    y >= sy && y <= sy + slotSize) {
                    return index;
                }
            }
        }
        return -1;
    }

    public boolean isMouseOnUI(float screenX, float screenY) {

        float y = screenHeight - screenY;

        // 工具栏区域
        if (isOnToolbar(screenX, y)) return true;

        // 背包区域
        if (bagVisible && isOnBag(screenX, y)) return true;

        return false;
    }

    private boolean isOnToolbar(float x, float y) {
        float scale = UI_SCALE;

        float toolbarW = toolbarTex.getWidth() * scale;
        float toolbarH = toolbarTex.getHeight() * scale;

        float toolbarX = (screenWidth - toolbarW) / 2f;
        float toolbarY = 8f;

        return x >= toolbarX && x <= toolbarX + toolbarW
            && y >= toolbarY && y <= toolbarY + toolbarH;
    }
    private boolean isOnBag(float x, float y) {
        float scale = UI_SCALE;

        float bagW = bagTex.getWidth() * scale;
        float bagH = bagTex.getHeight() * scale;

        float bagX = (screenWidth - bagW) / 2f;
        float bagY = (screenHeight - bagH) / 2f;

        return x >= bagX && x <= bagX + bagW
            && y >= bagY && y <= bagY + bagH;
    }

}