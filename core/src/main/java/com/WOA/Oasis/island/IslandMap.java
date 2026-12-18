package com.WOA.Oasis.island;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Rectangle;

/**
 * 岛屿地图（批0 桩）。
 *
 * 现在只是一块 16px 网格的占位地面（两色棋盘，便于看出移动与相机跟随），地图边界即碰撞。
 * 批1 在此类上接 Tiled 地图（oasis_terrain 图集 + wangset）、区域划分（海滩/丛林/礁湖/悬崖/
 * 废弃建筑/房子/沉船/洞穴）、碰撞层与交互点；对外接口（尺寸、isBlocked、spawn、render）保持不变。
 */
public class IslandMap {

    public static final int TILE = 16;

    /** 占位地面配色：取自 oasis_palette_c 的 sand 色阶（FBD68C / F2C072 附近）。 */
    private static final Color GROUND_A = new Color(0xF2C072FF);
    private static final Color GROUND_B = new Color(0xE5A95CFF);

    private final int widthTiles;
    private final int heightTiles;

    public IslandMap(int widthTiles, int heightTiles) {
        this.widthTiles = widthTiles;
        this.heightTiles = heightTiles;
    }

    /** 批0 占位地图：120x80 格（1920x1280 px）。 */
    public static IslandMap placeholder() {
        return new IslandMap(120, 80);
    }

    public int getWidthTiles() { return widthTiles; }
    public int getHeightTiles() { return heightTiles; }
    public int getWidthPx() { return widthTiles * TILE; }
    public int getHeightPx() { return heightTiles * TILE; }

    /** 新开局出生点（像素，玩家左下角）。批1 改为房子门口。 */
    public int getSpawnX() { return getWidthPx() / 2; }
    public int getSpawnY() { return getHeightPx() / 2; }

    /**
     * 碰撞查询（世界像素矩形）。批0：只有地图边界。
     * 批1 起：水域/悬崖/建筑墙体；批3 起按已获得道具放行（攀爬绳 → 悬崖锚点，潜水装备 → 深水）。
     */
    public boolean isBlocked(Rectangle box) {
        return box.x < 0 || box.y < 0
                || box.x + box.width > getWidthPx()
                || box.y + box.height > getHeightPx();
    }

    public void update(float delta) {
        // 批1：水面动画帧、可交互物状态等
    }

    /** 在世界 batch（已设相机投影）内调用；只画相机可见范围。 */
    public void render(SpriteBatch batch, OrthographicCamera camera, Texture pixel) {
        float halfW = camera.viewportWidth * camera.zoom / 2f;
        float halfH = camera.viewportHeight * camera.zoom / 2f;
        int x0 = Math.max(0, (int) Math.floor((camera.position.x - halfW) / TILE));
        int y0 = Math.max(0, (int) Math.floor((camera.position.y - halfH) / TILE));
        int x1 = Math.min(widthTiles - 1, (int) Math.floor((camera.position.x + halfW) / TILE));
        int y1 = Math.min(heightTiles - 1, (int) Math.floor((camera.position.y + halfH) / TILE));

        for (int ty = y0; ty <= y1; ty++) {
            for (int tx = x0; tx <= x1; tx++) {
                batch.setColor(((tx + ty) & 1) == 0 ? GROUND_A : GROUND_B);
                batch.draw(pixel, tx * TILE, ty * TILE, TILE, TILE);
            }
        }
        batch.setColor(Color.WHITE);
    }
}
