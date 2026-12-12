package com.WOA.Oasis;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.TmxMapLoader;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.viewport.ExtendViewport;
import com.badlogic.gdx.utils.viewport.Viewport;

import com.WOA.Oasis.Ui.Hud;
import com.WOA.Oasis.Ui.FloatingTexts;
import com.WOA.Oasis.Economy.CurrencyType;
import com.WOA.Oasis.Economy.DailyOrders;
import com.WOA.Oasis.World.WorldManager;
import com.WOA.Oasis.Inventory.ItemRegistry;
import com.WOA.Oasis.Inventory.Items.seed.CornSeed;
import com.WOA.Oasis.Inventory.Items.seed.SeedItem;
import com.WOA.Oasis.Inventory.Items.seed.WheatSeed;
import com.badlogic.gdx.InputProcessor;

public class GameScreen implements Screen,  InputProcessor{

    private final MainGame game;

    private OrthographicCamera camera;
    private Viewport viewport;

    private Player player;
    private WorldManager world;
    private Hud hud;
    private final DailyOrders orders = new DailyOrders();

    private static final float FIXED_STEP = 1f / 60f;
    private float accumulator = 0f;


    public GameScreen(MainGame game) {
        this.game = game;

        camera = new OrthographicCamera();
        viewport = new ExtendViewport(640, 360, camera);
        viewport.apply();

        camera.position.set(320, 180, 0);
        camera.update();

        TiledMap map = new TmxMapLoader().load("maps/sxm.tmx");
        world = new WorldManager(map);

        player = new Player(1150, 900, 32, 32);
        hud = new Hud(Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        Gdx.input.setInputProcessor(this);


        // 初始物品
        player.Getbag().Additem(ItemRegistry.Axe, 1);
        player.Getbag().Additem(ItemRegistry.Pick, 1);
        player.Getbag().Additem(ItemRegistry.Wood, 20);
        player.Getbag().Additem(ItemRegistry.CornSeed, 40);
        player.Getbag().Additem(ItemRegistry.WheatSeed, 40);
    }

    @Override
    public void render(float delta) {

        // ========= 输入 =========
        updateMouseTile();
        handleInput();

        // ========= 固定逻辑更新 =========
        accumulator += delta;
        while (accumulator >= FIXED_STEP) {
            player.update(world);
            world.update(FIXED_STEP, player);
            orders.update(FIXED_STEP);
            FloatingTexts.getInstance().update(FIXED_STEP);
            if (orders.isDayOver()) endDay(DayEnd.NATURAL);   // 夜晚结束 → 统一跨天入口
            updateCamera();
            accumulator -= FIXED_STEP;
        }

        // ========= 渲染 =========
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);

        viewport.apply();
        world.getRenderer().setView(camera);

        game.batch.begin();
        boolean showPlantPreview =
        player.Getbag().getSelected() != null &&
        player.Getbag().getSelected().Item instanceof SeedItem;

        world.setPlantPreviewVisible(showPlantPreview);

        world.render(game.batch);
        player.render(game.batch);
        FloatingTexts.getInstance().render(game.batch);
        game.batch.end();
        
        hud.render(game.batch, player, orders);
    }

    private void handleInput() {

        // 热键 1~8
        for (int i = 0; i < 8; i++) {
            if (Gdx.input.isKeyJustPressed(Input.Keys.NUM_1 + i)) {
                player.Getbag().Selecthotbar(i);
            }
        }

        // 交互：砍树（手持斧子）
        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE)) {
            if (world.handleTreeInteraction(player)) {
                spendEnergy(Balance.ENERGY_COST_CHOP);
            }
        }

        // 采集（作物 / 果实）
        if (Gdx.input.isKeyJustPressed(Input.Keys.E)) {
            if (world.handleInteract(player)) {
                spendEnergy(Balance.ENERGY_COST_HARVEST);
            }
        }

        // 浇水：Q（鼠标指向的作物，否则最近的干作物）
        if (Gdx.input.isKeyJustPressed(Input.Keys.Q)) {
            if (world.tryWater(player)) {
                FloatingTexts.getInstance().add(player.getX(), player.getY() + player.getHeight() + 6f,
                        "Watered", FloatingTexts.GOOD);
                spendEnergy(Balance.ENERGY_COST_WATER);
            }
        }

        // 吃手持水果恢复体力：C
        if (Gdx.input.isKeyJustPressed(Input.Keys.C)) eatSelected();

        // 睡觉：N，立即结束当天（体力恢复最多）
        if (Gdx.input.isKeyJustPressed(Input.Keys.N)) endDay(DayEnd.SLEEP);

        // 经济：F 卖出手持物品整组 / R 交付每日订单 / Z 买小麦种子 / X 买玉米种子
        if (Gdx.input.isKeyJustPressed(Input.Keys.F)) orders.sellSelected(player);
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) orders.deliver(player);
        if (Gdx.input.isKeyJustPressed(Input.Keys.Z)) orders.buySeed(player, ItemRegistry.WheatSeed);
        if (Gdx.input.isKeyJustPressed(Input.Keys.X)) orders.buySeed(player, ItemRegistry.CornSeed);

        // ✅ 鼠标左键点击：在鼠标指向 tile 种植
        // 鼠标左键：只有在背包没打开 & 没点到 UI 才允许种地
        if (Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {

            // UI 点击由 touchDown → hud.onMouseDown 处理，这里只负责挡住 UI 区域
            if (!hud.isMouseOnUI(Gdx.input.getX(), Gdx.input.getY())) {
                if (world.tryPlantAtHover(player)) {
                    spendEnergy(Balance.ENERGY_COST_PLANT);
                }
            }
        }




        // 测试：按 G 生成金币
        if (Gdx.input.isKeyJustPressed(Input.Keys.G)) {
            world.spawnTestGold(
                player.getX() + player.getWidth() / 2f,
                player.getY() + player.getHeight() / 2f
            );
        }

        // ===== 测试：血量变化 =====
        if (Gdx.input.isKeyJustPressed(Input.Keys.H)) {
            player.getHealth().damage(1);   // 掉 1 点血
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.J)) {
            player.getHealth().heal(1);     // 回 1 点血
        }

        // 真·全屏切换
        if (Gdx.input.isKeyPressed(Input.Keys.CONTROL_LEFT)
                && Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {

            if (Gdx.graphics.isFullscreen()) {
                Gdx.graphics.setWindowedMode(1280, 720);
            } else {
                Gdx.graphics.setFullscreenMode(
                        Gdx.graphics.getDisplayMode()
                );
            }
        }

        if (Gdx.input.isKeyJustPressed(Input.Keys.B)) {
            hud.setBagVisible(!hud.isBagVisible());
        
        }
    }

    private enum DayEnd { NATURAL, SLEEP, PASSOUT }

    /** 扣体力并飘字；耗尽则晕倒结束当天。 */
    private void spendEnergy(int cost) {
        player.getStamina().spend(cost);
        FloatingTexts.getInstance().add(player.getX() + player.getWidth() - 8f,
                player.getY() + player.getHeight() + 14f, "-" + cost + " EN", FloatingTexts.COST);
        if (player.getStamina().isEmpty()) endDay(DayEnd.PASSOUT);
    }

    /** 吃手持水果恢复体力（Balance.fruitEnergy） */
    private void eatSelected() {
        var stack = player.Getbag().getSelected();
        if (stack == null || stack.Isempty()) return;
        int gain = Balance.fruitEnergy(stack.Item);
        if (gain <= 0) {
            orders.showMessage("Can't eat " + stack.Item.Id);
            return;
        }
        if (player.getStamina().getCurrent() >= player.getStamina().getMax()) {
            orders.showMessage("Already full of energy");
            return;
        }
        stack.Decrease(1);
        player.getStamina().restore(gain);
        FloatingTexts.getInstance().add(player.getX() + player.getWidth() - 8f,
                player.getY() + player.getHeight() + 14f, "+" + gain + " EN", FloatingTexts.GOOD);
    }

    /**
     * 唯一的跨天入口：自然结束（夜晚过完）/ 主动睡觉 / 体力耗尽晕倒。
     * 订单与价格刷新、土壤变干、体力恢复都在这里完成。
     */
    private void endDay(DayEnd how) {
        orders.startNewDay();   // 天数+1、计时归零、价格波动、订单刷新
        world.onNewDay();       // 土壤变干

        float ratio;
        String msg;
        switch (how) {
            case SLEEP -> { ratio = Balance.ENERGY_SLEEP_RATIO; msg = "Slept. Day " + orders.getDay(); }
            case PASSOUT -> {
                ratio = Balance.ENERGY_PASSOUT_RATIO;
                int gold = player.Getwallet().get(CurrencyType.GOLD);
                int lost = (int) (gold * Balance.PASSOUT_GOLD_PENALTY);
                if (lost > 0) player.Getwallet().spend(CurrencyType.GOLD, lost);
                msg = "Passed out! Lost " + lost + "g. Day " + orders.getDay();
            }
            default -> { ratio = Balance.ENERGY_NEW_DAY_RATIO; msg = "Day " + orders.getDay() + " - new order, prices changed"; }
        }
        player.getStamina().setCurrent(Math.round(player.getStamina().getMax() * ratio));
        orders.showMessage(msg);
    }

    private void updateCamera() {
        camera.position.set(
                MathUtils.round(player.getX() + player.getWidth() / 2),
                MathUtils.round(player.getY() + player.getHeight() / 2),
                0
        );
        camera.update();
    }

    @Override public void resize(int w, int h) {
        viewport.update(w, h, true);
        hud.resize(w, h);
    }

    @Override public void show() {}
    @Override public void pause() {}
    @Override public void resume() {}
    @Override public void hide() {}
    @Override public void dispose() {}

    private void updateMouseTile() {

        Vector3 worldPos = new Vector3(
            Gdx.input.getX(),
            Gdx.input.getY(),
            0
        );

        viewport.unproject(worldPos); // ✅ 关键修复点

        float tileX = ((int)(worldPos.x  / 16)) * 16;
        float tileY = ((int)(worldPos.y  / 16)) * 16;

        world.updateHoverTile(tileX, tileY, player);
        }

    @Override
    public boolean touchDown(int screenX, int screenY, int pointer, int button) {
        hud.onMouseDown(screenX, screenY, button, player);
        return true;
    }

    @Override
    public boolean touchDragged(int screenX, int screenY, int pointer) {
        hud.onMouseDrag(screenX, screenY);
        return true;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        hud.onMouseUp(screenX, screenY, button, player);
        return true;
    }

    // ===== 下面这些必须写，不然编译不过 =====
    @Override public boolean keyDown(int keycode) { return false; }
    @Override public boolean keyUp(int keycode) { return false; }
    @Override public boolean keyTyped(char character) { return false; }
    @Override public boolean mouseMoved(int screenX, int screenY) { return false; }
    @Override public boolean scrolled(float amountX, float amountY) { return false; }
    @Override
    public boolean touchCancelled(int screenX, int screenY, int pointer, int button) {
        return false;
    }


}