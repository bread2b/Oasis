package com.WOA.Oasis.save;

import com.WOA.Oasis.collect.AcquisitionRecord;
import com.WOA.Oasis.collect.DisplayLayout;

/**
 * collectathon 存档的数据结构（public 字段 + 无参构造，供 libGDX Json 反射）。
 * 只存数据：收藏品/道具/照片都只存 id，贴图等运行时资源一律不进存档。
 * 改格式时 SaveManager.VERSION +1，并在 SaveManager.load 里补迁移。
 */
public class SaveData {
    public int version;

    // 玩家
    public int playerX, playerY;

    // 游戏内时间
    public int day;
    public float timeOfDay;

    // 道具（ToolType.name()）
    public String[] tools;
    public String selectedTool;

    // 收藏
    public AcquisitionRecord[] collectibles;
    public String[] photos;
    public DisplayLayout.Placement[] display;
}
