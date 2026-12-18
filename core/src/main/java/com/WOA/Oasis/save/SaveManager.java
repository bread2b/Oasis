package com.WOA.Oasis.save;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;

import com.WOA.Oasis.Player;
import com.WOA.Oasis.collect.AcquisitionRecord;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.DisplayLayout;
import com.WOA.Oasis.island.GameClock;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.tools.ToolBelt;
import com.WOA.Oasis.tools.ToolType;

import java.util.ArrayList;
import java.util.List;

/**
 * collectathon 存档：单个 JSON 文件 ~/.oasis/collectathon-save.json（Gdx.files.external）。
 *
 * 与旧农场存档 ~/.oasis/save.json 完全独立：不读、不写、不删它。
 * 沿用旧 SaveManager 的做法：带 version；先写 .tmp 再覆盖，避免写一半崩溃；
 * 解析失败或版本过高时把原文件备份为 .bad 并按新开局处理。
 */
public final class SaveManager {

    /** 存档格式版本。改格式时 +1，并在 load() 里补旧版本迁移。 */
    public static final int VERSION = 1;
    public static final String PATH = ".oasis/collectathon-save.json";

    private SaveManager() {}

    private static FileHandle file() { return Gdx.files.external(PATH); }

    private static Json newJson() {
        Json json = new Json(JsonWriter.OutputType.json);
        json.setUsePrototypes(false);   // 默认值字段也写出，文件自描述
        json.setIgnoreUnknownFields(true);
        return json;
    }

    public static boolean exists() {
        return file().exists();
    }

    /** @return 是否写入成功 */
    public static boolean save(Player player, GameClock clock, ToolBelt tools, CollectionState collection) {
        try {
            SaveData d = new SaveData();
            d.version = VERSION;
            d.playerX = player.getX();
            d.playerY = player.getY();
            d.day = clock.getDay();
            d.timeOfDay = clock.getTimeOfDay();

            List<String> toolNames = new ArrayList<>();
            for (ToolType t : tools.getOwned()) toolNames.add(t.name());
            d.tools = toolNames.toArray(new String[0]);
            d.selectedTool = tools.getSelected() == null ? null : tools.getSelected().name();

            d.collectibles = collection.getRecords().toArray(new AcquisitionRecord[0]);
            d.photos = collection.getPhotos().toArray(new String[0]);
            d.display = collection.getDisplay().toPlacements().toArray(new DisplayLayout.Placement[0]);

            Json json = newJson();
            String text = json.prettyPrint(json.toJson(d, SaveData.class));
            FileHandle tmp = Gdx.files.external(PATH + ".tmp");
            tmp.writeString(text, false, "UTF-8");
            tmp.moveTo(file());
            return true;
        } catch (Exception e) {
            Gdx.app.error("Save", "save failed", e);
            return false;
        }
    }

    /**
     * 读档并写入各系统。先完整解析 + 校验版本，通过后才开始改状态。
     * @return 是否成功；失败时原文件备份为 collectathon-save.json.bad，调用方按新开局处理。
     */
    public static boolean load(Player player, IslandMap map, GameClock clock, ToolBelt tools, CollectionState collection) {
        SaveData d;
        try {
            d = newJson().fromJson(SaveData.class, file().readString("UTF-8"));
            if (d == null) throw new IllegalStateException("empty save");
            if (d.version < 1 || d.version > VERSION) {
                throw new IllegalStateException("unsupported save version " + d.version);
            }
        } catch (Exception e) {
            Gdx.app.error("Save", "load failed, backing up", e);
            backupBad();
            return false;
        }

        try {
            player.setPosition(d.playerX, d.playerY, map);
            clock.restore(d.day, d.timeOfDay);

            tools.clear();
            if (d.tools != null) {
                for (String name : d.tools) tools.grant(ToolType.byName(name));
            }
            tools.select(ToolType.byName(d.selectedTool));

            collection.clear();
            if (d.collectibles != null) {
                for (AcquisitionRecord r : d.collectibles) collection.add(r);
            }
            if (d.photos != null) {
                for (String p : d.photos) collection.addPhoto(p);
            }
            if (d.display != null) {
                for (DisplayLayout.Placement p : d.display) {
                    // 只允许展示已拥有的收藏品
                    if (p != null && collection.isOwned(p.collectibleId)) {
                        collection.getDisplay().place(p.slotId, p.collectibleId);
                    }
                }
            }
            return true;
        } catch (Exception e) {
            Gdx.app.error("Save", "apply failed", e);
            backupBad();
            return false;
        }
    }

    private static void backupBad() {
        try {
            FileHandle f = file();
            if (f.exists()) f.copyTo(Gdx.files.external(PATH + ".bad"));
        } catch (Exception ignored) { }
    }
}
