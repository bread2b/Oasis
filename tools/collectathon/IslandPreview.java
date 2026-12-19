import com.WOA.Oasis.art.ArtPaths;
import com.WOA.Oasis.art.PropArt;
import com.WOA.Oasis.art.TileArt;
import com.WOA.Oasis.collect.CollectibleSpot;
import com.WOA.Oasis.collect.CollectibleSpots;
import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.Prop;
import com.WOA.Oasis.island.World;
import com.badlogic.gdx.math.GridPoint2;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 小岛场景预览图（批6）：用游戏本身的地图生成（IslandMap.generate，固定种子）与选块规则（TileArt / PropArt），
 * 在 Java2D 里离线拼出白天的主岛——地形图集、建筑、植被、地上的收藏品、手推车、出生点的玩家。
 * 静态近似：不画昼夜光照、水面起伏、代码绘制的小特效；藏在地下/箱子里/只在夜里或头灯下出现的收藏品不画。
 *
 * 输出：完整主岛 1x（1920x1280）+ 下方两张 2x 特写（家附近、东侧悬崖/瞭望塔），带标题条。
 * 用法（tools/collectathon/make_previews.sh 会编译并调用）：
 *   java -cp <core classes>:<gdx.jar>:<this dir classes> IslandPreview <core/assets 目录> <输出 png>
 */
public final class IslandPreview {

    private static final int T = IslandMap.TILE;

    private final File assets;
    private final Map<String, BufferedImage> cache = new HashMap<>();
    private BufferedImage atlas;

    private IslandPreview(File assets) {
        this.assets = assets;
    }

    private BufferedImage img(String rel) {
        return cache.computeIfAbsent(rel, r -> {
            try {
                File f = new File(assets, r);
                if (!f.isFile()) throw new IllegalStateException("missing asset: " + r);
                return ImageIO.read(f);
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
    }

    /** 世界坐标（y 向上，像素）→ 图像坐标（y 向下） */
    private interface Drawable {
        float sortY();
        void draw(Graphics2D g, int worldH);
    }

    private static void blit(Graphics2D g, BufferedImage im, float wx, float wy, int worldH) {
        g.drawImage(im, Math.round(wx), worldH - Math.round(wy) - im.getHeight(), null);
    }

    private BufferedImage cell(int idx) {
        return atlas.getSubimage((idx % TileArt.COLUMNS) * T, (idx / TileArt.COLUMNS) * T, T, T);
    }

    /** 白天的主岛，1 像素 = 1 世界像素 */
    BufferedImage renderIsland(World world) {
        IslandMap m = world.island();
        atlas = img(ArtPaths.TERRAIN);
        int w = m.getWidthPx(), h = m.getHeightPx();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        int[] buf = new int[12];
        for (int ty = 0; ty < m.getHeightTiles(); ty++) {
            for (int tx = 0; tx < m.getWidthTiles(); tx++) {
                blit(g, cell(TileArt.base(m, tx, ty, 0)), tx * T, ty * T, h);
                int n = TileArt.overlays(m, tx, ty, 0, buf);
                for (int i = 0; i < n; i++) blit(g, cell(buf[i]), tx * T, ty * T, h);
            }
        }

        List<Drawable> ents = new ArrayList<>();
        for (Prop p : m.getProps()) {
            PropArt.Placement pl = PropArt.of(p, false);
            BufferedImage im = img(pl.path);
            float px = p.tx * T, py = p.ty * T;
            float x = pl.centerX ? px + T / 2f - im.getWidth() / 2f : px + pl.dx;
            float y = py + pl.dy;
            ents.add(new Drawable() {
                public float sortY() { return p.sortY(); }
                public void draw(Graphics2D gg, int wh) { blit(gg, im, x, y, wh); }
            });
        }
        CollectibleSpots spots = CollectibleSpots.build(world);
        for (CollectibleSpot s : spots.in(AreaId.ISLAND)) {
            if (s.hidden || s.kind == CollectibleSpot.Kind.DIG || s.kind == CollectibleSpot.Kind.CHEST) continue;
            if (s.visibility != CollectibleSpot.Visibility.ALWAYS) continue;
            float x = s.tile.x * T, y = s.tile.y * T;
            final BufferedImage im;
            final float dx, dy, sortY;
            switch (s.kind) {
                case LARGE -> {
                    im = img(ArtPaths.collectibleLarge(s.collectibleId));
                    dx = Math.round(x + T / 2f - im.getWidth() / 2f); dy = y + 2 - 3; sortY = y;
                }
                case LADDER -> {
                    im = img(ArtPaths.collectibleWorld(s.collectibleId));
                    dx = x; dy = y; sortY = s.stand.y * T - 4f;
                }
                default -> {
                    im = img(ArtPaths.collectibleWorld(s.collectibleId));
                    dx = x; dy = y + 3; sortY = y;
                }
            }
            ents.add(new Drawable() {
                public float sortY() { return sortY; }
                public void draw(Graphics2D gg, int wh) {
                    gg.setColor(new Color(0, 0, 0, 70));
                    gg.fillRect(Math.round(dx + im.getWidth() / 2f - 5), wh - Math.round(dy) - 1, 10, 2);
                    blit(gg, im, dx, dy, wh);
                }
            });
        }
        GridPoint2 home = m.marker("cart_home");
        if (home != null) {
            BufferedImage cart = img(ArtPaths.CART);
            float cx = (home.x + 0.5f) * T, cy = (home.y + 0.5f) * T;
            ents.add(new Drawable() {
                public float sortY() { return cy - 6f; }
                public void draw(Graphics2D gg, int wh) { blit(gg, cart, cx - 16f, cy - 6f, wh); }
            });
        }
        BufferedImage player = img(ArtPaths.player("down", 0));
        float sx = m.getSpawnX(), sy = m.getSpawnY();
        ents.add(new Drawable() {
            public float sortY() { return sy; }
            public void draw(Graphics2D gg, int wh) {
                gg.setColor(new Color(0, 0, 0, 70));
                gg.fillRect(Math.round(sx) + 9, wh - Math.round(sy) - 2, 14, 3);
                blit(gg, player, sx, sy, wh);
            }
        });

        ents.sort((a, b) -> Float.compare(b.sortY(), a.sortY()));   // y 向上：远处（y 大）先画
        for (Drawable d : ents) d.draw(g, h);
        g.dispose();
        return out;
    }

    private static BufferedImage crop2x(BufferedImage src, int cx, int cy, int w, int h) {
        int x0 = Math.max(0, Math.min(src.getWidth() - w, cx - w / 2));
        int y0 = Math.max(0, Math.min(src.getHeight() - h, cy - h / 2));
        BufferedImage out = new BufferedImage(w * 2, h * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.drawImage(src.getSubimage(x0, y0, w, h), 0, 0, w * 2, h * 2, null);
        g.dispose();
        return out;
    }

    static Font uiFont(int style, int size) {
        for (String f : new String[]{"Noto Sans CJK SC", "Noto Sans SC", "WenQuanYi Micro Hei", "DejaVu Sans"}) {
            Font font = new Font(f, style, size);
            if (!"Dialog".equals(font.getFamily()) || "Dialog".equals(f)) return font;
        }
        return new Font(Font.SANS_SERIF, style, size);
    }

    static void label(Graphics2D g, String text, int x, int y, Font font, Color fg) {
        g.setFont(font);
        int w = g.getFontMetrics().stringWidth(text);
        g.setColor(new Color(16, 12, 20, 190));
        g.fillRect(x - 6, y - font.getSize() - 2, w + 12, font.getSize() + 10);
        g.setColor(fg);
        g.drawString(text, x, y);
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 2) {
            System.err.println("usage: IslandPreview <core/assets dir> <out.png>");
            System.exit(2);
        }
        System.setProperty("java.awt.headless", "true");
        IslandPreview p = new IslandPreview(new File(args[0]));
        World world = World.create();
        IslandMap m = world.island();
        BufferedImage island = p.renderIsland(world);

        int W = island.getWidth(), header = 56, gap = 8;
        int cw = (W - gap) / 4, ch = 272;                     // 每张特写 = 2 倍
        BufferedImage homeCrop = crop2x(island, m.getSpawnX() + 16, island.getHeight() - m.getSpawnY() - 40, cw, ch);
        GridPoint2 tower = m.landmarkTile(com.WOA.Oasis.island.Landmark.WATCHTOWER);
        BufferedImage towerCrop = crop2x(island, tower.x * T + 8, island.getHeight() - tower.y * T - 24, cw, ch);

        BufferedImage out = new BufferedImage(W, header + island.getHeight() + gap + ch * 2, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(22, 18, 28));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());
        g.setFont(uiFont(Font.BOLD, 26));
        g.setColor(new Color(255, 209, 122));
        g.drawString("OASIS · 热带复古像素小岛预览（批6）", 16, 37);
        g.setFont(uiFont(Font.PLAIN, 16));
        g.setColor(new Color(200, 196, 210));
        g.drawString("固定种子 " + IslandMap.DEFAULT_SEED + "，主岛 120×80 格 1:1，白天无光照；下方为 2 倍特写（≈游戏内 1280×720 窗口的缩放）",
                620, 36);
        g.drawImage(island, 0, header, null);
        int by = header + island.getHeight() + gap;
        g.drawImage(homeCrop, 0, by, null);
        g.drawImage(towerCrop, W - towerCrop.getWidth(), by, null);
        label(g, "特写：家 / 工具棚 / 手推车 / 出生点", 14, by + 28, uiFont(Font.BOLD, 18), Color.WHITE);
        label(g, "特写：东侧悬崖锚点 / 瞭望塔", W - towerCrop.getWidth() + 14, by + 28, uiFont(Font.BOLD, 18), Color.WHITE);
        g.dispose();

        File f = new File(args[1]);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        ImageIO.write(out, "png", f);
        System.out.println("island preview: " + f + " " + out.getWidth() + "x" + out.getHeight());
    }
}
