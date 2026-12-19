package com.WOA.Oasis;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Animation;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import com.WOA.Oasis.art.ArtPaths;
import com.WOA.Oasis.gui.Pixel;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.MoveAbilities;
import com.WOA.Oasis.island.YSorted;

/**
 * 玩家：移动、朝向、行走动画、动作前冲反馈。
 *
 * 沿用旧版的移动框架（像素整数坐标 + 固定步长 + 斜向归一化 + 按轴逐像素碰撞，可贴墙滑动），
 * 去掉了背包/钱包/血量/体力。贴图换成 C 风格 player_c/（16 帧，32x32），待机用各方向第 0 帧。
 * 道具/收藏不挂在 Player 上，由 GameScreen 持有的 ToolBelt / CollectionState 管理。
 *
 * 批3：脚本移动（{@link #startScript}，攀爬绳上下崖时沿锚点路径移动，期间不读输入、不做碰撞）；
 * 深水游泳时只露出上半身（{@link #setSubmerged}）；{@link #wasBlocked} 供“被门控挡住”提示用。
 */
public class Player implements YSorted {

    public static final int SIZE = 32;
    /** 脚底碰撞盒（相对贴图左下角） */
    private static final int BOX_OFFSET_X = 8;
    private static final int BOX_WIDTH = 16;
    private static final int BOX_HEIGHT = 10;
    /** 每个固定逻辑帧（1/60s）移动的像素数。调参入口。 */
    private static final float SPEED = 1f;
    private static final float STEP = 1f / 60f;
    private static final float ACTION_ANIM_SECONDS = 0.18f;
    private static final float ACTION_LUNGE_PX = 4f;

    private int x, y;
    private final int width = SIZE, height = SIZE;

    private float animTime = 0f;
    private float remX = 0f, remY = 0f;   // 斜向归一化的小数位移累积
    private final Rectangle footBox = new Rectangle();
    private float actionTimer = 0f;

    private enum Direction { UP, DOWN, LEFT, RIGHT }
    private Direction direction = Direction.DOWN;

    // 脚本移动：依次走向的路点（贴图左下角像素），速度（像素/逻辑帧）
    private float[][] script;
    private int scriptIndex;
    private float scriptSpeed;
    private float scriptX, scriptY;
    // 本帧有移动意图但一步都没走成（撞到障碍）
    private boolean blocked;
    private boolean submerged;
    private TextureRegion submergedRegion;
    /** 额外速度系数（批4：拖手推车时变慢） */
    private float speedMultiplier = 1f;
    /** y 排序偏移（批4：爬瞭望塔梯子时画在塔前面） */
    private float sortBias;

    private final Animation<TextureRegion> walkUp, walkDown, walkLeft, walkRight;
    private TextureRegion currentFrame;
    private final Array<Texture> textures = new Array<>();

    public Player(int x, int y) {
        this.x = x;
        this.y = y;
        walkUp = anim("up");
        walkDown = anim("down");
        walkLeft = anim("left");
        walkRight = anim("right");
        currentFrame = idleFrame();
    }

    /** collectathon/player/player{dir}{0..3}.png（批6：player_c 按热带调色板重新着色；缺失时用 player_c 原图） */
    private Animation<TextureRegion> anim(String dir) {
        TextureRegion[] frames = new TextureRegion[4];
        for (int i = 0; i < frames.length; i++) {
            String path = ArtPaths.player(dir, i);
            if (!Gdx.files.internal(path).exists()) path = "player_c/player" + dir + i + ".png";
            Texture tex = new Texture(Gdx.files.internal(path));
            tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
            textures.add(tex);
            frames[i] = new TextureRegion(tex);
        }
        Animation<TextureRegion> a = new Animation<>(0.15f, frames);
        a.setPlayMode(Animation.PlayMode.LOOP);
        return a;
    }

    private Animation<TextureRegion> animFor(Direction d) {
        return switch (d) {
            case UP -> walkUp;
            case DOWN -> walkDown;
            case LEFT -> walkLeft;
            case RIGHT -> walkRight;
        };
    }

    private TextureRegion idleFrame() {
        return animFor(direction).getKeyFrame(0f);
    }

    /**
     * 固定步长更新（每次 = 1/60s）。
     * @param abilities 当前移动能力（深水/悬崖锚点门控，见 IslandMap#isBlocked）
     * @param inputEnabled 面板打开时为 false：不读移动键，原地待机
     */
    public void update(IslandMap map, MoveAbilities abilities, boolean inputEnabled) {
        if (actionTimer > 0f) actionTimer = Math.max(0f, actionTimer - STEP);
        blocked = false;
        if (script != null) {
            updateScript();
            return;
        }

        boolean up = inputEnabled && Gdx.input.isKeyPressed(Input.Keys.W);
        boolean down = inputEnabled && Gdx.input.isKeyPressed(Input.Keys.S);
        boolean left = inputEnabled && Gdx.input.isKeyPressed(Input.Keys.A);
        boolean right = inputEnabled && Gdx.input.isKeyPressed(Input.Keys.D);

        if (up)    direction = Direction.UP;
        if (down)  direction = Direction.DOWN;
        if (left)  direction = Direction.LEFT;
        if (right) direction = Direction.RIGHT;

        int dx = (right ? 1 : 0) - (left ? 1 : 0);
        int dy = (up ? 1 : 0) - (down ? 1 : 0);
        boolean moving = dx != 0 || dy != 0;

        if (moving) {
            float scale = (dx != 0 && dy != 0) ? 0.70710678f : 1f;
            scale *= map.speedFactorAt(getFootCenterX(), getFootCenterY());   // 浅水减速
            scale *= speedMultiplier;                                          // 拖推车减速
            remX += dx * SPEED * scale;
            remY += dy * SPEED * scale;

            int stepX = (int) remX;   // 向 0 截断
            int stepY = (int) remY;
            remX -= stepX;
            remY -= stepY;

            int oldX = x, oldY = y;
            moveAxis(map, abilities, stepX, 0);
            moveAxis(map, abilities, 0, stepY);
            blocked = (stepX != 0 || stepY != 0) && x == oldX && y == oldY;

            animTime += STEP;
            currentFrame = animFor(direction).getKeyFrame(animTime);
        } else {
            remX = 0f;
            remY = 0f;
            animTime = 0f;
            currentFrame = idleFrame();
        }
    }

    private void updateScript() {
        float[] wp = script[scriptIndex];
        float dx = wp[0] - scriptX, dy = wp[1] - scriptY;
        float d = (float) Math.sqrt(dx * dx + dy * dy);
        if (Math.abs(dx) > Math.abs(dy)) direction = dx > 0 ? Direction.RIGHT : Direction.LEFT;
        else if (d > 0.01f) direction = dy > 0 ? Direction.UP : Direction.DOWN;
        if (d <= scriptSpeed) {
            scriptX = wp[0];
            scriptY = wp[1];
            if (++scriptIndex >= script.length) script = null;
        } else {
            scriptX += dx / d * scriptSpeed;
            scriptY += dy / d * scriptSpeed;
        }
        x = Math.round(scriptX);
        y = Math.round(scriptY);
        animTime += STEP;
        currentFrame = script == null ? idleFrame() : animFor(direction).getKeyFrame(animTime);
    }

    /**
     * 开始脚本移动（攀爬）：依次走到各路点（贴图左下角像素），期间忽略输入与碰撞。
     * @param speed 像素 / 逻辑帧
     */
    public void startScript(float[][] waypoints, float speed) {
        if (waypoints == null || waypoints.length == 0) return;
        script = waypoints;
        scriptIndex = 0;
        scriptSpeed = Math.max(0.1f, speed);
        scriptX = x;
        scriptY = y;
        remX = remY = 0f;
    }

    public boolean isScripted() {
        return script != null;
    }

    /** 上一帧想走但被挡住（用来提示“缺什么道具”） */
    public boolean wasBlocked() {
        return blocked;
    }

    /** 深水游泳中：只画露出水面的上半身 + 水圈 */
    public void setSubmerged(boolean submerged) {
        this.submerged = submerged;
    }

    /** 额外速度系数（1 = 正常；拖推车 0.55–0.75） */
    public void setSpeedMultiplier(float f) {
        speedMultiplier = Math.max(0.1f, f);
    }

    /** y 排序偏移：正数 = 画得更靠前（爬到高处时不被建筑挡住） */
    public void setSortBias(float bias) {
        sortBias = bias;
    }

    /** 逐像素移动，遇到阻挡就停（按轴分开，可贴墙滑动） */
    private void moveAxis(IslandMap map, MoveAbilities abilities, int stepX, int stepY) {
        int sx = Integer.signum(stepX);
        int sy = Integer.signum(stepY);
        int n = Math.abs(stepX) + Math.abs(stepY);
        for (int i = 0; i < n; i++) {
            int nx = x + sx;
            int ny = y + sy;
            if (nx < 0 || ny < 0 || nx + width > map.getWidthPx() || ny + height > map.getHeightPx()) return;
            footBox.set(nx + BOX_OFFSET_X, ny, BOX_WIDTH, BOX_HEIGHT);
            if (map.isBlocked(footBox, abilities)) {
                // 若当前就已重叠（如读档落在障碍里），允许走出来，避免卡死
                footBox.set(x + BOX_OFFSET_X, y, BOX_WIDTH, BOX_HEIGHT);
                if (!map.isBlocked(footBox, abilities)) return;
            }
            x = nx;
            y = ny;
        }
    }

    /** y 排序基线 = 脚底碰撞盒底边 */
    @Override
    public float sortY() {
        return y - sortBias;
    }

    @Override
    public void draw(SpriteBatch batch) {
        float ox = 0f, oy = 0f;
        if (actionTimer > 0f) {
            // 动作反馈：朝面向方向前冲再回位（半个正弦）
            float p = 1f - actionTimer / ACTION_ANIM_SECONDS;
            float d = MathUtils.sin(p * MathUtils.PI) * ACTION_LUNGE_PX;
            ox = Math.round(getFacingDx() * d);
            oy = Math.round(getFacingDy() * d);
        }
        if (submerged) {
            // 只画贴图上面 20 行，整体下沉 8px，再加一圈水花
            if (submergedRegion == null) submergedRegion = new TextureRegion(currentFrame);
            submergedRegion.setRegion(currentFrame);
            submergedRegion.setRegionHeight(20);
            batch.draw(submergedRegion, x + ox, y + oy + 4, width, 20);
            batch.setColor(0.85f, 0.97f, 1f, 0.7f);
            batch.draw(Pixel.get(), x + 5, y + 3, 22, 2);
            batch.setColor(0.85f, 0.97f, 1f, 0.35f);
            batch.draw(Pixel.get(), x + 3, y + 1, 26, 2);
            batch.setColor(1f, 1f, 1f, 1f);
            return;
        }
        batch.draw(currentFrame, x + ox, y + oy, width, height);
    }

    /** 触发一次前冲动画（使用道具 / 交互时） */
    public void playAction() {
        actionTimer = ACTION_ANIM_SECONDS;
    }

    public int getFacingDx() {
        return direction == Direction.LEFT ? -1 : direction == Direction.RIGHT ? 1 : 0;
    }

    public int getFacingDy() {
        return direction == Direction.DOWN ? -1 : direction == Direction.UP ? 1 : 0;
    }

    /** 读档 / 传送用：直接设置位置并限制在地图内 */
    public void setPosition(int x, int y, IslandMap map) {
        this.x = MathUtils.clamp(x, 0, Math.max(0, map.getWidthPx() - width));
        this.y = MathUtils.clamp(y, 0, Math.max(0, map.getHeightPx() - height));
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public int getWidth() { return width; }
    public int getHeight() { return height; }
    /** 脚底碰撞盒中心（交互距离、地形速度按它判断） */
    public float getFootCenterX() { return x + BOX_OFFSET_X + BOX_WIDTH / 2f; }
    public float getFootCenterY() { return y + BOX_HEIGHT / 2f; }

    /** 脚底碰撞盒（世界像素），写入 out 并返回 */
    public Rectangle getFootBox(Rectangle out) {
        return out.set(x + BOX_OFFSET_X, y, BOX_WIDTH, BOX_HEIGHT);
    }

    public float getCenterX() { return x + width / 2f; }
    public float getCenterY() { return y + height / 2f; }

    public void dispose() {
        for (Texture t : textures) t.dispose();
        textures.clear();
    }
}
