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
    /** 已拍照片：拍摄对象 id → 照片记录（批3 照相机写入；同一对象只留第一张） */
    private final Map<String, PhotoRecord> photos = new LinkedHashMap<>();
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

    /** 某获取地点已拥有的件数（批4：集齐地点提示） */
    public int getOwnedCount(CollectLocation location) {
        int n = 0;
        for (String id : owned.keySet()) if (CollectibleCatalog.get(id).location == location) n++;
        return n;
    }

    public int getTotalCount(CollectLocation location) {
        int n = 0;
        for (CollectibleDef d : CollectibleCatalog.all()) if (d.location == location) n++;
        return n;
    }

    public boolean isLocationComplete(CollectLocation location) {
        return getOwnedCount(location) >= getTotalCount(location);
    }

    public boolean isCategoryComplete(CollectibleCategory category) {
        return getOwnedCount(category) >= getTotalCount(category);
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

    /** 只有 id、时间未知的照片（v2 存档迁移用）。@return 是否是新照片 */
    public boolean addPhoto(String subjectId) {
        return addPhoto(new PhotoRecord(subjectId, 0, 0f));
    }

    /**
     * 登记一张照片（照相机 / 读档）。空 id、已有同一对象的照片返回 false 不改状态。
     * order 缺省时按先后补。未知对象 id 也接受（批4/5 可能新增拍摄对象，旧程序不丢照片）。
     * @return 是否是新照片
     */
    public boolean addPhoto(PhotoRecord record) {
        if (record == null || record.subjectId == null || photos.containsKey(record.subjectId)) return false;
        if (record.order <= 0) record.order = photos.size() + 1;
        photos.put(record.subjectId, record);
        return true;
    }

    public boolean hasPhoto(String subjectId) {
        return photos.containsKey(subjectId);
    }

    public Set<String> getPhotos() {
        return Collections.unmodifiableSet(photos.keySet());
    }

    /** 照片记录，按拍摄顺序 */
    public List<PhotoRecord> getPhotoRecords() {
        return new ArrayList<>(photos.values());
    }

    /** 已拍的线索照片数（宝库线索，定版 3 张） */
    public int getCluePhotoCount() {
        int n = 0;
        for (PhotoSubject s : PhotoSubject.values()) if (s.clue && photos.containsKey(s.id)) n++;
        return n;
    }

    /** 3 张线索照片拍齐 → 宝库位置揭示 */
    public boolean isVaultRevealed() {
        return getCluePhotoCount() >= PhotoSubject.clueCount();
    }

    public DisplayLayout getDisplay() {
        return display;
    }

    /** 能摆进这个展位的候选：已拥有、还没展示、类型匹配；按获得顺序（批5 选择列表） */
    public List<CollectibleDef> getDisplayCandidates(DisplaySlot slot) {
        List<CollectibleDef> out = new ArrayList<>();
        for (String id : owned.keySet()) {
            CollectibleDef d = CollectibleCatalog.get(id);
            if (slot.accepts(d) && !display.isDisplayed(id)) out.add(d);
        }
        return out;
    }

    public void clear() {
        owned.clear();
        unseen.clear();
        photos.clear();
        display.clear();
    }
}
