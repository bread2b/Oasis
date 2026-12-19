package com.WOA.Oasis.save;

import com.WOA.Oasis.collect.AcquisitionRecord;
import com.WOA.Oasis.collect.DisplayLayout;
import com.WOA.Oasis.collect.PhotoRecord;

/**
 * collectathon 存档的数据结构（public 字段 + 无参构造，供 libGDX Json 反射）。
 * 只存数据：收藏品/道具/照片都只存 id，贴图等运行时资源一律不进存档。
 * 改格式时 SaveManager.VERSION +1，并在 SaveManager.load 里补迁移。
 */
public class SaveData {
    public int version;

    // 玩家（area = AreaId.name()，v3 新增；缺省 = ISLAND）
    public String area;
    public int playerX, playerY;

    // 游戏内时间
    public int day;
    public float timeOfDay;

    // 道具（ToolType.name()）
    public String[] tools;
    public String selectedTool;
    /** 头灯开关（v3） */
    public boolean headlampOn;

    // 收藏
    public AcquisitionRecord[] collectibles;
    /** 照片的拍摄对象 id（v1/v2 的唯一照片字段；v3 仍写出，便于阅读） */
    public String[] photos;
    /** 照片记录：对象 + 游戏内拍摄时间 + 序号（v3） */
    public PhotoRecord[] photoLog;
    public DisplayLayout.Placement[] display;

    // 探索进度（v3）
    /** 已挖开的埋藏点 id */
    public String[] dugSites;
    /** 世界旗标（如 rope_fixed、vault_open） */
    public String[] flags;

    // 手推车（v4）：cartArea == null 表示存档里没有推车信息（v1–v3），读档时放回房子旁
    public String cartArea;
    /** 推车着地点中心（世界像素） */
    public float cartX, cartY;
    public boolean cartHitched;
    /** 车上的大型收藏品 id，null = 空车 */
    public String cartLoad;
}
