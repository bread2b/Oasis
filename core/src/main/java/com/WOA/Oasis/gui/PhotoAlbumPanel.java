package com.WOA.Oasis.gui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;

import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.PhotoRecord;
import com.WOA.Oasis.collect.PhotoSubject;

import java.util.List;

/**
 * 相册面板（P 打开，批3 最小可用版）：上方是宝库线索清单（3 张），下方是已拍照片列表（序号、对象、线索标记、游戏内时间）。
 * 批5/6 再做带缩略图的正式相册页。
 */
public class PhotoAlbumPanel {

    private static final Color BG = new Color(0.10f, 0.08f, 0.12f, 0.92f);
    private static final Color BG_INNER = new Color(0.16f, 0.13f, 0.18f, 0.95f);
    private static final Color ACCENT = new Color(1.00f, 0.82f, 0.48f, 1f);
    private static final Color TEXT_DIM = new Color(0.70f, 0.68f, 0.72f, 1f);
    private static final Color GOOD = new Color(0.55f, 0.95f, 0.55f, 1f);

    public void render(SpriteBatch batch, BitmapFont font, Texture px, CollectionState col, boolean hasCamera, int sw, int sh) {
        float w = Math.min(760f, sw - 40f), h = Math.min(560f, sh - 40f);
        float x = Math.round((sw - w) / 2f), y = Math.round((sh - h) / 2f), top = y + h;
        rect(batch, px, BG, x, y, w, h);
        rect(batch, px, ACCENT, x, top - 3, w, 3);

        font.setColor(Color.WHITE);
        font.draw(batch, "PHOTO ALBUM", x + 16, top - 14);
        String count = col.getPhotos().size() + "/" + PhotoSubject.values().length + " subjects";
        font.setColor(ACCENT);
        font.draw(batch, count, x + w - 170, top - 14);

        // --- 线索 ---
        float ty = top - 46;
        rect(batch, px, BG_INNER, x + 16, ty - 92, w - 32, 96);
        font.setColor(ACCENT);
        font.draw(batch, "VAULT CLUES  " + col.getCluePhotoCount() + "/" + PhotoSubject.clueCount(), x + 28, ty - 6);
        float ly = ty - 28;
        for (PhotoSubject s : PhotoSubject.values()) {
            if (!s.clue) continue;
            boolean got = col.hasPhoto(s.id);
            rect(batch, px, got ? GOOD : TEXT_DIM, x + 30, ly - 10, 10, 10);
            if (!got) rect(batch, px, BG_INNER, x + 32, ly - 8, 6, 6);
            font.setColor(got ? Color.WHITE : TEXT_DIM);
            font.draw(batch, s.displayName + "   - " + s.hint, x + 50, ly);
            ly -= 20;
        }
        if (col.isVaultRevealed()) {
            font.setColor(GOOD);
            font.draw(batch, "All clues found: the vault is inside the radio station (V on the map)", x + 28, ty - 100);
        }

        // --- 照片列表 ---
        float listTop = ty - 128;
        font.setColor(TEXT_DIM);
        font.draw(batch, "#", x + 24, listTop);
        font.draw(batch, "Subject", x + 64, listTop);
        font.draw(batch, "Taken", x + w - 200, listTop);
        rect(batch, px, ACCENT, x + 16, listTop - 8, w - 32, 1);
        List<PhotoRecord> photos = col.getPhotoRecords();
        float rowY = listTop - 18;
        if (photos.isEmpty()) {
            font.setColor(TEXT_DIM);
            font.draw(batch, hasCamera ? "No photos yet. Hold the Camera (5) and press F near something interesting."
                    : "No camera yet. It is said to be somewhere deep in the dark cave.", x + 24, rowY);
        }
        int maxRows = (int) ((rowY - (y + 40)) / 22f) + 1;
        for (int i = 0; i < photos.size() && i < maxRows; i++) {
            PhotoRecord r = photos.get(i);
            PhotoSubject s = PhotoSubject.byId(r.subjectId);
            font.setColor(Color.WHITE);
            font.draw(batch, String.valueOf(r.order), x + 24, rowY);
            font.draw(batch, s != null ? s.displayName : r.subjectId, x + 64, rowY);
            if (s != null && s.clue) {
                font.setColor(ACCENT);
                font.draw(batch, "CLUE", x + 300, rowY);
            }
            font.setColor(TEXT_DIM);
            font.draw(batch, r.formatTime(), x + w - 200, rowY);
            rowY -= 22;
        }

        font.setColor(TEXT_DIM);
        font.draw(batch, "P/Esc: close", x + 16, y + 20);
        font.setColor(Color.WHITE);
        batch.setColor(Color.WHITE);
    }

    private static void rect(SpriteBatch batch, Texture px, Color c, float x, float y, float w, float h) {
        batch.setColor(c);
        batch.draw(px, x, y, w, h);
        batch.setColor(Color.WHITE);
    }
}
