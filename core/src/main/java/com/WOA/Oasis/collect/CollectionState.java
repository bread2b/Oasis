package com.WOA.Oasis.collect;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 玩家的收藏进度：已获收藏品（含获取记录）、已拍照片、展示布局。
 * 收藏品是唯一件（每个 id 最多一条记录），不做堆叠/数量。
 */
public class CollectionState {

    private final Map<String, AcquisitionRecord> owned = new LinkedHashMap<>();
    /** 已拍照片的拍摄对象 id（动物/地标/壁画/铭牌），批3 照相机写入 */
    private final Set<String> photos = new LinkedHashSet<>();
    private final DisplayLayout display = new DisplayLayout();

    /** 刚获得、图鉴里还没看过的收藏品（只在运行时，不进存档） */
    private final Set<String> unseen = new LinkedHashSet<>();

    /**
     * 获取流程入口（批3/4 调用）：登记一件收藏品。
     * 未知 id、已拥有都返回 false 且不改任何状态。
     * @return 是否首次获得
     */
    public boolean acquire(String collectibleId, AcquisitionRecord record) {
        if (record == null || !CollectibleCatalog.exists(collectibleId)) return false;
        record.collectibleId = collectibleId;
        if (!add(record)) return false;
        unseen.add(collectibleId);
        return true;
    }

    /**
     * 登记记录（读档用，不标“新”）。拒绝：空记录、目录里没有的 id、重复。
     * order 缺省（v1 存档）时按获得先后补。
     * @return 是否新登记
     */
    public boolean add(AcquisitionRecord record) {
        if (record == null || !CollectibleCatalog.exists(record.collectibleId)
                || owned.containsKey(record.collectibleId)) return false;
        if (record.order <= 0) record.order = owned.size() + 1;
        owned.put(record.collectibleId, record);
        return true;
    }

    // ---- 查询 ----
    public int getTotalCount() {
        return CollectibleCatalog.size();
    }

    public int getOwnedCount(CollectibleCategory category) {
        int n = 0;
        for (String id : owned.keySet()) if (CollectibleCatalog.get(id).category == category) n++;
        return n;
    }

    public int getTotalCount(CollectibleCategory category) {
        return CollectibleCatalog.count(category);
    }

    public int getOwnedCount(Rarity rarity) {
        int n = 0;
        for (String id : owned.keySet()) if (CollectibleCatalog.get(id).rarity == rarity) n++;
        return n;
    }

    public int getTotalCount(Rarity rarity) {
        return CollectibleCatalog.count(rarity);
    }

    /** 完成度 0..1 */
    public float getCompletion() {
        return (float) owned.size() / CollectibleCatalog.size();
    }

    /** 完成度百分比，向下取整（只有全部集齐才是 100） */
    public int getCompletionPercent() {
        return owned.size() * 100 / CollectibleCatalog.size();
    }

    public boolean isComplete() {
        return owned.size() == CollectibleCatalog.size();
    }

    /** 已拥有的定义，按获得顺序 */
    public List<CollectibleDef> getOwnedDefs() {
        List<CollectibleDef> out = new ArrayList<>();
        for (String id : owned.keySet()) out.add(CollectibleCatalog.get(id));
        return out;
    }

    public boolean isUnseen(String collectibleId) {
        return unseen.contains(collectibleId);
    }

    public void markSeen(String collectibleId) {
        unseen.remove(collectibleId);
    }

    public boolean isOwned(String collectibleId) {
        return owned.containsKey(collectibleId);
    }

    public AcquisitionRecord getRecord(String collectibleId) {
        return owned.get(collectibleId);
    }

    public List<AcquisitionRecord> getRecords() {
        return new ArrayList<>(owned.values());
    }

    public int getOwnedCount() {
        return owned.size();
    }

    /** @return 是否是新照片 */
    public boolean addPhoto(String subjectId) {
        return subjectId != null && photos.add(subjectId);
    }

    public boolean hasPhoto(String subjectId) {
        return photos.contains(subjectId);
    }

    public Set<String> getPhotos() {
        return Collections.unmodifiableSet(photos);
    }

    public DisplayLayout getDisplay() {
        return display;
    }

    public void clear() {
        owned.clear();
        unseen.clear();
        photos.clear();
        display.clear();
    }
}
