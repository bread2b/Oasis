package com.WOA.Oasis.World;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.maps.MapLayer;
import com.badlogic.gdx.maps.MapObject;
import com.badlogic.gdx.maps.objects.RectangleMapObject;
import com.badlogic.gdx.maps.tiled.TiledMap;
import com.badlogic.gdx.maps.tiled.renderers.OrthogonalTiledMapRenderer;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.utils.Array;

import com.WOA.Oasis.Balance;
import com.WOA.Oasis.Player;
import com.WOA.Oasis.Inventory.Item;
import com.WOA.Oasis.Inventory.Items.tool.Axeitem;
import com.WOA.Oasis.Economy.CurrencyType;
import com.WOA.Oasis.Inventory.Items.seed.SeedItem;
import com.WOA.Oasis.World.Tree.TreeBase;
import com.WOA.Oasis.World.Tree.Mangotree;
import com.WOA.Oasis.World.Tree.Coconuttree;
import com.WOA.Oasis.World.Tree.BananaTree;
import com.WOA.Oasis.World.Drop.WorldDropManager;
import com.WOA.Oasis.World.Crop.CornCrop;
import com.WOA.Oasis.World.Crop.Crop;
import com.WOA.Oasis.World.Crop.CropManager;
import com.WOA.Oasis.World.Drop.DropCurrency;
import com.WOA.Oasis.World.Drop.DropItem;
import com.WOA.Oasis.World.Drop.Dropresult;


public class WorldManager {

    private TiledMap map;
    private OrthogonalTiledMapRenderer mapRenderer;

    private Array<TreeBase> trees = new Array<>();
    private Array<Rectangle> farmZones = new Array<>();

    private WorldDropManager dropManager;
    private CropManager cropManager;

    private boolean allowPlantPreview = false;


    // ✅ 鼠标 hover 的 tile
private float hoverX = -1;
private float hoverY = -1;
private boolean hoverValid = false;

// ✅ 绿色覆盖贴图（16x16）
private com.badlogic.gdx.graphics.Texture plantOverlayTex;
// 1x1 白色纯色纹理，用于土壤干/湿着色
private com.badlogic.gdx.graphics.Texture soilTex;


    public WorldManager(TiledMap map) {
        this.map = map;
        this.mapRenderer = new OrthogonalTiledMapRenderer(map, 1f);
        this.dropManager = WorldDropManager.getInstance();
        this.cropManager = new CropManager();

        loadTreesFromTiled(); 
        loadFarmZones();
        plantOverlayTex = new com.badlogic.gdx.graphics.Texture("ui/plant_overlay.png");

        com.badlogic.gdx.graphics.Pixmap pm =
            new com.badlogic.gdx.graphics.Pixmap(1, 1, com.badlogic.gdx.graphics.Pixmap.Format.RGBA8888);
        pm.setColor(1f, 1f, 1f, 1f);
        pm.fill();
        soilTex = new com.badlogic.gdx.graphics.Texture(pm);
        pm.dispose();


    }

    private void loadTreesFromTiled() {
        MapLayer layer = map.getLayers().get("trees");
        if (layer == null) return;

        for (MapObject obj : layer.getObjects()) {
            float x = obj.getProperties().get("x", Float.class);
            float y = obj.getProperties().get("y", Float.class);

            String type  = obj.getProperties().get("type", String.class);
            String state = obj.getProperties().get("state", String.class);

            if ("mango".equals(type)) {
                trees.add(new Mangotree(x, y, Mangotree.State.valueOf(state)));
            } 
            else if ("coconut".equals(type)) {
                trees.add(new Coconuttree(x, y, Mangotree.State.valueOf(state)));
            }
            else if ("banana".equals(type)) {
                trees.add(new BananaTree(x, y, BananaTree.State.valueOf(state)));
            }
        }
    }


    private void loadFarmZones() {
        MapLayer layer = map.getLayers().get("farmzone");
        if (layer == null) return;

        for (MapObject obj : layer.getObjects()) {
            if (obj instanceof RectangleMapObject) {
                farmZones.add(((RectangleMapObject) obj).getRectangle());
            }
        }
    }

    public void update(float delta, Player player) {
        dropManager.Update(player, delta);
        cropManager.update(delta);
        for (TreeBase tree : trees) {
            tree.update(delta);
        }
    }

    public int getMapWidthPx() {
        return map.getProperties().get("width", Integer.class) * map.getProperties().get("tilewidth", Integer.class);
    }

    public int getMapHeightPx() {
        return map.getProperties().get("height", Integer.class) * map.getProperties().get("tileheight", Integer.class);
    }

    private final Rectangle trunkTmp = new Rectangle();

    /** 给定矩形是否与任意树干相撞 */
    public boolean isBlocked(Rectangle box) {
        for (TreeBase tree : trees) {
            if (tree.getTrunkRect(trunkTmp) && trunkTmp.overlaps(box)) {
                return true;
            }
        }
        return false;
    }

    public void render(SpriteBatch batch) {
        mapRenderer.render();

        for (TreeBase tree : trees) {
            tree.render(batch);
        }

        renderSoil(batch);
        cropManager.render(batch);
        dropManager.Render(batch);
        renderPlantPreview(batch);

    }

    /** 作物下的土壤色块：干 = 浅黄褐，湿 = 深蓝褐（纯色调，无新美术） */
    private void renderSoil(SpriteBatch batch) {
        for (Crop c : cropManager.getCrops()) {
            if (c.isWatered()) batch.setColor(0.18f, 0.12f, 0.08f, 0.55f);
            else batch.setColor(0.75f, 0.62f, 0.35f, 0.40f);
            batch.draw(soilTex, c.getX(), c.getY(), 16, 16);
        }
        batch.setColor(1f, 1f, 1f, 1f);
    }

    private void renderPlantPreview(SpriteBatch batch) {
        if (!allowPlantPreview) return;
        if (!hoverValid) return;

        batch.setColor(0f, 1f, 0f, 0.35f);      // 半透明绿
        batch.draw(plantOverlayTex, hoverX, hoverY, 16, 16);
        batch.setColor(1f, 1f, 1f, 1f);         // 复原颜色
    }

    public void setPlantPreviewVisible(boolean visible) {
        this.allowPlantPreview = visible;
    }

    // ===== 存档用 =====
    public Array<TreeBase> getTrees() { return trees; }
    public CropManager getCropManager() { return cropManager; }

    // ===== 交互提示 =====
    private final com.badlogic.gdx.graphics.g2d.BitmapFont hintFont = new com.badlogic.gdx.graphics.g2d.BitmapFont();
    private final com.badlogic.gdx.graphics.g2d.GlyphLayout hintLayout = new com.badlogic.gdx.graphics.g2d.GlyphLayout();
    private float hintClock = 0f;
    { hintFont.getData().setScale(0.5f); hintFont.setUseIntegerPositions(false); }

    /**
     * 靠近可交互的作物 / 树时：作物地块高亮 + 头顶按键提示文字。
     * 作物优先于树（和 E 键的交互优先级一致）。在世界 batch 内、玩家之后调用。
     */
    public void renderHints(SpriteBatch batch, Player player, float delta) {
        hintClock += delta;
        float px = player.getCenterX(), py = player.getCenterY();

        // 1) 最近的「可收获 / 需浇水」作物
        Crop best = null;
        float bestD2 = Balance.CROP_INTERACT_RADIUS * Balance.CROP_INTERACT_RADIUS;
        for (Crop c : cropManager.getCrops()) {
            if (!c.isMature() && c.isWatered()) continue;   // 无事可做
            float dx = px - (c.getX() + 8f), dy = py - (c.getY() + 8f);
            float d2 = dx * dx + dy * dy;
            if (d2 <= bestD2) { bestD2 = d2; best = c; }
        }
        if (best != null) {
            float pulse = 0.18f + 0.12f * (0.5f + 0.5f * com.badlogic.gdx.math.MathUtils.sin(hintClock * 6f));
            batch.setColor(1f, 1f, 0.6f, pulse);
            batch.draw(soilTex, best.getX(), best.getY(), 16, 16);
            batch.setColor(1f, 1f, 1f, 1f);
            drawHint(batch, best.isMature() ? "[E] Harvest" : "[Q] Water", best.getX() + 8f, best.getY() + 36f);
            return;
        }

        // 2) 附近的树
        Item held = player.Getbag().getSelectedItem();
        for (int i = trees.size - 1; i >= 0; i--) {
            TreeBase t = trees.get(i);
            if (!t.isNear(px, py)) continue;
            String hint = t.getHint(held);
            if (hint != null) {
                drawHint(batch, hint, t.getHintX(), t.getHintY());
                return;
            }
        }
    }

    private void drawHint(SpriteBatch batch, String text, float cx, float y) {
        hintLayout.setText(hintFont, text);
        float x = cx - hintLayout.width / 2f;
        hintFont.setColor(0f, 0f, 0f, 0.8f);
        hintFont.draw(batch, text, x + 1f, y - 1f);
        hintFont.setColor(1f, 1f, 0.7f, 1f);
        hintFont.draw(batch, text, x, y);
        hintFont.setColor(1f, 1f, 1f, 1f);
    }

    /** @return 是否真的砍了一下树（用于扣体力） */
    public boolean handleTreeInteraction(Player player) {
        for (int i = trees.size - 1; i >= 0; i--) {
            TreeBase tree = trees.get(i);
            if (tree.isNear(player.getCenterX(), player.getCenterY())) {
                Item held = player.Getbag().getSelectedItem();
                boolean chopped = held instanceof Axeitem && tree.canChop();
                boolean remove = tree.interact(held);
                if (remove) trees.removeIndex(i);
                return chopped;
            }
        }
        return false;
    }

    public void handleHarvest(Player player) {
        for (TreeBase tree : trees) {
            if (tree.isNear(player.getCenterX(), player.getCenterY()) && tree.canHarvest()) {
                tree.harvest();
                break;
            }
        }
    }

    /** @return 是否收获了作物或果实（用于扣体力） */
    public boolean handleInteract(Player player) {

    // 1️⃣ 先采作物
    if (cropManager.tryHarvest(player.getCenterX(), player.getCenterY())) {
        return true;
    }

    // 2️⃣ 再采树的果实（不是砍树）
    for (TreeBase tree : trees) {
        if (tree.isNear(player.getCenterX(), player.getCenterY()) && tree.canHarvest()) {
            tree.harvest();
            return true;
        }
    }
    return false;
}


/** @return 是否成功种下（用于扣体力） */
public boolean tryPlantAtHover(Player player) {
    if (!hoverValid) return false;

    var stack = player.Getbag().getSelected();
    if (stack == null || stack.Isempty()) return false;

    if (!(stack.Item instanceof SeedItem seed)) return false;

    Crop crop = seed.createCrop(hoverX, hoverY);

    boolean planted = cropManager.tryPlant(crop);
    if (planted) {
        stack.Decrease(1);
    }
    return planted;
}

/** 浇水（Q 键）。水资源系统接入点：player.tryConsumeWater()。@return 是否浇了水 */
public boolean tryWater(Player player) {
    if (!player.tryConsumeWater()) return false;
    return cropManager.tryWater(hoverValid, hoverX, hoverY, player.getCenterX(), player.getCenterY());
}

/** 跨天的世界部分：土壤变干 */
public void onNewDay() {
    cropManager.dryAll();
}




    public boolean canPlant(float x, float y) {
    for (Rectangle r : farmZones) {
        if (r.contains(x, y)) {
            return true;
        }
    }
    return false;
}

public void updateHoverTile(float tileX, float tileY, Player player) {

    // 5 格半径 = 80 像素（这里用方形范围，简单稳）
    float dx = Math.abs((player.getX()) - tileX);
    float dy = Math.abs((player.getY()) - tileY);

    if (dx > 80 || dy > 80) {
        hoverValid = false;
        return;
    }

    // 必须在 farmzone 内
    if (!canPlant(tileX, tileY)) {
        hoverValid = false;
        return;
    }

    hoverX = tileX;
    hoverY = tileY;
    hoverValid = true;
}


    public OrthogonalTiledMapRenderer getRenderer() {
        return mapRenderer;
    }

    public void spawnTestGold(float x, float y) {
        dropManager.Spawn(new DropCurrency(x, y, CurrencyType.GOLD, 10));
    }

}