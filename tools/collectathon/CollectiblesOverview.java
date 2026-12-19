import com.WOA.Oasis.art.ArtPaths;
import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.Rarity;
import com.WOA.Oasis.gui.CodexPanel;
import com.WOA.Oasis.tools.ToolType;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.List;

/**
 * 收藏品图鉴 / 资产总览图（批6）：30 件收藏品 32x32 图标（3 倍）按图鉴顺序 6×5 网格，带英文名、中文名、类别·稀有度·年份；
 * 下方一行是 5 件道具图标与 5 件大件的世界精灵，以及 16x16 世界版小图标条。数据直接来自 CollectibleCatalog（单一数据源）。
 * 用法：java -cp <core classes>:<gdx.jar>:<this dir classes> CollectiblesOverview <core/assets 目录> <输出 png>
 */
public final class CollectiblesOverview {

    private static final int COLS = 6, ICON = 96, CELL_W = 330, CELL_H = 150, PAD = 16, HEADER = 64;

    private static BufferedImage read(File assets, String rel) throws IOException {
        File f = new File(assets, rel);
        if (!f.isFile()) throw new IllegalStateException("missing asset: " + rel);
        return ImageIO.read(f);
    }

    private static Color awt(com.badlogic.gdx.graphics.Color c, float mul) {
        return new Color(Math.min(1f, c.r * mul), Math.min(1f, c.g * mul), Math.min(1f, c.b * mul));
    }

    private static void nearest(Graphics2D g, BufferedImage im, int x, int y, int scale) {
        g.drawImage(im, x, y, im.getWidth() * scale, im.getHeight() * scale, null);
    }

    private static String fit(FontMetrics fm, String s, int w) {
        if (fm.stringWidth(s) <= w) return s;
        while (s.length() > 1 && fm.stringWidth(s + "…") > w) s = s.substring(0, s.length() - 1);
        return s + "…";
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 2) {
            System.err.println("usage: CollectiblesOverview <core/assets dir> <out.png>");
            System.exit(2);
        }
        System.setProperty("java.awt.headless", "true");
        File assets = new File(args[0]);
        List<CollectibleDef> all = CollectibleCatalog.all();
        int rows = (all.size() + COLS - 1) / COLS;
        int W = PAD * 2 + COLS * CELL_W;
        int gridH = rows * CELL_H;
        int footer = 250;
        BufferedImage out = new BufferedImage(W, HEADER + gridH + footer, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setColor(new Color(22, 18, 28));
        g.fillRect(0, 0, out.getWidth(), out.getHeight());

        Font title = IslandPreview.uiFont(Font.BOLD, 26), name = IslandPreview.uiFont(Font.BOLD, 17),
             zh = IslandPreview.uiFont(Font.PLAIN, 16), small = IslandPreview.uiFont(Font.PLAIN, 13);
        g.setFont(title);
        g.setColor(new Color(255, 209, 122));
        g.drawString("OASIS · 收藏品图鉴总览 30/30（批6 热带复古像素）", PAD, 40);
        g.setFont(small);
        g.setColor(new Color(200, 196, 210));
        g.drawString("32×32 图标 3 倍显示；描边色 = 稀有度（灰 普通 / 蓝 稀有 / 紫 史诗 / 金 传说），底色 = 类别", PAD + 760, 38);

        for (int i = 0; i < all.size(); i++) {
            CollectibleDef d = all.get(i);
            int x = PAD + (i % COLS) * CELL_W, y = HEADER + (i / COLS) * CELL_H;
            g.setColor(new Color(34, 28, 42));
            g.fillRect(x + 4, y + 4, CELL_W - 8, CELL_H - 8);
            g.setColor(awt(CodexPanel.rarityColor(d.rarity), 1f));
            g.fillRect(x + 12, y + 18, ICON + 12, ICON + 12);
            g.setColor(awt(CodexPanel.categoryColor(d.category), 0.32f));
            g.fillRect(x + 15, y + 21, ICON + 6, ICON + 6);
            nearest(g, read(assets, ArtPaths.collectibleIcon(d)), x + 18, y + 24, 3);

            int tx = x + ICON + 34, tw = CELL_W - ICON - 44;
            g.setFont(small);
            g.setColor(new Color(150, 144, 160));
            g.drawString(String.format("#%02d", i + 1), tx, y + 30);
            g.setFont(name);
            g.setColor(Color.WHITE);
            g.drawString(fit(g.getFontMetrics(), d.name, tw), tx, y + 52);
            g.setFont(zh);
            g.setColor(new Color(255, 209, 122));
            g.drawString(fit(g.getFontMetrics(), d.nameZh, tw), tx, y + 76);
            g.setFont(small);
            g.setColor(awt(CodexPanel.categoryColor(d.category), 1.15f));
            g.drawString(fit(g.getFontMetrics(), d.category.displayName, tw), tx, y + 98);
            g.setColor(awt(CodexPanel.rarityColor(d.rarity), 1f));
            g.drawString(fit(g.getFontMetrics(), d.rarity.label + " · " + d.year + (d.large ? " · 大件" : ""), tw), tx, y + 118);
            g.setColor(new Color(150, 144, 160));
            g.drawString(fit(g.getFontMetrics(), d.requiredTool == null ? "无门控" : "需要 " + d.requiredTool.displayName, tw),
                    tx, y + 136);
        }

        // —— 底部：道具图标 / 大件精灵 / 16x16 世界版 ——
        int fy = HEADER + gridH + 12;
        g.setFont(name);
        g.setColor(new Color(255, 209, 122));
        g.drawString("5 道具图标（24×24，3 倍）", PAD, fy + 18);
        int x = PAD;
        for (ToolType t : ToolType.values()) {
            g.setColor(new Color(34, 28, 42));
            g.fillRect(x, fy + 30, 84, 84);
            nearest(g, read(assets, ArtPaths.tool(t)), x + 6, fy + 36, 3);
            g.setFont(small);
            g.setColor(Color.WHITE);
            g.drawString(t.slot + ". " + t.displayName, x, fy + 134);
            x += 128;
        }
        int lx = PAD + 5 * 128 + 24;
        g.setFont(name);
        g.setColor(new Color(255, 209, 122));
        g.drawString("大件世界精灵（2 倍，需手推车运输）", lx, fy + 18);
        for (CollectibleDef d : all) {
            if (!d.large) continue;
            BufferedImage im = read(assets, ArtPaths.collectibleLarge(d.id));
            g.setColor(new Color(64, 120, 74));
            g.fillRect(lx, fy + 30, 104, 84);
            nearest(g, im, lx + (104 - im.getWidth() * 2) / 2, fy + 30 + (84 - im.getHeight() * 2) / 2, 2);
            g.setFont(small);
            g.setColor(Color.WHITE);
            g.drawString(fit(g.getFontMetrics(), d.name, 112), lx, fy + 134);
            lx += 124;
        }
        g.setFont(name);
        g.setColor(new Color(255, 209, 122));
        g.drawString("世界 / 展台版 16×16（2 倍）", PAD, fy + 172);
        int wx = PAD;
        for (CollectibleDef d : all) {
            g.setColor(new Color(64, 120, 74));
            g.fillRect(wx, fy + 182, 40, 40);
            nearest(g, read(assets, ArtPaths.collectibleWorld(d.id)), wx + 4, fy + 186, 2);
            wx += 44;
            if (wx + 40 > W - PAD) break;
        }
        g.dispose();

        File f = new File(args[1]);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        ImageIO.write(out, "png", f);
        System.out.println("collectibles overview: " + f + " " + out.getWidth() + "x" + out.getHeight()
                + " (" + all.size() + " items, rarities " + Rarity.values().length + ")");
    }
}
