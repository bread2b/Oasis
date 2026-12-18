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

    /** @return 是否新获得（已拥有则忽略并返回 false） */
    public boolean add(AcquisitionRecord record) {
        if (record == null || record.collectibleId == null || owned.containsKey(record.collectibleId)) return false;
        owned.put(record.collectibleId, record);
        return true;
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
        photos.clear();
        display.clear();
    }
}
