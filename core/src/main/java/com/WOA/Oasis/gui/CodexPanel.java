package com.WOA.Oasis.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;

import com.WOA.Oasis.collect.AcquisitionRecord;
import com.WOA.Oasis.collect.CollectLocation;
import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleCategory;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.Rarity;
import com.WOA.Oasis.tools.ToolType;

import java.util.ArrayList;
import java.util.List;

/**
 * 背包与收藏图鉴面板（Tab / I 打开）。
 *
 * 顶部：总完成度 + 进度条 + 类别页签（All + 8 类，各带进度）；左：收藏品网格；右：详情。
 * 已获：类别色块 + 首字母占位图标（批6 换 collectibles/&lt;id&gt;.png），稀有度边框；
 * 未获：剪影 "?" + 线索（locationHint，只给方向）。
 * 操作：方向键 / WASD 移动选择，Q/E（或 PgUp/PgDn）切换类别页签，Tab/I/Esc 关闭（由 GameScreen 处理）。
 * 没有贴图依赖，全部用 Pixel 色块 + 默认字体绘制。
 */
public class CodexPanel {

    private static final Color BG = new Color(0.10f, 0.08f, 0.12f, 0.92f);
    private static final Color BG_INNER = new Color(0.16f, 0.13f, 0.18f, 0.95f);
    private static final Color CELL_LOCKED = new Color(0.12f, 0.11f, 0.14f, 1f);
    private static final Color ACCENT = new Color(1.00f, 0.82f, 0.48f, 1f);   // 橙黄警示色
    private static final Color TEXT_DIM = new Color(0.70f, 0.68f, 0.72f, 1f);
    private static final Color NAME_STRIP = new Color(0.06f, 0.05f, 0.08f, 0.72f);

    private static final float CELL = 72f, GAP = 8f, DETAIL_W = 330f;

    /** 页签：0 = All，1..8 = 各类别 */
    private int filter = 0;
    private int selected = 0;
    private int scrollRow = 0;

    private final List<CollectibleDef> shown = new ArrayList<>();
    private int cols = 6, visibleRows = 4;

    private final GlyphLayout layout = new GlyphLayout();

    public CodexPanel() {
        rebuildList();
    }

    // ===================== 输入 =====================

    /** 面板打开时每帧调用；返回后选择/页签已更新，并把选中项标为“已看过”。 */
    public void handleInput(CollectionState collection) {
        int n = shown.size();
        if (pressed(Input.Keys.LEFT, Input.Keys.A)) selected = Math.max(0, selected - 1);
        if (pressed(Input.Keys.RIGHT, Input.Keys.D)) selected = Math.min(n - 1, selected + 1);
        if (pressed(Input.Keys.UP, Input.Keys.W) && selected - cols >= 0) selected -= cols;
        if (pressed(Input.Keys.DOWN, Input.Keys.S)) {
            if (selected + cols < n) selected += cols;
            else if (selected / cols < (n - 1) / cols) selected = n - 1;   // 下一行不满：落到最后一格
        }

        int tabs = CollectibleCategory.values().length + 1;
        if (pressed(Input.Keys.Q, Input.Keys.PAGE_UP)) setFilter((filter + tabs - 1) % tabs);
        if (pressed(Input.Keys.E, Input.Keys.PAGE_DOWN)) setFilter((filter + 1) % tabs);

        keepSelectionVisible();
        CollectibleDef sel = selectedDef();
        if (sel != null) collection.markSeen(sel.id);
    }

    private static boolean pressed(int k1, int k2) {
        return Gdx.input.isKeyJustPressed(k1) || Gdx.input.isKeyJustPressed(k2);
    }

    private void setFilter(int f) {
        filter = f;
        selected = 0;
        scrollRow = 0;
        rebuildList();
    }

    private void rebuildList() {
        shown.clear();
        if (filter == 0) shown.addAll(CollectibleCatalog.all());
        else shown.addAll(CollectibleCatalog.byCategory(CollectibleCategory.values()[filter - 1]));
    }

    private void keepSelectionVisible() {
        int row = selected / cols;
        if (row < scrollRow) scrollRow = row;
        if (row >= scrollRow + visibleRows) scrollRow = row - visibleRows + 1;
        int maxScroll = Math.max(0, (shown.size() + cols - 1) / cols - visibleRows);
        scrollRow = Math.max(0, Math.min(maxScroll, scrollRow));
    }

    public CollectibleDef selectedDef() {
        return selected >= 0 && selected < shown.size() ? shown.get(selected) : null;
    }

    // ===================== 绘制 =====================

    public void render(SpriteBatch batch, BitmapFont font, Texture px, CollectionState col, int sw, int sh) {
        float w = Math.min(980f, sw - 40f);
        float h = Math.min(600f, sh - 40f);
        float x = Math.round((sw - w) / 2f);
        float y = Math.round((sh - h) / 2f);
        float top = y + h;

        rect(batch, px, BG, x, y, w, h);
        rect(batch, px, ACCENT, x, top - 3, w, 3);

        // --- 标题 + 总进度 ---
        font.setColor(Color.WHITE);
        font.draw(batch, "COLLECTION", x + 16, top - 14);
        String total = col.getOwnedCount() + "/" + col.getTotalCount() + "  (" + col.getCompletionPercent() + "%)"
                + (col.isComplete() ? "  COMPLETE!" : "");
        layout.setText(font, total);
        font.setColor(ACCENT);
        font.draw(batch, total, x + w - 16 - layout.width, top - 14);
        float barW = w - 32;
        rect(batch, px, CELL_LOCKED, x + 16, top - 40, barW, 8);
        rect(batch, px, ACCENT, x + 16, top - 40, barW * col.getCompletion(), 8);

        // --- 类别页签 ---
        CollectibleCategory[] cats = CollectibleCategory.values();
        float tabW = barW / (cats.length + 1);
        float tabTop = top - 50, tabH = 38;
        for (int i = 0; i <= cats.length; i++) {
            float tx = x + 16 + i * tabW;
            boolean on = i == filter;
            Color cc = i == 0 ? ACCENT : categoryColor(cats[i - 1]);
            rect(batch, px, on ? BG_INNER : CELL_LOCKED, tx + 1, tabTop - tabH, tabW - 2, tabH);
            rect(batch, px, cc, tx + 1, tabTop - 3, tabW - 2, 3);
            if (on) rect(batch, px, cc, tx + 1, tabTop - tabH, tabW - 2, 2);
            String name = i == 0 ? "All" : cats[i - 1].displayName;
            int own = i == 0 ? col.getOwnedCount() : col.getOwnedCount(cats[i - 1]);
            int tot = i == 0 ? col.getTotalCount() : col.getTotalCount(cats[i - 1]);
            font.setColor(on ? Color.WHITE : TEXT_DIM);
            font.draw(batch, fit(font, name, tabW - 8), tx + 5, tabTop - 8);
            font.setColor(own == tot ? ACCENT : (on ? Color.WHITE : TEXT_DIM));
            font.draw(batch, own + "/" + tot, tx + 5, tabTop - 24);
        }

        // --- 网格区 / 详情区 ---
        float areaTop = tabTop - tabH - 10;
        float areaBottom = y + 30;
        float areaH = areaTop - areaBottom;
        float gridW = w - 32 - DETAIL_W - 12;
        cols = Math.max(1, (int) ((gridW + GAP) / (CELL + GAP)));
        visibleRows = Math.max(1, (int) ((areaH + GAP) / (CELL + GAP)));
        keepSelectionVisible();

        drawGrid(batch, font, px, col, x + 16, areaTop);
        drawDetail(batch, font, px, col, x + w - 16 - DETAIL_W, areaBottom, DETAIL_W, areaH);

        // --- 底部操作提示 ---
        font.setColor(TEXT_DIM);
        font.draw(batch, "Arrows/WASD: select    Q/E: category    P: photo album    Tab/I/Esc: close", x + 16, y + 20);
        font.setColor(Color.WHITE);
        batch.setColor(Color.WHITE);
    }

    private void drawGrid(SpriteBatch batch, BitmapFont font, Texture px, CollectionState col, float gx, float gTop) {
        int totalRows = (shown.size() + cols - 1) / cols;
        for (int i = 0; i < shown.size(); i++) {
            int row = i / cols - scrollRow;
            if (row < 0 || row >= visibleRows) continue;
            float cx = gx + (i % cols) * (CELL + GAP);
            float cy = gTop - (row + 1) * CELL - row * GAP;
            drawCell(batch, font, px, col, shown.get(i), cx, cy, i == selected);
        }
        if (totalRows > visibleRows) {
            font.setColor(TEXT_DIM);
            float ax = gx + cols * (CELL + GAP) - GAP + 6;
            if (scrollRow > 0) font.draw(batch, "^", ax, gTop - 4);
            if (scrollRow + visibleRows < totalRows) font.draw(batch, "v", ax, gTop - visibleRows * (CELL + GAP) + 14);
        }
    }

    private void drawCell(SpriteBatch batch, BitmapFont font, Texture px, CollectionState col,
                          CollectibleDef d, float cx, float cy, boolean sel) {
        boolean owned = col.isOwned(d.id);
        if (sel) rect(batch, px, ACCENT, cx - 3, cy - 3, CELL + 6, CELL + 6);
        if (owned) {
            rect(batch, px, rarityColor(d.rarity), cx, cy, CELL, CELL);
            rect(batch, px, dark(categoryColor(d.category)), cx + 2, cy + 2, CELL - 4, CELL - 4);
            Texture icon = Art.get().icon(d);
            if (icon != null) {   // 批6：32x32 正式图标 2 倍，名称压在底部半透明条上
                batch.setColor(Color.WHITE);
                batch.draw(icon, cx + 4, cy + 6, 64, 64);
                rect(batch, px, NAME_STRIP, cx + 2, cy + 2, CELL - 4, 17);
            } else {
                drawIconPlaceholder(batch, font, px, d, cx + 10, cy + 20, CELL - 20, 2.0f);
            }
            font.getData().setScale(0.75f);
            font.setColor(Color.WHITE);
            font.draw(batch, fit(font, d.name, CELL - 8), cx + 4, cy + 16);
            font.getData().setScale(1f);
            if (col.isUnseen(d.id)) {
                font.getData().setScale(0.7f);
                font.setColor(0.5f, 1f, 0.5f, 1f);
                font.draw(batch, "NEW", cx + 4, cy + CELL - 3);
                font.getData().setScale(1f);
            }
        } else {
            rect(batch, px, CELL_LOCKED, cx, cy, CELL, CELL);
            font.getData().setScale(2.0f);
            font.setColor(0.28f, 0.26f, 0.30f, 1f);
            drawCentered(batch, font, "?", cx, cy + CELL / 2f + 20, CELL);
            font.getData().setScale(1f);
            font.getData().setScale(0.75f);
            font.setColor(0.4f, 0.38f, 0.42f, 1f);
            font.draw(batch, "???", cx + 4, cy + 16);
            font.getData().setScale(1f);
        }
        if (d.large) {   // 大型标记
            rect(batch, px, ACCENT, cx + CELL - 14, cy + CELL - 14, 12, 12);
            font.getData().setScale(0.7f);
            font.setColor(0.1f, 0.08f, 0.12f, 1f);
            font.draw(batch, "L", cx + CELL - 11, cy + CELL - 3);
            font.getData().setScale(1f);
        }
        font.setColor(Color.WHITE);
    }

    /** 占位图标：类别色块 + 名称首字母（批6 起只在 iconPath 图片缺失时使用）。 */
    private void drawIconPlaceholder(SpriteBatch batch, BitmapFont font, Texture px, CollectibleDef d,
                                     float ix, float iy, float size, float letterScale) {
        rect(batch, px, categoryColor(d.category), ix, iy, size, size - 8);
        // 首个字母/数字；"1987 Handheld Camcorder" 之类取第一个字母，没有字母则取首字符
        char ch = d.name.charAt(0);
        for (int i = 0; i < d.name.length(); i++) {
            if (Character.isLetter(d.name.charAt(i))) { ch = d.name.charAt(i); break; }
        }
        font.getData().setScale(letterScale);
        font.setColor(Color.WHITE);
        drawCentered(batch, font, String.valueOf(Character.toUpperCase(ch)), ix, iy + (size - 8) / 2f + 9f * letterScale, size);
        font.getData().setScale(1f);
    }

    private void drawDetail(SpriteBatch batch, BitmapFont font, Texture px, CollectionState col,
                            float dx, float dy, float dw, float dh) {
        rect(batch, px, BG_INNER, dx, dy, dw, dh);
        CollectibleDef d = selectedDef();
        if (d == null) return;
        boolean owned = col.isOwned(d.id);
        float tx = dx + 12, tw = dw - 24;
        float ty = dy + dh - 12;

        // 图标 + 名称/稀有度/类别（批6：64 = 32x32 图标 2 倍）
        float icon = 64f;
        if (owned) {
            rect(batch, px, rarityColor(d.rarity), tx - 2, ty - icon - 2, icon + 4, icon + 4);
            Texture tex = Art.get().icon(d);
            if (tex != null) {
                rect(batch, px, dark(categoryColor(d.category)), tx, ty - icon, icon, icon);
                batch.setColor(Color.WHITE);
                batch.draw(tex, tx, ty - icon, icon, icon);
            } else {
                drawIconPlaceholder(batch, font, px, d, tx, ty - icon + 8, icon, 2.5f);
            }
        } else {
            rect(batch, px, CELL_LOCKED, tx - 2, ty - icon - 2, icon + 4, icon + 4);
            font.getData().setScale(2.5f);
            font.setColor(0.28f, 0.26f, 0.30f, 1f);
            drawCentered(batch, font, "?", tx, ty - icon / 2f + 18, icon);
            font.getData().setScale(1f);
        }
        float hx = tx + icon + 12, hw = tw - icon - 12;
        font.setColor(Color.WHITE);
        String title = owned ? d.name : "???";
        font.draw(batch, title, hx, ty - 2, 0, title.length(), hw, Align.left, true);
        font.setColor(rarityColor(d.rarity));
        font.draw(batch, d.rarity.label, hx, ty - 36);
        font.setColor(categoryColor(d.category));
        font.draw(batch, d.category.displayName, hx, ty - 54);
        ty -= icon + 14;

        if (d.large) {
            font.setColor(ACCENT);
            ty = text(batch, font, "LARGE - needs a cart to haul home", tx, ty, tw);
        }

        if (owned) {
            font.setColor(TEXT_DIM);
            ty = text(batch, font, "Model: " + d.model, tx, ty, tw);
            ty = text(batch, font, "Year: " + d.year + "    Condition: " + d.condition, tx, ty, tw);
            ty = text(batch, font, "Serial: " + d.serial, tx, ty, tw);
            ty -= 4;
            font.setColor(Color.WHITE);
            ty = text(batch, font, d.description, tx, ty, tw);
            ty -= 6;
            AcquisitionRecord r = col.getRecord(d.id);
            rect(batch, px, ACCENT, tx, ty + 2, tw, 1);
            ty -= 6;
            font.setColor(ACCENT);
            ty = text(batch, font, "ACQUISITION RECORD", tx, ty, tw);
            font.setColor(TEXT_DIM);
            if (r != null) {
                CollectLocation loc = CollectLocation.byId(r.locationId);
                ty = text(batch, font, "#" + r.order + "  -  " + r.formatTime(), tx, ty, tw);
                ty = text(batch, font, "Where: " + (loc != null ? loc.label : String.valueOf(r.locationId)), tx, ty, tw);
                text(batch, font, "How: " + r.method, tx, ty, tw);
            }
        } else {
            font.setColor(ACCENT);
            ty = text(batch, font, "CLUE", tx, ty, tw);
            font.setColor(Color.WHITE);
            ty = text(batch, font, d.locationHint, tx, ty, tw);
            ty -= 4;
            font.setColor(TEXT_DIM);
            ty = text(batch, font, "Area: " + d.location.label, tx, ty, tw);
            text(batch, font, "Needs: " + toolText(d), tx, ty, tw);
        }
        font.setColor(Color.WHITE);
    }

    /** "Metal Detector" / "Diving Gear + Headlamp" / "nothing special" */
    static String toolText(CollectibleDef d) {
        if (d.requiredTool == null && d.extraTool == null) return "nothing special";
        StringBuilder sb = new StringBuilder();
        for (ToolType t : new ToolType[] {d.requiredTool, d.extraTool}) {
            if (t == null) continue;
            if (sb.length() > 0) sb.append(" + ");
            sb.append(t.displayName);
        }
        return sb.toString();
    }

    // ===================== 小工具 =====================

    /** 自动换行绘制，返回下一行的 y */
    private float text(SpriteBatch batch, BitmapFont font, String s, float x, float y, float width) {
        GlyphLayout gl = font.draw(batch, s, x, y, 0, s.length(), width, Align.left, true);
        return y - gl.height - 5;
    }

    private void drawCentered(SpriteBatch batch, BitmapFont font, String s, float x, float baselineY, float width) {
        layout.setText(font, s);
        font.draw(batch, s, x + Math.round((width - layout.width) / 2f), baselineY);
    }

    /** 截断到 maxWidth（超出以 ".." 结尾） */
    private String fit(BitmapFont font, String s, float maxWidth) {
        layout.setText(font, s);
        if (layout.width <= maxWidth) return s;
        String t = s;
        while (t.length() > 1) {
            t = t.substring(0, t.length() - 1);
            layout.setText(font, t + "..");
            if (layout.width <= maxWidth) return t + "..";
        }
        return t;
    }

    private static void rect(SpriteBatch batch, Texture px, Color c, float x, float y, float w, float h) {
        batch.setColor(c);
        batch.draw(px, x, y, w, h);
        batch.setColor(Color.WHITE);
    }

    private static Color dark(Color c) {
        return new Color(c.r * 0.35f, c.g * 0.35f, c.b * 0.35f, 1f);
    }

    public static Color categoryColor(CollectibleCategory c) {
        return switch (c) {
            case ELECTRONICS -> new Color(0.35f, 0.55f, 0.80f, 1f);
            case VEHICLES -> new Color(0.85f, 0.45f, 0.25f, 1f);
            case LUXURY -> new Color(0.65f, 0.45f, 0.80f, 1f);
            case ANTIQUES -> new Color(0.72f, 0.55f, 0.30f, 1f);
            case NATURE -> new Color(0.35f, 0.68f, 0.40f, 1f);
            case PRO_GEAR -> new Color(0.72f, 0.72f, 0.30f, 1f);
            case ENTERTAINMENT -> new Color(0.88f, 0.40f, 0.62f, 1f);
            case SPECIAL -> new Color(0.40f, 0.78f, 0.85f, 1f);
        };
    }

    public static Color rarityColor(Rarity r) {
        return switch (r) {
            case COMMON -> new Color(0.72f, 0.72f, 0.74f, 1f);
            case RARE -> new Color(0.35f, 0.65f, 1.00f, 1f);
            case EPIC -> new Color(0.75f, 0.45f, 1.00f, 1f);
            case LEGENDARY -> new Color(1.00f, 0.75f, 0.20f, 1f);
        };
    }
}
