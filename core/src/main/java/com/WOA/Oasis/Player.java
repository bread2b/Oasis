package com.WOA.Oasis;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.TextureAtlas;


import com.badlogic.gdx.math.Rectangle;
import com.WOA.Oasis.World.WorldManager;
import com.WOA.Oasis.Inventory.Bag;
import com.WOA.Oasis.Economy.Wallet;
import com.WOA.Oasis.Economy.CurrencyType;
import com.WOA.Oasis.Combat.Health;
import com.WOA.Oasis.Combat.Stamina;


public class Player {

    // ⭐ 星露谷方式：像素整数坐标
    private int x, y;
    private final int width, height;

    // 每个逻辑帧移动多少像素（1 或 2 最像星露谷）
    private final int speed = 1;

    private float animTime = 0f;
    private float remX = 0f, remY = 0f;   // 斜向归一化的小数位移累积
    private final Rectangle footBox = new Rectangle();

    private enum Direction { UP, DOWN, LEFT, RIGHT }
    private Direction direction = Direction.DOWN;

    private Animation<TextureRegion> walkUp, walkDown, walkLeft, walkRight;
    private TextureRegion idleFrame;
    private TextureRegion currentFrame;
    private Bag bag;
    private Wallet wallet;
    private Health health;
    private Stamina stamina;
    private TextureAtlas atlas;


    public Player(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;

        bag = new Bag();
        wallet = new Wallet();
        health = new Health(20); // 20 HP = 10 颗心
        stamina = new Stamina(Balance.ENERGY_MAX);


        Texture idleTex = new Texture(Gdx.files.internal("textures/mainplayer.png"));
        idleTex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        idleFrame = new TextureRegion(idleTex);
        currentFrame = idleFrame;

        walkUp = anim("player/playerup0.png", "player/playerup1.png", "player/playerup2.png", "player/playerup3.png");
        walkDown = anim("player/playerdown0.png", "player/playerdown1.png","player/playerdown2.png", "player/playerdown3.png");
        walkLeft = anim("player/playerleft0.png", "player/playerleft1.png","player/playerleft2.png", "player/playerleft3.png");
        walkRight = anim("player/playerright0.png", "player/playerright1.png","player/playerright2.png", "player/playerright3.png");

    }

    // 创建动画辅助函数
    private Animation<TextureRegion> anim(String... paths) {
        TextureRegion[] frames = new TextureRegion[paths.length];

        for (int i = 0; i < paths.length; i++) {
            Texture tex = new Texture(Gdx.files.internal(paths[i]));
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            frames[i] = new TextureRegion(tex);
        }

        Animation<TextureRegion> anim = new Animation<>(0.15f, frames);
        anim.setPlayMode(Animation.PlayMode.LOOP);
        return anim;
    }

    // ⭐ 星露谷式 update：不使用 delta
    public void update(WorldManager world) {

        if (actionTimer > 0f) actionTimer = Math.max(0f, actionTimer - 1f / 60f);

        boolean up = Gdx.input.isKeyPressed(Input.Keys.W);
        boolean down = Gdx.input.isKeyPressed(Input.Keys.S);
        boolean left = Gdx.input.isKeyPressed(Input.Keys.A);
        boolean right = Gdx.input.isKeyPressed(Input.Keys.D);

        if (up)    direction = Direction.UP;
        if (down)  direction = Direction.DOWN;
        if (left)  direction = Direction.LEFT;
        if (right) direction = Direction.RIGHT;

        int dx = (right ? 1 : 0) - (left ? 1 : 0);
        int dy = (up ? 1 : 0) - (down ? 1 : 0);
        boolean moving = dx != 0 || dy != 0;

        if (moving) {
            // 斜向归一化：累积小数位移，整像素步进
            float scale = (dx != 0 && dy != 0) ? 0.70710678f : 1f;
            remX += dx * speed * scale;
            remY += dy * speed * scale;

            int stepX = (int) remX;   // 向 0 截断
            int stepY = (int) remY;
            remX -= stepX;
            remY -= stepY;

            moveAxis(world, stepX, 0);
            moveAxis(world, 0, stepY);
        } else {
            remX = 0f;
            remY = 0f;
        }

        if (moving) {
            animTime += 1f / 60f;

            switch (direction) {
                case UP    -> currentFrame = walkUp.getKeyFrame(animTime);
                case DOWN  -> currentFrame = walkDown.getKeyFrame(animTime);
                case LEFT  -> currentFrame = walkLeft.getKeyFrame(animTime);
                case RIGHT -> currentFrame = walkRight.getKeyFrame(animTime);
            }
        } else {
            currentFrame = idleFrame;
        }
    }

    // 逐像素移动，遇到地图边界或树干就停（按轴分开，可贴墙滑动）
    private void moveAxis(WorldManager world, int stepX, int stepY) {
        int sx = Integer.signum(stepX);
        int sy = Integer.signum(stepY);
        int n = Math.abs(stepX) + Math.abs(stepY);
        for (int i = 0; i < n; i++) {
            int nx = x + sx;
            int ny = y + sy;
            if (nx < 0 || ny < 0
                    || nx + width > world.getMapWidthPx()
                    || ny + height > world.getMapHeightPx()) {
                return;
            }
            footBox.set(nx + Balance.PLAYER_BOX_OFFSET_X, ny,
                    Balance.PLAYER_BOX_WIDTH, Balance.PLAYER_BOX_HEIGHT);
            if (world.isBlocked(footBox)) {
                // 若当前就已重叠（如树在脚下重新长出），允许走出来，避免卡死
                footBox.set(x + Balance.PLAYER_BOX_OFFSET_X, y,
                        Balance.PLAYER_BOX_WIDTH, Balance.PLAYER_BOX_HEIGHT);
                if (!world.isBlocked(footBox)) return;
            }
            x = nx;
            y = ny;
        }
    }

    public void render(SpriteBatch batch) {
        float ox = 0f, oy = 0f;
        if (actionTimer > 0f) {
            // 工具动作反馈：朝面向方向前冲再回位（半个正弦），复用现有贴图
            float p = 1f - actionTimer / Balance.ACTION_ANIM_SECONDS;
            float d = com.badlogic.gdx.math.MathUtils.sin(p * com.badlogic.gdx.math.MathUtils.PI) * Balance.ACTION_LUNGE_PX;
            ox = Math.round(getFacingDx() * d);
            oy = Math.round(getFacingDy() * d);
        }
        batch.draw(currentFrame, x + ox, y + oy, width, height);
    }

    // ===== 工具动作反馈（砍树 / 种地 / 浇水 / 收获）=====
    private float actionTimer = 0f;

    /** 触发一次挥动 / 前冲动画 */
    public void playAction() {
        actionTimer = Balance.ACTION_ANIM_SECONDS;
    }

    public int getFacingDx() {
        return direction == Direction.LEFT ? -1 : direction == Direction.RIGHT ? 1 : 0;
    }

    public int getFacingDy() {
        return direction == Direction.DOWN ? -1 : direction == Direction.UP ? 1 : 0;
    }

    /** 读档用：直接设置位置（限制在非负范围内） */
    public void setPosition(int x, int y) {
        this.x = Math.max(0, x);
        this.y = Math.max(0, y);
    }

    // ===== Getter =====
    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    public Bag Getbag() {
        return bag;
    }
    public Wallet Getwallet() {
        return wallet;
    }
    // ===== 拾取系统用 =====

    // 玩家中心 X（像素）
    public float getCenterX() {
        return x + width / 2f;
    }

    // 玩家中心 Y（像素）
    public float getCenterY() {
        return y + height / 2f;
    }

    // 拾取半径（像素）
    public float getPickupRadius() {
        return 28f;
    }

    public Health getHealth() {
        return health;
    }

    public Stamina getStamina() {
        return stamina;
    }

    /** 水资源系统接入点：浇水前调用。目前无限水，恒返回 true；以后在这里扣水壶/水量。 */
    public boolean tryConsumeWater() {
        return true;
    }


}