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
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.DisplaySlot;

import java.util.ArrayList;
import java.util.List;

/**
 * 收藏室展位面板（批5）。两种模式：
 * - PICK：空展位，列出“已获、未展示、类型匹配”的收藏品，W/S 选择，Enter/E 摆上；
 * - DETAIL：展位上已有摆件，显示完整详情（名称/类别/稀有度/型号/年份/成色/编号/描述/获取记录），Enter/E 取下。
 * Esc 关闭（由 GameScreen 统一处理）。面板自己不改游戏状态，只产生 {@link Request}，由 GameScreen 校验后执行。
 */
public class DisplayPanel {

    public enum Mode { PICK, DETAIL }

    /** 面板发出的操作请求 */
    public static final class Request {
        public enum Type { PLACE, TAKE_DOWN }

        public final Type type;
        public final String slotId;
        public final String collectibleId;

        Request(Type type, String slotId, String collectibleId) {
            this.type = type;
            this.slotId = slotId;
            this.collectibleId = collectibleId;
        }
    }

    private static final Color BG = new Color(0.10f, 0.08f, 0.12f, 0.94f);
    private static final Color BG_INNER = new Color(0.16f, 0.13f, 0.18f, 0.96f);
    private static final Color ACCENT = new Color(1.00f, 0.82f, 0.48f, 1f);
    private static final Color TEXT_DIM = new Color(0.70f, 0.68f, 0.72f, 1f);
    private static final float ROW = 26f, LIST_W = 300f;

    private Mode mode = Mode.PICK;
    private DisplaySlot slot;
    private final List<CollectibleDef> candidates = new ArrayList<>();
    private String detailId;
    private int selected, scroll, visibleRows = 10;
    private Request pending;
    private final GlyphLayout layout = new GlyphLayout();

    public void openPick(DisplaySlot slot, List<CollectibleDef> candidates) {
        this.mode = Mode.PICK;
        this.slot = slot;
        this.candidates.clear();
        this.candidates.addAll(candidates);
        this.detailId = null;
        this.selected = 0;
        this.scroll = 0;
        this.pending = null;
    }

    public void openDetail(DisplaySlot slot, String collectibleId) {
        this.mode = Mode.DETAIL;
        this.slot = slot;
        this.candidates.clear();
        this.detailId = collectibleId;
        this.pending = null;
    }

    public Mode getMode() { return mode; }

    public DisplaySlot getSlot() { return slot; }

    public CollectibleDef selectedDef() {
        return selected >= 0 && selected < candidates.size() ? candidates.get(selected) : null;
    }

    /** 取走（并清空）面板发出的请求；没有返回 null */
    public Request poll() {
        Request r = pending;
        pending = null;
        return r;
    }

    // ===================== 输入 =====================

    public void handleInput(CollectionState collection) {
        if (slot == null) return;
        boolean confirm = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.E)
                || Gdx.input.isKeyJustPressed(Input.Keys.SPACE);
        if (mode == Mode.PICK) {
            int n = candidates.size();
            if (up()) selected = Math.max(0, selected - 1);
            if (down()) selected = Math.min(n - 1, selected + 1);
            if (selected < scroll) scroll = selected;
            if (selected >= scroll + visibleRows) scroll = selected - visibleRows + 1;
            CollectibleDef sel = selectedDef();
            if (sel != null) {
                collection.markSeen(sel.id);
                if (confirm) pending = new Request(Request.Type.PLACE, slot.id, sel.id);
            }
        } else if (confirm && detailId != null) {
            pending = new Request(Request.Type.TAKE_DOWN, slot.id, detailId);
        }
    }

    private static boolean up() {
        return Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W);
    }

    private static boolean down() {
        return Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S);
    }

    // ===================== 绘制 =====================

    public void render(SpriteBatch batch, BitmapFont font, Texture px, CollectionState col, int sw, int sh) {
        if (slot == null) return;
        float w = Math.min(860f, sw - 40f), h = Math.min(520f, sh - 40f);
        float x = Math.round((sw - w) / 2f), y = Math.round((sh - h) / 2f), top = y + h;
        rect(batch, px, BG, x, y, w, h);
        rect(batch, px, ACCENT, x, top - 3, w, 3);

        font.setColor(Color.WHITE);
        font.draw(batch, mode == Mode.PICK ? "DISPLAY A FIND" : "ON DISPLAY", x + 16, top - 14);
        String where = slot.type.label + "  [" + slot.id + "]";
        layout.setText(font, where);
        font.setColor(ACCENT);
        font.draw(batch, where, x + w - 16 - layout.width, top - 14);

        float areaTop = top - 36, areaBottom = y + 30, areaH = areaTop - areaBottom;
        if (mode == Mode.PICK) {
            visibleRows = Math.max(1, (int) (areaH / ROW));
            float detailX = x + 16 + LIST_W + 12, detailW = w - 32 - LIST_W - 12;
            drawList(batch, font, px, x + 16, areaTop, areaH);
            CollectibleDef sel = selectedDef();
            rect(batch, px, BG_INNER, detailX, areaBottom, detailW, areaH);
            if (sel != null) drawDetail(batch, font, px, sel, col, detailX, areaBottom, detailW, areaH, false);
        } else {
            CollectibleDef d = CollectibleCatalog.get(detailId);
            rect(batch, px, BG_INNER, x + 16, areaBottom, w - 32, areaH);
            if (d != null) drawDetail(batch, font, px, d, col, x + 16, areaBottom, w - 32, areaH, true);
        }

        font.setColor(TEXT_DIM);
        font.draw(batch, mode == Mode.PICK
                ? "W/S: select    Enter/E: place here    Esc: cancel"
                : "Enter/E: take it down    Esc: close", x + 16, y + 20);
        font.setColor(Color.WHITE);
        batch.setColor(Color.WHITE);
    }

    private void drawList(SpriteBatch batch, BitmapFont font, Texture px, float lx, float top, float h) {
        rect(batch, px, BG_INNER, lx, top - h, LIST_W, h);
        if (candidates.isEmpty()) {
            font.setColor(TEXT_DIM);
            font.draw(batch, "Nothing to put here.", lx + 10, top - 14);
            font.draw(batch, slot.type == DisplaySlot.Type.LARGE
                    ? "Only big finds fit a floor plinth." : "Big finds need a floor plinth.", lx + 10, top - 34,
                    LIST_W - 20, Align.left, true);
            return;
        }
        for (int i = scroll; i < candidates.size() && i < scroll + visibleRows; i++) {
            CollectibleDef d = candidates.get(i);
            float ry = top - (i - scroll + 1) * ROW;
            if (i == selected) rect(batch, px, new Color(0.30f, 0.24f, 0.14f, 1f), lx + 2, ry, LIST_W - 4, ROW - 2);
            Texture icon = Art.get().world(d.id);
            if (icon != null) {
                batch.setColor(Color.WHITE);
                batch.draw(icon, lx + 4, ry + 4);
            } else {
                rect(batch, px, CodexPanel.categoryColor(d.category), lx + 6, ry + 5, 12, 14);
            }
            font.setColor(CodexPanel.rarityColor(d.rarity));
            font.draw(batch, fit(font, d.name, LIST_W - 40), lx + 26, ry + 18);
        }
        font.setColor(TEXT_DIM);
        if (scroll > 0) font.draw(batch, "^", lx + LIST_W - 14, top - 4);
        if (scroll + visibleRows < candidates.size()) font.draw(batch, "v", lx + LIST_W - 14, top - h + 16);
    }

    private void drawDetail(SpriteBatch batch, BitmapFont font, Texture px, CollectibleDef d, CollectionState col,
                            float dx, float dy, float dw, float dh, boolean withRecord) {
        float tx = dx + 12, tw = dw - 24, ty = dy + dh - 12;
        float icon = 64f;
        rect(batch, px, CodexPanel.rarityColor(d.rarity), tx - 2, ty - icon - 2, icon + 4, icon + 4);
        Texture tex = Art.get().icon(d);
        if (tex != null) {   // 批6：32x32 正式图标 2 倍
            rect(batch, px, BG_INNER, tx, ty - icon, icon, icon);
            batch.setColor(Color.WHITE);
            batch.draw(tex, tx, ty - icon, icon, icon);
        } else {
            rect(batch, px, CodexPanel.categoryColor(d.category), tx, ty - icon, icon, icon);
            font.getData().setScale(2.5f);
            font.setColor(Color.WHITE);
            layout.setText(font, String.valueOf(Character.toUpperCase(initial(d.name))));
            font.draw(batch, String.valueOf(Character.toUpperCase(initial(d.name))), tx + Math.round((icon - layout.width) / 2f), ty - 12);
            font.getData().setScale(1f);
        }

        float hx = tx + icon + 12, hw = tw - icon - 12;
        font.setColor(Color.WHITE);
        font.draw(batch, d.name, hx, ty - 2, 0, d.name.length(), hw, Align.left, true);
        font.setColor(CodexPanel.rarityColor(d.rarity));
        font.draw(batch, d.rarity.label, hx, ty - 36);
        font.setColor(CodexPanel.categoryColor(d.category));
        font.draw(batch, d.category.displayName + (d.large ? "  (large)" : ""), hx, ty - 54);
        ty -= icon + 14;

        font.setColor(TEXT_DIM);
        ty = text(batch, font, "Model: " + d.model, tx, ty, tw);
        ty = text(batch, font, "Year: " + d.year + "    Condition: " + d.condition, tx, ty, tw);
        ty = text(batch, font, "Serial: " + d.serial, tx, ty, tw);
        ty -= 4;
        font.setColor(Color.WHITE);
        ty = text(batch, font, d.description, tx, ty, tw);
        ty -= 6;
        if (withRecord || col.isOwned(d.id)) {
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
        }
        font.setColor(Color.WHITE);
    }

    private static char initial(String name) {
        for (int i = 0; i < name.length(); i++) if (Character.isLetter(name.charAt(i))) return name.charAt(i);
        return name.charAt(0);
    }

    private float text(SpriteBatch batch, BitmapFont font, String s, float x, float y, float width) {
        GlyphLayout gl = font.draw(batch, s, x, y, 0, s.length(), width, Align.left, true);
        return y - gl.height - 5;
    }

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
}
