package com.WOA.Oasis.collect;

/**
 * 照相机的拍摄对象（批3）。clue = 宝库线索照片（定版 3 张：洞穴壁画、瞭望塔全景、沉船铭牌），
 * 拍齐后揭示电台站宝库位置。其余是自由拍摄目标（野生动物 / 地标）。照片存档里存 {@link #id}。
 */
public enum PhotoSubject {
    CAVE_MURAL("cave_mural", "Cave mural", true, "Painted deep inside the dark cave"),
    TOWER_PANORAMA("tower_panorama", "Watchtower panorama", true, "The view from the cliff-top watchtower"),
    WRECK_NAMEPLATE("wreck_nameplate", "Wreck nameplate", true, "A brass plate in the shipwreck's cabin"),
    CRAB("crab", "Beach crab", false, "Scuttles along the south beach"),
    PARROT("parrot", "Scarlet parrot", false, "Perches above the jungle path"),
    RADIO_MAST("radio_mast", "Radio mast", false, "The old station's antenna"),
    HOUSE("house", "Your house", false, "Home sweet home");

    public final String id;
    public final String displayName;
    public final boolean clue;
    public final String hint;

    PhotoSubject(String id, String displayName, boolean clue, String hint) {
        this.id = id;
        this.displayName = displayName;
        this.clue = clue;
        this.hint = hint;
    }

    public static PhotoSubject byId(String id) {
        if (id == null) return null;
        for (PhotoSubject s : values()) if (s.id.equals(id)) return s;
        return null;
    }

    public static int clueCount() {
        int n = 0;
        for (PhotoSubject s : values()) if (s.clue) n++;
        return n;
    }
}
