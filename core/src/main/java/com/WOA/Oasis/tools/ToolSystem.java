package com.WOA.Oasis.tools;

import com.badlogic.gdx.math.GridPoint2;

import com.WOA.Oasis.collect.CollectibleCatalog;
import com.WOA.Oasis.collect.CollectionState;
import com.WOA.Oasis.collect.PhotoRecord;
import com.WOA.Oasis.collect.PhotoSubject;
import com.WOA.Oasis.interact.InteractionContext;
import com.WOA.Oasis.island.AreaId;
import com.WOA.Oasis.island.Critter;
import com.WOA.Oasis.island.IslandMap;
import com.WOA.Oasis.island.Landmark;
import com.WOA.Oasis.island.MoveAbilities;
import com.WOA.Oasis.island.World;

import java.util.ArrayList;
import java.util.List;

/**
 * 道具行为的核心逻辑（批3）：移动能力、金属探测器信号与挖掘、照相机取景与拍照、教程目标文字。
 * 不依赖 GL / 输入，GameScreen 与 headless 测试调用同一套代码。
 *
 * 交互类的行为（工具棚发探测器、攀爬、潜入沉船、进洞、开箱）在 interact.IslandInteractables，
 * 它们也只通过 {@link InteractionContext} 改状态。
 */
public final class ToolSystem {

    /** 探测器作用范围（世界像素）：10 格外没有信号 */
    public static final float DETECTOR_RANGE = 10f * IslandMap.TILE;
    /** 挖掘判定半径：脚底中心离埋藏格中心不超过这个距离（约一格内）才挖得到 */
    public static final float DIG_RADIUS = 14f;
    /** 信号到这个值就提示 “F: Dig” */
    public static final float DIG_READY_SIGNAL = 1f - DIG_RADIUS / DETECTOR_RANGE;

    /** 一个拍摄点：固定位置或跟着小动物走 */
    public static final class PhotoSpot {
        public final PhotoSubject subject;
        public final AreaId area;
        private final float x, y;
        private final Critter critter;
        public final float radius;

        PhotoSpot(PhotoSubject subject, AreaId area, float x, float y, Critter critter, float radius) {
            this.subject = subject;
            this.area = area;
            this.x = x;
            this.y = y;
            this.critter = critter;
            this.radius = radius;
        }

        public float xAt(float time) { return critter != null ? critter.xAt(time) : x; }
        public float yAt(float time) { return critter != null ? critter.yAt(time) : y; }
    }

    public enum DigOutcome { NO_DETECTOR, NOTHING, FOUND }

    public static final class DigResult {
        public final DigOutcome outcome;
        public final DigSite site;
        public final float signal;

        DigResult(DigOutcome outcome, DigSite site, float signal) {
            this.outcome = outcome;
            this.site = site;
            this.signal = signal;
        }
    }

    public enum PhotoOutcome { NO_CAMERA, NO_SUBJECT, ALREADY_TAKEN, NEW_PHOTO }

    public static final class PhotoResult {
        public final PhotoOutcome outcome;
        public final PhotoSubject subject;
        /** 这张照片让线索凑齐 3 张（宝库刚刚揭示） */
        public final boolean vaultJustRevealed;

        PhotoResult(PhotoOutcome outcome, PhotoSubject subject, boolean vaultJustRevealed) {
            this.outcome = outcome;
            this.subject = subject;
            this.vaultJustRevealed = vaultJustRevealed;
        }
    }

    private final World world;
    private final ToolBelt tools;
    private final CollectionState collection;
    private final ExplorationState exploration;
    private final List<PhotoSpot> photoSpots = new ArrayList<>();

    public ToolSystem(World world, ToolBelt tools, CollectionState collection, ExplorationState exploration, Critter[] critters) {
        this.world = world;
        this.tools = tools;
        this.collection = collection;
        this.exploration = exploration;

        IslandMap island = world.island();
        int T = IslandMap.TILE;
        // 线索：瞭望塔全景（站在崖顶塔下），沉船铭牌（舱室北墙），洞穴壁画（洞穴北墙）
        photoSpots.add(new PhotoSpot(PhotoSubject.TOWER_PANORAMA, AreaId.ISLAND,
                island.landmarkCenterX(Landmark.WATCHTOWER), island.landmarkCenterY(Landmark.WATCHTOWER), null, 72f));
        GridPoint2 plate = world.map(AreaId.WRECK).marker("nameplate");
        photoSpots.add(new PhotoSpot(PhotoSubject.WRECK_NAMEPLATE, AreaId.WRECK, (plate.x + 0.5f) * T, (plate.y + 0.5f) * T, null, 40f));
        GridPoint2 mural = world.map(AreaId.CAVE).marker("mural");
        photoSpots.add(new PhotoSpot(PhotoSubject.CAVE_MURAL, AreaId.CAVE, (mural.x + 0.5f) * T, (mural.y + 0.5f) * T, null, 40f));
        // 自由目标：电台天线、自己的房子、小动物
        photoSpots.add(new PhotoSpot(PhotoSubject.RADIO_MAST, AreaId.ISLAND, 63.5f * T, 58.5f * T, null, 64f));
        photoSpots.add(new PhotoSpot(PhotoSubject.HOUSE, AreaId.ISLAND,
                island.landmarkCenterX(Landmark.HOUSE_DOOR), island.landmarkCenterY(Landmark.HOUSE_DOOR), null, 72f));
        for (Critter c : critters) {
            PhotoSubject s = PhotoSubject.byId(c.id);
            if (s != null) photoSpots.add(new PhotoSpot(s, AreaId.ISLAND, 0, 0, c, 64f));
        }
    }

    public World world() { return world; }

    // ===================== 能力 =====================

    /** 道具 → 移动能力（不含宝库线索） */
    public static MoveAbilities abilitiesFor(ToolBelt tools) {
        return MoveAbilities.of(tools.has(ToolType.DIVING_GEAR), tools.has(ToolType.CLIMBING_ROPE), tools.has(ToolType.HEADLAMP));
    }

    /** 道具 + 线索照片 → 移动能力（批4：3 张线索照片拍齐 → 宝库门 Gate.CLUES 可过） */
    public static MoveAbilities abilitiesFor(ToolBelt tools, CollectionState collection) {
        return MoveAbilities.of(tools.has(ToolType.DIVING_GEAR), tools.has(ToolType.CLIMBING_ROPE), tools.has(ToolType.HEADLAMP),
                collection.isVaultRevealed(), false);
    }

    /** GameScreen#abilities 的基础（拖推车时 GameScreen 再套 {@link MoveAbilities#withCart()}） */
    public MoveAbilities abilities() {
        return abilitiesFor(tools, collection);
    }

    // ===================== 金属探测器 =====================

    /** 已挖过、且奖励（道具 + 收藏品）都已拥有 → 没有信号、挖不出东西 */
    public boolean isExhausted(DigSite s) {
        if (!exploration.isDug(s.id)) return false;
        if (s.tool != null && !tools.has(s.tool)) return false;
        for (String id : s.collectibles) {
            if (CollectibleCatalog.exists(id) && !collection.isOwned(id)) return false;
        }
        return true;
    }

    /** 当前场景里最近的未挖空埋藏点；没有返回 null */
    public DigSite nearestSite(AreaId area, float px, float py) {
        DigSite best = null;
        float bestD = Float.MAX_VALUE;
        for (DigSite s : DigSites.all()) {
            if (s.area != area || isExhausted(s)) continue;
            float d = dist(px, py, s.centerX(), s.centerY());
            if (d < bestD) { bestD = d; best = s; }
        }
        return best;
    }

    /** 信号强度：0（范围外）..1（正上方），随距离线性单调递减 */
    public static float signalForDistance(float d) {
        if (d >= DETECTOR_RANGE) return 0f;
        return Math.max(0f, 1f - d / DETECTOR_RANGE);
    }

    /** 当前位置的探测器信号（没有探测器 = 0） */
    public float signal(AreaId area, float px, float py) {
        if (!tools.has(ToolType.METAL_DETECTOR)) return 0f;
        DigSite s = nearestSite(area, px, py);
        return s == null ? 0f : signalForDistance(dist(px, py, s.centerX(), s.centerY()));
    }

    /**
     * 在 (px,py)（脚底中心）挖一下。挖中：记为已挖、发道具（ctx.grantTool）、发收藏品（ctx.acquire）。
     * 是否“手持探测器”由调用方判断（F 键 / E 键兜底），这里只要求拥有探测器。
     */
    public DigResult dig(AreaId area, float px, float py, InteractionContext ctx) {
        if (!tools.has(ToolType.METAL_DETECTOR)) return new DigResult(DigOutcome.NO_DETECTOR, null, 0f);
        DigSite s = nearestSite(area, px, py);
        float sig = signal(area, px, py);
        if (s == null || dist(px, py, s.centerX(), s.centerY()) > DIG_RADIUS) {
            return new DigResult(DigOutcome.NOTHING, null, sig);
        }
        exploration.markDug(s.id);
        if (s.tool != null) ctx.grantTool(s.tool);
        for (String id : s.collectibles) ctx.acquire(id, s.location.id, "Dug up with the Metal Detector");
        return new DigResult(DigOutcome.FOUND, s, sig);
    }

    // ===================== 照相机 =====================

    /** 取景：当前场景里范围内最近的拍摄对象；没有返回 null（不要求有相机，HUD 判断是否显示 F 提示） */
    public PhotoSpot photoTarget(AreaId area, float px, float py, float time) {
        PhotoSpot best = null;
        float bestD = Float.MAX_VALUE;
        for (PhotoSpot s : photoSpots) {
            if (s.area != area) continue;
            float d = dist(px, py, s.xAt(time), s.yAt(time));
            if (d <= s.radius && d < bestD) { bestD = d; best = s; }
        }
        return best;
    }

    public List<PhotoSpot> getPhotoSpots() {
        return photoSpots;
    }

    /** 拍照：有相机 + 有取景对象 → 存入相册（游戏内日期时间）。 */
    public PhotoResult takePhoto(AreaId area, float px, float py, float time, int day, float timeOfDay) {
        if (!tools.has(ToolType.CAMERA)) return new PhotoResult(PhotoOutcome.NO_CAMERA, null, false);
        PhotoSpot spot = photoTarget(area, px, py, time);
        if (spot == null) return new PhotoResult(PhotoOutcome.NO_SUBJECT, null, false);
        boolean before = collection.isVaultRevealed();
        if (!collection.addPhoto(new PhotoRecord(spot.subject.id, day, timeOfDay))) {
            return new PhotoResult(PhotoOutcome.ALREADY_TAKEN, spot.subject, false);
        }
        return new PhotoResult(PhotoOutcome.NEW_PHOTO, spot.subject, !before && collection.isVaultRevealed());
    }

    // ===================== 教程目标（最小版，按状态推导，不是任务系统）=====================

    public String objective() {
        if (!tools.has(ToolType.METAL_DETECTOR)) return "Get the Metal Detector from the tool shed (east of your house)";
        if (!tools.has(ToolType.CLIMBING_ROPE)) return "Sweep the beaches with the Detector (1) - dig (F) where the signal peaks";
        if (!tools.has(ToolType.DIVING_GEAR)) return "Climb the east cliff anchors (E) and search the watchtower";
        if (!tools.has(ToolType.HEADLAMP)) return "Dive to the west lagoon wreck - its hatch faces deep water";
        if (!tools.has(ToolType.CAMERA)) return "Light up the dark cave in the northwest (Headlamp: 4, F)";
        if (!collection.isVaultRevealed()) {
            return "Photograph the 3 clues: cave mural, tower view, wreck nameplate (" + collection.getCluePhotoCount()
                    + "/" + PhotoSubject.clueCount() + ")";
        }
        if (!exploration.hasFlag(ExplorationState.FLAG_VAULT_OPEN)) {
            return "Open the vault door inside the radio station (marked V on the map)";
        }
        if (collection.isComplete()) {
            int shown = collection.getDisplay().count();
            if (shown < collection.getTotalCount()) {
                return "Collection complete - 30/30! Put every find on display in your house (" + shown + "/"
                        + collection.getTotalCount() + ")";
            }
            return "Museum complete - all 30 treasures are on display. The island is yours!";
        }
        return "Find the rest of the island's treasures: " + collection.getOwnedCount() + "/" + collection.getTotalCount()
                + "  (Tab: codex hints, big finds need the hand cart)";
    }

    /** 目标链的一步（批6 操作说明面板 H 用）：标题、怎么做、是否已完成 */
    public record GoalStep(String title, String how, boolean done) {}

    /**
     * 完整目标链（批6）：工具棚 → 探测/挖掘 → 攀爬 → 潜水 → 头灯 → 拍线索 → 宝库 → 集齐 30 → 回家展示。
     * 按存档状态推导，和 {@link #objective()} 同一套判断；GL 无关，headless 可测。
     */
    public List<GoalStep> goalChain() {
        int clues = collection.getCluePhotoCount(), owned = collection.getOwnedCount(), total = collection.getTotalCount();
        int shown = collection.getDisplay().count();
        List<GoalStep> l = new ArrayList<>();
        l.add(new GoalStep("Tool shed: take the Metal Detector",
                "The shed is just east of your house. Walk up and press E.", tools.has(ToolType.METAL_DETECTOR)));
        l.add(new GoalStep("Detect & dig: find the Climbing Rope",
                "Select the Detector (1). Follow the meter along the beaches, press F to dig at the peak.",
                tools.has(ToolType.CLIMBING_ROPE)));
        l.add(new GoalStep("Climb: search the watchtower",
                "East cliff anchor (A on the map): E to climb. Open the crate at the tower for the Diving Gear.",
                tools.has(ToolType.DIVING_GEAR)));
        l.add(new GoalStep("Dive: explore the lagoon shipwreck",
                "Swim out to the wreck's hatch on its deep-water side, E to dive. Watch your oxygen.",
                tools.has(ToolType.HEADLAMP)));
        l.add(new GoalStep("Light: enter the dark cave",
                "Headlamp: 4 then F to switch it on. The cave (C) is in the northwest.", tools.has(ToolType.CAMERA)));
        l.add(new GoalStep("Photograph the 3 vault clues (" + clues + "/" + PhotoSubject.clueCount() + ")",
                "Camera: 5, F to snap. Cave mural, view from the tower, wreck nameplate. P = album.",
                collection.isVaultRevealed()));
        l.add(new GoalStep("Open the radio station vault",
                "The vault door (V) is inside the radio station compound.",
                exploration.hasFlag(ExplorationState.FLAG_VAULT_OPEN)));
        l.add(new GoalStep("Collect all 30 treasures (" + owned + "/" + total + ")",
                "Tab = codex with location hints. Big finds: hitch the hand cart (E) and haul them home.",
                collection.isComplete()));
        l.add(new GoalStep("Display your collection at home (" + shown + "/" + total + ")",
                "Enter your house, stand at an empty stand or wall hook and press E to place a find.",
                total > 0 && shown >= total));
        return l;
    }

    /** 目标链里第一个没完成的步骤序号（全部完成返回 size） */
    public static int currentStep(List<GoalStep> chain) {
        for (int i = 0; i < chain.size(); i++) if (!chain.get(i).done()) return i;
        return chain.size();
    }

    private static float dist(float ax, float ay, float bx, float by) {
        float dx = ax - bx, dy = ay - by;
        return (float) Math.sqrt(dx * dx + dy * dy);
    }
}
