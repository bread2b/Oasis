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

    /**
     * 存档格式版本。改格式时 +1，并在 load() 里补旧版本迁移。
     * v2（批2）：AcquisitionRecord 增加 order（获得序号）。v1 存档没有 order（读成 0），load 时按顺序补。
     */
    public static final int VERSION = 2;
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

            captureCollection(d, collection);

            String text = toJson(d);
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
            d = fromJson(file().readString("UTF-8"));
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

            applyCollection(d, collection);
            return true;
        } catch (Exception e) {
            Gdx.app.error("Save", "apply failed", e);
            backupBad();
            return false;
        }
    }

    // ---- 与 libGDX 文件系统/玩家无关的纯数据部分（headless 测试直接调用）----

    static void captureCollection(SaveData d, CollectionState collection) {
        d.collectibles = collection.getRecords().toArray(new AcquisitionRecord[0]);
        d.photos = collection.getPhotos().toArray(new String[0]);
        d.display = collection.getDisplay().toPlacements().toArray(new DisplayLayout.Placement[0]);
    }

    /** 清空并按存档重建收藏状态。v1 → v2：order 缺省为 0，由 add() 按读入顺序补；目录里没有的 id 丢弃。 */
    static void applyCollection(SaveData d, CollectionState collection) {
        collection.clear();
        if (d.collectibles != null) {
            for (AcquisitionRecord r : d.collectibles) {
                if (!collection.add(r) && Gdx.app != null) {
                    Gdx.app.log("Save", "skipped collectible record: " + (r == null ? "null" : r.collectibleId));
                }
            }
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
    }

    static String toJson(SaveData d) {
        Json json = newJson();
        return json.prettyPrint(json.toJson(d, SaveData.class));
    }

    /** 解析并校验版本；失败抛异常 */
    static SaveData fromJson(String text) {
        SaveData d = newJson().fromJson(SaveData.class, text);
        if (d == null) throw new IllegalStateException("empty save");
        if (d.version < 1 || d.version > VERSION) {
            throw new IllegalStateException("unsupported save version " + d.version);
        }
        return d;
    }

    private static void backupBad() {
        try {
            FileHandle f = file();
            if (f.exists()) f.copyTo(Gdx.files.external(PATH + ".bad"));
        } catch (Exception ignored) { }
    }
}
