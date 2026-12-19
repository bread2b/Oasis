package com.WOA.Oasis.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;

import com.WOA.Oasis.art.ArtPaths;
import com.WOA.Oasis.art.TileArt;
import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectibleDef;
import com.WOA.Oasis.tools.ToolType;

import java.util.HashMap;
import java.util.Map;

/**
 * 批6 正式美术的共享贴图（和 {@link Pixel} 一样是进程级共享，MainGame 退出时 {@link #dispose()}）。
 * 路径全部来自 {@link ArtPaths}；文件缺失时对应的取值返回 null，调用方退回原来的色块占位绘制（不会崩）。
 */
public final class Art {

    private static Art instance;

    private final Map<String, Texture> textures = new HashMap<>();
    private final TextureRegion[] terrain;

    private Art() {
        Texture atlas = load(ArtPaths.TERRAIN);
        if (atlas != null) {
            terrain = new TextureRegion[TileArt.COLUMNS * TileArt.ROWS];
            for (int i = 0; i < terrain.length; i++) {
                terrain[i] = new TextureRegion(atlas, (i % TileArt.COLUMNS) * 16, (i / TileArt.COLUMNS) * 16, 16, 16);
            }
        } else {
            terrain = null;
        }
        for (CollectibleDef d : CollectibleCatalog.all()) {
            load(ArtPaths.collectibleIcon(d));
            load(ArtPaths.collectibleWorld(d.id));
            if (d.large) load(ArtPaths.collectibleLarge(d.id));
        }
        for (ToolType t : ToolType.values()) load(ArtPaths.tool(t));
    }

    public static Art get() {
        if (instance == null) instance = new Art();
        return instance;
    }

    public static void dispose() {
        if (instance == null) return;
        for (Texture t : instance.textures.values()) if (t != null) t.dispose();
        instance.textures.clear();
        instance = null;
    }

    /** 按路径取贴图（缓存；文件不存在返回 null） */
    public Texture tex(String path) {
        if (textures.containsKey(path)) return textures.get(path);
        return load(path);
    }

    private Texture load(String path) {
        Texture t = null;
        FileHandle f = Gdx.files.internal(path);
        if (f.exists()) {
            t = new Texture(f);
            t.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        } else {
            Gdx.app.log("Art", "missing asset " + path + " (placeholder drawing used)");
        }
        textures.put(path, t);
        return t;
    }

    /** 地形图集的一格；没有图集返回 null */
    public TextureRegion cell(int index) {
        return terrain == null || index < 0 || index >= terrain.length ? null : terrain[index];
    }

    public boolean hasTerrain() { return terrain != null; }

    public Texture icon(CollectibleDef d) { return d == null ? null : tex(ArtPaths.collectibleIcon(d)); }

    public Texture world(String id) { return id == null ? null : tex(ArtPaths.collectibleWorld(id)); }

    public Texture large(String id) { return id == null ? null : tex(ArtPaths.collectibleLarge(id)); }

    public Texture tool(ToolType t) { return tex(ArtPaths.tool(t)); }
}
