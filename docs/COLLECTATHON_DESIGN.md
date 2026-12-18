# Oasis 重做：开放世界像素寻宝沙盒 · 设计定版文档

> 状态：**定版**（批0，2026-12-18）。用户 Haichuan 已授权推翻旧农场玩法重做。
> 本文档中标注“定版”的内容后续批次直接执行，不自行更改；标注“建议”的内容由对应批次定稿。

---

## 1. 定位

- **类型**：开放世界像素寻宝沙盒（Open-world Collectathon Sandbox）。
- **风格**：现代热带复古像素风。加勒比海岛 + 1990–2000 年代电子/工业设计（米灰塑料外壳、LCD 段码、橙黄警示条、磁带/CRT 质感）。
- **三大特色**：
  1. 精致像素美术；
  2. 大量有独立用途的道具；
  3. 极强的收集欲与探索自由度。
- **灵魂句**：“卧槽，这东西我能不能弄回自己家？”

### 核心循环

```
自由探索 → 发现感兴趣物品 → 寻找获取方法 → 获得收藏品/新道具
   ↑                                             ↓
再探索 ← 获得新探索能力 ← 收藏 / 展示 / 使用 / 交易
```

- 获取方式以 **A 探索寻宝** + **D 高自由度工具/环境交互** 为主。
- **不做**：种田、复杂经济、NPC 社会、多人联机、战斗。（“交易”在第一版仅指可能的简单以物换物/出售重复品，不做市场与价格系统。）

### 第一版规模（定版）

| 内容 | 数量 |
|---|---|
| 岛屿 | 1 座小岛 |
| 自己的房子 | 1 间（含工具棚、私人博物馆/收藏室） |
| 功能性道具 | 5 种 |
| 收藏品 | 30 件（8 类，其中大型 5 件） |
| 隐藏探索地点 | 5 个 |
| 展示系统 | 实体收藏展示（收藏品以实物摆放在收藏室） |
| 运输 | 大型物品用手推车拖运回家（批4） |

---

## 2. 5 种功能性道具与门控链（定版）

每种道具都必须**真实改变可达区域或获取方式**，不是数值加成。

| # | 道具 | 获取地点 | 作用（真实改变） | 解锁出的下一件 |
|---|---|---|---|---|
| 1 | **金属探测器** Metal Detector | 房子工具棚（教程起点） | 靠近埋藏点时 UI 显示信号强度；在信号最强处挖出地下埋藏物 | 海滩棕榈树下的埋藏保险箱 → **攀爬绳** |
| 2 | **攀爬绳** Climbing Rope | 埋藏保险箱 | 在悬崖锚点处可攀爬上崖顶 | 崖顶废弃瞭望塔，塔顶木箱 → **潜水装备** |
| 3 | **潜水装备** Diving Gear | 瞭望塔木箱 | 可进入深水/礁湖游泳，潜入沉船舱室 | 沉船 → **头灯** |
| 4 | **头灯** Headlamp | 沉船舱室 | 进入黑暗洞穴（无头灯时洞内全黑，被劝退/无法深入）；夜间照明 | 洞穴深处 → **照相机** |
| 5 | **照相机** Camera | 黑暗洞穴深处 | 拍摄野生动物/地标/壁画，照片本身进图鉴 | 拍齐关键线索照片（洞穴壁画 + 瞭望塔全景 + 沉船铭牌）→ 揭示**最终隐藏宝库**位置 |

门控链：`探测器 → 绳 → 潜水 → 头灯 → 相机 → 宝库`。
补充规则：
- 沉船舱室内有暗处，首次潜入（还没头灯）只能拿到头灯与明处物品；拿到头灯后回来才能拿全（回访动机）。
- 道具永久拥有，不消耗、不可丢弃；热键 1–5 对应上表顺序；未获得的道具不能选中。

---

## 3. 5 个隐藏探索地点（定版）

| # | 地点 | 门槛道具 | 内容 |
|---|---|---|---|
| 1 | 海滩棕榈树下的埋藏缓存 | 金属探测器 | 埋藏保险箱（攀爬绳）+ 埋藏收藏品 |
| 2 | 崖顶废弃瞭望塔 | 攀爬绳 | 塔顶木箱（潜水装备）；全景是照相机关键线索之一 |
| 3 | 礁湖沉船舱室 | 潜水装备（舱内暗处需头灯拿全） | 头灯、沉船铭牌（相机线索）、沉船类收藏品 |
| 4 | 瀑布/礁湖后的黑暗洞穴 | 头灯 | 照相机、洞穴壁画（相机线索）、自然类收藏品 |
| 5 | 丛林废弃电台站与壁画宝库 | 照相机线索 | 最终宝库，高稀有度收藏品 |

---

## 4. 30 件收藏品（定版）

稀有件需带：**型号 / 年份 / 成色 / 编号 / 获取记录**（获取记录 = 地点、方式、游戏内日期时间，由系统自动生成）。

| 类别 | 件数 | 收藏品 |
|---|---|---|
| 电子设备 Electronics | 4 | 1987 掌上摄像机、复古掌上游戏机、磁带随身听、迷你 CRT 电视 |
| 交通工具 Vehicles | 3 | 复古踏板摩托车（大型）、摩托艇（大型）、老式飞机螺旋桨（大型） |
| 奢侈品 Luxury | 4 | 机械腕表、珍珠项链、限量球鞋、金质钢笔 |
| 古董 Antiques | 4 | 西班牙金币、航海图、青铜雕像（大型）、星盘 |
| 自然收藏 Natural Finds | 4 | 祖母绿原石、菊石化石、稀有蝴蝶标本、金色海螺 |
| 专业装备 Pro Gear | 3 | 黄铜潜水头盔、夜视单筒镜、声呐探测仪 |
| 娱乐物品 Entertainment | 4 | 黑胶唱片、电吉他、街机柜（大型）、电影海报筒 |
| 特殊收藏 Special | 4 | 陨石碎片、沉船船钟、实验性气象装置、水晶头骨 |

**大型物品共 5 件**：复古踏板摩托车、摩托艇、老式飞机螺旋桨、青铜雕像、街机柜。不能放进背包，必须用手推车拖运回家（批4）。

### 收藏品分布（批2 定稿；批4 按此摆放）

数据在 `collect/CollectibleCatalog`（每件的 `location`/`method`/`locationHint`/`requiredTool`/`extraTool`），地点枚举在 `collect/CollectLocation`。
统计：**无门控 11 件（37%）**，门控 19 件（探测器 4 / 绳 4 / 潜水 5 / 头灯 3 / 相机线索 3）；5 个隐藏地点各 ≥3 件；稀有度 Common 7 / Rare 13 / Epic 7 / Legendary 3。
`extraTool`：沉船暗舱的两件（星盘、潜水头盔）除潜水外还要头灯（回访动机，见第 2 节补充规则）。

| 地点（`CollectLocation`） | 区域 / 门控 | 收藏品（稀有度） |
|---|---|---|
| 房子周边 `house_yard` | 草地 / 无 | 黑胶唱片（C） |
| 海滩 `beach` | 海滩 / 无 | 机械腕表（C）、金色海螺（C） |
| 沙丘埋藏点 `dune_dig` | 海滩·草地 / 探测器 | 复古掌上游戏机（R） |
| **埋藏缓存** `beach_cache`（隐藏地点1） | 海滩棕榈 / 探测器 | 磁带随身听（R）、金质钢笔（R）、西班牙金币（R） |
| 丛林 `jungle` | 丛林 / 无，仅夜间出现 | 稀有蝴蝶标本（R） |
| 坠机点 `crash_site` | 丛林 / 无 | 老式飞机螺旋桨（E，**大型**） |
| 陨坑 `crater` | 丛林 / 无 | 陨石碎片（E） |
| 车库遗迹 `ruins_garage` | 废弃建筑区 / 无 | 复古踏板摩托车（R，**大型**）、街机柜（R，**大型**） |
| 废弃大厅 `ruins_hall` | 废弃建筑区 / 无 | 迷你 CRT 电视（C）、电吉他（C） |
| 礁湖码头 `lagoon_dock` | 礁湖浅水 / 无 | 摩托艇（R，**大型**） |
| **瞭望塔** `watchtower`（隐藏地点2） | 崖顶 / 攀爬绳 | 航海图（E）、夜视单筒镜（R）、实验性气象装置（E）、电影海报筒（C） |
| **沉船** `shipwreck`（隐藏地点3） | 礁湖深水 / 潜水装备 | 沉船船钟（R）、珍珠项链（E）、限量球鞋（R）；暗舱（+头灯）：星盘（E）、黄铜潜水头盔（R） |
| **洞穴** `cave`（隐藏地点4） | 西北洞穴 / 头灯 | 菊石化石（C）、祖母绿原石（E）、水晶头骨（L） |
| **电台站宝库** `radio_vault`（隐藏地点5） | 电台站 / 相机线索 | 1987 掌上摄像机（L）、声呐探测仪（R）、青铜雕像（L，**大型**） |

相对批0 建议表的调整：金币移入埋藏缓存（缓存凑够 3 件）；磁带随身听/金质钢笔留缓存；航海图、星盘按“塔 4 件+沉船 5 件”重排；蝴蝶定为“夜间出现、无需相机”（保持无门控）；电吉他/CRT 电视放废弃大厅，街机柜放车库；新增沙丘埋藏点（游戏机）让探测器在缓存之外就有用武之地。大型 5 件分布在坠机点/车库×2/码头/宝库 4 个不同区域。

---

## 5. 地图区域规划（批1 定稿）

**尺寸**：120×80 格 × 16px = 1920×1280 px（沿用批0 骨架，不用建议的 160×100）。**坐标**：格坐标原点在西南角，y 向上，下文均为 (x,y) 格。程序化生成、固定种子 `IslandMap.DEFAULT_SEED`（海岸线由噪声扰动，区域/建筑位置是固定常量，见 `IslandGenerator` 顶部），每次启动完全一致。

```
 y=80                         N
      ┌──────────────────────────────────────────────────────┐
      │        ·海· ·岸·                                       │
  65  │      ┌洞穴岩丘 C┐              ╔═崖壁环═══════════╗     │
      │      │(36-47,58-63)           ║  崖顶高地(PLATEAU)║     │
  55  │      └─入口(41,58)             ║   瞭望塔 T(89,38)  ║     │
      │            废弃建筑区(52-74,47-63)  ║                  ║     │
  50  │            电台站 R(55-66,53-59)    ║                  ║     │
      │            车库遗迹(69-74,49-52)    ║                  ║     │
  38  │  礁湖(西海湾)                        ║                  ║     │
 W    │  深水核心 · 沉船 W(20-25,37-39)       ╚═══▓▓▓═══════════╝     │ E
      │  浅水环     丛林(中部, 密林团+小径)      锚点 A(89-91,27-29)    │
  24  │ 海滩·          ···小径···················→ 锚点前(90,26)      │
  18  │          草地: 房子(57-61,18-22) 工具棚(64-66,18-19)           │
  16  │               ★出生点(59,16)  门(59,17)                      │
  12  │   海滩 ── 棕榈树埋藏缓存 B(46,≈12) ── 海滩                    │
      └──────────────────────────────────────────────────────┘
 x=0                         S                              x=120
```

### 区域（`Region`）与相对位置

| 区域 | 位置 | 通行规则 |
|---|---|---|
| 海滩 BEACH | 环岛，距水 ≤3 格的陆地（崖壁处无沙滩）；南岸最宽，棕榈 | 自由 |
| 草地 MEADOW | 岛南部、海滩后方的椭圆（中心 (61,22)，半径 15×9）；房子、工具棚、门前小路 | 自由 |
| 丛林 JUNGLE | 岛中部与西北/东南的其余陆地；草地 + 密林团（`JUNGLE` 瓦片阻挡）+ 树（树干阻挡）+ 岩石；`PATH` 小径贯穿 | 自由，沿小径走最顺 |
| 礁湖 LAGOON | 西侧海湾：椭圆中心 (20,38) 半径 12.5×12，向西敞口通外海；深水核心中心 (13.5,38) 半径 7.5×6.5，其余为浅水 | 浅水可涉水（减速）；深水 = 潜水门控 |
| 崖顶高地 HIGHLAND | 东侧椭圆中心 (90,46) 半径 15×19（x 75–105, y 27–65）；外环 ~3 格为崖壁 `CLIFF`，里面是 `PLATEAU` | 攀爬绳门控：唯一入口是南壁锚点 |
| 废弃建筑 RUINS | 岛中北部矩形 (52–74, 47–63)：电台站（墙 55–66 × 53–59，南墙 (60–61,53) 开门，另有三处塌口）、门前水泥地、车库遗迹（69–74 × 49–52）、桅杆 | 自由；最终宝库入口批4 在电台站内加（需照相机线索） |
| 洞穴 CAVE | 西北矩形 (34–49, 55–66)，中间是岩丘 ROCK (36–47,58–63) | 入口 (41–42,58–59) 的 `CAVE_ENTRANCE`：头灯门控（批4 做内景） |
| 外海 OCEAN | 其余水面：距陆 ≤2 格浅水，之外深水 | 深水门控；地图边界即外海 |

### 地标（`Landmark`，坐标 = `landmarkTile`；`approachTile` = 玩家站的位置）

| 地标 | 地标格 | 站位 | 门控 | 备注 |
|---|---|---|---|---|
| HOUSE_DOOR | (59,17) | (59,16) = **出生点** | 无 | 房子占地 (57–61, 18–20)，贴图 5×5 格含屋顶；批5 内景 |
| TOOL_SHED | (65,17) | (65,16) | 无 | 占地 (64–66, 18–19)，色块占位；批3 在此发放探测器 |
| BEACH_CACHE | (46,12) | (46,11) 棕榈南侧 | 无 | 埋藏缓存（探测器），批4 挂内容；本批只有一棵特殊位置的棕榈，无交互 |
| CLIFF_ANCHOR | (90,28)（锚点 x 89–91, y 27–29 共 3×3） | (90,26) | **CLIMB** | 攀爬绳（批3） |
| WATCHTOWER | (90,38) | (90,37) 在崖顶 | **CLIMB**（经锚点） | 占地 (89–91, 38–39)，塔身约 7 格高；塔顶木箱批4 |
| SHIPWRECK | (23,38) | (27,38) 礁湖浅水 | **DIVE**（舱内） | 船体占地 (20–25, 37–39) 跨在深水核心东缘与浅水之间；站在浅水就能“看到”它，下潜（批3/4）才能进舱 |
| CAVE_ENTRANCE | (41,58) | (41,57) | **LIGHT** | |
| RADIO_STATION | (60,55) | (60,55) 站内 | 无（宝库需线索，批4） | |

门控链在地理上的走向：出生点（南）→ 海滩缓存（南岸，探测器）→ 东侧锚点/崖顶（绳）→ 西侧礁湖沉船（潜水）→ 西北洞穴（头灯）→ 中北电台站（线索）。玩家从出生点不借助任何道具就能到达所有非门控区域（见下“碰撞与门控接口”与批1 headless 验证）。

### 地形类型（`TileType`）

`DEEP_WATER` `SHALLOW_WATER` `SAND` `GRASS` `JUNGLE`（密林，阻挡）`CLIFF` `CLIFF_ANCHOR` `PLATEAU` `ROCK` `PATH` `FLOOR`（电台站/车库水泥地）`WALL`（遗迹墙）`CAVE_ENTRANCE`。批3 内景新增：`CAVE_FLOOR`（洞穴地面）`DECK`（沉船甲板）`DARK_DECK`（暗舱，需头灯）`HULL`（船壳，阻挡）。树干、房子、沉船、塔、装饰箱桶等“物体占地”不是地形，用 `IslandMap.isSolid` 单独标记。

### 碰撞与门控接口（批1 实现，批3 接道具）

- `IslandMap.isWalkable(tx,ty[, MoveAbilities])`、`isBlocked(Rectangle[, MoveAbilities])`：深水需 `canDive`，`CLIFF_ANCHOR` 需 `canClimb`，`DARK_DECK`（沉船暗舱，批3）需 `canSeeDark`，物体占地始终阻挡；`CLIFF/ROCK/WALL/JUNGLE/CAVE_ENTRANCE/HULL` 任何能力都不能走。
- `IslandMap.gateAt(tx,ty)` → `Gate{NONE, DIVE, CLIMB, LIGHT}`：描述地形需要哪种能力（`PLATEAU` 也是 CLIMB，因为只能经锚点到达；`CAVE_ENTRANCE`、`DARK_DECK` 是 LIGHT）。
- `MoveAbilities{canDive, canClimb, canSeeDark}`：`GameScreen#abilities()` 是唯一接入点，批3 起 = `ToolSystem.abilitiesFor(ToolBelt)`（潜水装备/攀爬绳/头灯，按**拥有**判断；头灯开关只影响画面），`Player` 按它走碰撞。
- `IslandMap.speedFactorAt(px,py)`：浅水 0.6，深水游泳 0.5，锚点攀爬 0.45，水下内景整体再 ×0.7，其余 1；`Player` 已应用。
- `reachableFrom(tx,ty,abilities)`：格级 4 邻域可达性（测试/选址用）；跨场景版见 `World.reachable`。

### 场景、内景与传送点（批3）

- `AreaId{ISLAND, WRECK, CAVE}`：主岛 + 两个小型内景。内景是同一个 `IslandMap` 类的小实例，由 `InteriorLayouts` 的 ASCII 布局生成（洞穴 40×24、沉船舱室 30×13），用命名标记点 `marker(name)` 代替地标。
- `World`：持有三张地图与 `Portal` 列表；`reachable(area, x, y, abilities)` 做跨场景 BFS（传送点站位可达且能力满足门控才进入目标场景）——游戏里的交互点与测试用同一份传送点数据。
- 传送点：`wreck_hatch`（主岛 (19,38)，沉船西侧深水格，门控 DIVE）⇄ `wreck_exit`（舱室入口）；`cave_enter`（洞口站位 (41,57)，门控 LIGHT）⇄ `cave_exit`。
- 主岛新增标记点：`climb_base` (90,26) / `climb_top` (90,30)（锚点上下），`wreck_hatch` (19,38)，`vault` (57,58)（电台站西北角，宝库舱门，拍齐线索后显形）。
- 内景标记点：洞穴 `entry` (6,2)、`mural` (20,22，北墙)、`camera` (30,5，东南深处，入口步行 61 格)；沉船 `entry` (1,7)、`headlamp` (25,8，船长室)、`nameplate` (22,11，船长室北墙)、`dark_chest` (25,3，暗舱)。
- 埋藏点（`tools/DigSites`，主岛）：`palm_cache` (46,11) 棕榈南侧 → 攀爬绳；`dune_dig` (72,14) 房子东南沙丘 → 纸条（批4 加掌上游戏机）；`lagoon_bottle` (32,45) 礁湖东岸 → 漂流瓶提示舱口方向。

## 6. 操作（定版）

| 按键 | 功能 |
|---|---|
| `W` `A` `S` `D` | 移动 |
| `E` | 交互（拾取、开箱、攀爬、进出场景） |
| `F` | 使用当前道具（探测器：挖掘；头灯：开关；相机：拍照；绳/潜水：在锚点/舱口处等同 E） |
| `1`–`5` | 切换道具（未获得的不能选） |
| `Tab` / `I` | 背包与收藏图鉴 |
| `P` | 相册（照片列表 + 宝库线索清单，批3） |
| `M` | 小地图开关（批1 已做，右上角，不阻挡移动；`Esc` 也可关闭） |
| `F5` | 存档 |
| `Esc` | 关闭面板 |
| `Ctrl+Enter` | 全屏切换（沿用旧版） |

- 昼夜循环保留：夜间更暗，配合头灯/夜视单筒镜营造氛围。
- 批0 临时行为：没有打开面板时按 `Esc` 直接退出游戏；以后改为暂停菜单。

---

## 7. 存档（定版）

- 格式：JSON，路径 `~/.oasis/collectathon-save.json`，含 `version`。
- **不覆盖、不读取、不删除**旧农场存档 `~/.oasis/save.json`。
- 保存内容：已获收藏品（含获取记录）、已获道具与当前手持、展示布局、玩家位置、游戏内时间、已拍照片。
- 写入方式：先写 `.tmp` 再覆盖；解析失败或版本过高时把原文件备份为 `.bad` 并按新开局处理（沿用旧 SaveManager 的做法）。
- 批0 实现 v1 格式；**批2 升级到 v2**：`AcquisitionRecord` 增加 `order`（第几件获得）。v1 存档读入时 `order` 缺省为 0，按读入顺序补；目录里不存在的收藏品 id 被丢弃；展示布局只保留已拥有的收藏品。版本 >2 或 <1 备份为 `.bad`。下面是 v1 示例（`save/SaveData`、`save/SaveManager`）：

```json
{
  "version": 1,
  "playerX": 960, "playerY": 640,
  "day": 1, "timeOfDay": 200,
  "tools": ["METAL_DETECTOR"], "selectedTool": "METAL_DETECTOR",
  "collectibles": [ { "collectibleId": "spanish_coin", "locationId": "beach_cache",
                      "method": "dug up with Metal Detector", "day": 1, "timeOfDay": 180 } ],
  "photos": ["cave_mural"],
  "display": [ { "slotId": "pedestal_1", "collectibleId": "spanish_coin" } ]
}
```

后续批次加字段时 `VERSION` +1 并在 `load()` 里迁移（已开启 `ignoreUnknownFields`，旧程序读新字段不会崩，但版本更高的存档会被拒绝并备份）。

**批3 升级到 v3**：新增 `area`（所在场景 `AreaId`）、`headlampOn`、`photoLog`（`PhotoRecord{subjectId, day, timeOfDay, order}`，照片带游戏内拍摄时间）、`dugSites`（已挖开的埋藏点 id）、`flags`（世界旗标，如 `rope_fixed`）。`photos`（id 数组）仍写出。v1/v2 读入：`area` 缺省为 ISLAND，`photos` 迁移为时间未知（day=0）的照片记录，没有挖过的点与旗标。版本 >3 或 <1 备份为 `.bad`。读档后位置若落在障碍里，回到该场景的出生点/入口。

---

## 8. 代码架构（批0 已建立）

包根：`com.WOA.Oasis`（core 模块）。旧的大写包 `Combat/ Economy/ Inventory/ Quest/ World/ Ui/` 已全部移除。

| 包 | 职责 | 批0 内容 |
|---|---|---|
| （根） | 入口、主画面、玩家 | `MainGame`（入口，持有共享 SpriteBatch）、`GameScreen`（持有全部核心对象，输入分发 + 固定步长 + 渲染顺序）、`Player`（移动/动画/碰撞） |
| `island/` | 岛屿地图、区域、碰撞、时间 | 批3：`AreaId`、`World`、`Portal`、`InteriorLayouts`、`Critter`（螃蟹/鹦鹉）；`IslandMap` 尺寸按实例并支持标记点；`IslandRenderer` 可切场景、画内景地形与道具链的世界变化。批1：`IslandMap`（纯数据，程序化 120×80，`tileAt/regionAt/isSolid/isWalkable/isBlocked/gateAt/landmarkTile/approachTile/tilesIn/reachableFrom`）、`IslandGenerator`（确定性生成）、`IslandRenderer`（地形 + 水面动画 + 泡沫 + y 排序实体）、`TileType/Region/Gate/Landmark/PropType/Prop/MoveAbilities/YSorted`；`GameClock`（24h 昼夜 + 色调 + `Period`） |
| `interact/` | 通用交互框架（批1 新增） | `Interactable`（id、位置、半径、`Supplier<String>` 提示、`Action`、可启停、可换 action；批3 加 `setEnabledWhen` 条件启用）、`InteractionSystem`（`nearest/byId`）、`InteractionContext`（动作可用的 message/tools/collection/exploration/acquire；批3 加 `grantTool/travel/climb`）、`IslandInteractables`（批3：按场景登记，主岛 10 个 + 沉船 4 个 + 洞穴 3 个） |
| `collect/` | 收藏品定义、收藏进度、照片、展示布局 | `CollectibleCategory`（8 类）、`Rarity`、`CollectLocation`（获取地点 + 门控道具）、`CollectibleDef`（Builder）、`CollectibleCatalog`（批2：30 件静态目录）、`AcquisitionRecord`、`CollectionState`（acquire/统计/完成度；批3 照片改为带时间的记录、线索计数、`isVaultRevealed`）、`DisplayLayout`；批3：`PhotoSubject`（7 个拍摄对象，3 个线索）、`PhotoRecord` |
| `tools/` | 5 种功能性道具 | `ToolType`（5 种，热键 1–5）、`ToolBelt`（已拥有 + 手持）；批3：`ToolBelt` 加头灯开关，`ToolSystem`（GL 无关的道具逻辑：能力、探测信号、挖掘、取景拍照、教程目标）、`DigSite/DigSites`（埋藏点目录）、`ExplorationState`（已挖点 + 世界旗标） |
| `gui/` | 屏幕 UI、面板、飘字 | `Hud`（时钟+时段、收藏/照片/线索计数、目标行、道具栏、提示消息队列、头顶 “E:/F: …” 提示、小地图开关；批3：光照层 + 头灯光圈、探测器信号表、氧气条、相机白闪、场景切换黑场）、`Minimap`（批1；批3 宝库 V 标记）、`CodexPanel`（批2：背包与图鉴）、`PhotoAlbumPanel`（批3：相册）、`ToolIcons`（批3：道具占位图标）、`FloatingTexts`、`ToolbarLayout`、`Pixel`（共享 1x1 纹理） |
| `save/` | 存档 | `SaveData`、`SaveManager` |

**包名微调说明**：UI 包使用 `gui/` 而不是建议的 `ui/`。原因：main 分支上有已删除的 `Ui/` 包，`ui/` 与它只差大小写，在 macOS/Windows（大小写不敏感文件系统）上切换分支时容易出现目录残留、文件落进错误目录的问题（fcd1899 刚为此做过一次修复）。其余包名与建议一致。`tools/`（Java 包）与仓库根目录 `tools/`（Python 美术脚本）位置不同，互不影响。

### 保留的骨架与取舍

| 旧代码 | 处理 | 理由 |
|---|---|---|
| `MainGame` | 保留，加了 `Pixel.dispose()` | 入口与 Screen 切换框架不变 |
| `Lwjgl3Launcher` / `StartupHelper` | 未改动 | 1280×720 窗口、ANGLE 配置保持 |
| `Player` | 保留移动框架，重写依赖 | 保留：整数像素坐标、固定步长、斜向归一化、按轴逐像素碰撞（可贴墙滑动、重叠时允许走出）、4 方向行走动画、动作前冲反馈。去掉：Bag/Wallet/Health/Stamina/浇水接口。贴图换 `player_c/`，待机改用各方向第 0 帧（旧版只有一张朝下的待机图） |
| `GameScreen` | 重写 | 保留：ExtendViewport 640×360（1280×720 下 2 倍整数缩放）、固定步长 1/60 累加器、相机跟随整数对齐、Ctrl+Enter 全屏。新增：相机限制在地图范围内、面板打开时禁止移动 |
| `Ui/FloatingTexts` | 迁移到 `gui/`，代码不变 | 通用飘字 |
| `Ui/ToolbarLayout` | 迁移到 `gui/`，代码不变 | 贴图式道具栏的布局描述，批3 用 `ui_c/toolbar.png` 时复用 |
| `Ui/Hud` | 删除，新写 `gui/Hud` | 旧 Hud 747 行与背包拖拽/金币/血量/体力/订单/任务强耦合。复用的是它的骨架：独立屏幕相机、先画昼夜色调再画 UI、像素对齐、提示消息、昼夜色调关键帧插值（移到 `GameClock.getTint`） |
| `SaveManager`（旧） | 删除，新写 `save/SaveManager` | 复用思路：public 字段数据类 + libGDX Json、version 校验、tmp 写入后覆盖、失败备份 `.bad`、先解析再改状态 |
| `Inventory/`（Bag、ItemStack、Item、ItemRegistry、各 Item） | 删除 | 堆叠式背包不适合：道具 5 种固定且永久拥有（`ToolBelt`），收藏品是唯一件且带获取记录（`CollectionState`）。批2 的“背包与图鉴”是同一个面板 |
| `World/`（WorldManager、Tree、Crop、Drop） | 删除 | 农场世界（砍树、种田、掉落物）。地图加载在批1 按新需求在 `IslandMap` 里重写（旧版读 sxm.tmx + 旧瓦片集） |
| `Combat/`、`Economy/`、`Quest/`、`Balance` | 删除 | 战斗/体力、经济/订单、任务链不在新方向内；`Balance` 里仍有用的常量（碰撞盒、动作动画）已移入 `Player` |

---

## 9. 资源盘点与复用清单

原则：**不删除任何旧资产**；生成脚本与调色板工具链优先复用；从 `art/style-c-sample` 拷来的文件保持原路径不改名。

### 9.1 已从 art/style-c-sample 拷到本分支（`git checkout art/style-c-sample -- <paths>`）

| 路径 | 结论 | 说明 |
|---|---|---|
| `core/assets/player_c/`（16 帧） | **直接用** | 已接入 `Player` |
| `core/assets/ui_c/toolbar.png`、`slot_select.png`、`bagbar.png`、`hud.png` | **直接用 / 小改** | 批2/批3 用于道具栏与图鉴面板；toolbar 是旧 8 格布局，道具栏要 5 格，可按 `gen_elements_c.recolor_ui` 流程改格数 |
| `core/assets/ui_c/heart_*.png`、`plant_overlay.png` | 不用但保留 | 无战斗、无种田 |
| `core/assets/tilesets/oasis_terrain.{png,tsx,json,md}` | **调色改造** | 沙/湿沙/草/水及 sand_grass、grass_water、sand_water 过渡 + wangset 正好覆盖海滩/丛林/礁湖。要改：水色调成热带青绿，区分浅水/深水（潜水门控）；草调得更饱和（丛林）。dune、cactus、dry_tuft、farm_* 行不用但留在图集里。悬崖/岩壁、洞穴地面、木栈道等批1 补新瓦片 |
| `core/assets/trees_c/coconuttree*.png` | **调色改造** | 椰子树 = 海滩/丛林主力棕榈；`_harvested` / `_stump` 状态不用但保留 |
| `core/assets/trees_c/bananatree_*.png`、`mangotree*.png` | **调色改造** | 丛林植被（只用成株状态，其余保留） |
| `core/assets/buildings_c/house.png`、`house_day.png` | **调色改造** | 玩家的家外观；室内/收藏室批5 新做 |
| `core/assets/buildings_c/cart.png` | **调色改造** | 手推车（批4 运输）的基础 |
| `core/assets/buildings_c/crate.png` | **直接用** | 瞭望塔木箱 / 各处木箱 |
| `core/assets/buildings_c/barrel.png`、`bucket.png`、`sacks.png`、`woodpile.png` | 直接用（装饰） | 码头、电台站、房子周边的装饰 |
| `tools/*.py`、`tools/oasis_palette_c.{gpl,png,txt}`、`tools/.gitignore` | **直接用（工具链）** | 见 9.3 |

### 9.2 未拷贝（留在 art/style-c-sample 分支，需要时再 checkout）

| 路径 | 结论 | 说明 |
|---|---|---|
| `core/assets/crops_c/` | 不用 | 农作物 |
| `core/assets/items_c/`（axe、pick、wood、wheat、corn、seed、mango、banana、coconut、goldcoin） | 不用 | 农场物品图标；`goldcoin.png` 可作“西班牙金币”图标的参考 |

### 9.3 工具链（复用）

| 脚本 | 用途 |
|---|---|
| `oasis_palette_c.py` → `.gpl/.png/.txt` | 调色板（57 色，色阶带色相偏移）。热带复古风的调色入口：改 `BASE_RAMPS` 的 water/grass，并在 `style_spec_c.GRADE` 里放松当前“黄昏暖调”的分级（饱和度上限 .70、暗部抬升） |
| `style_spec_c.py` | 全局风格规格（分级 GRADE、描边角色、阴影） |
| `c_sprite_kit.py` | 精灵绘制工具（描边、阴影、调色板校验） |
| `gen_terrain_c.py` | 生成 oasis_terrain 图集 + tsx/json |
| `gen_trees_c.py`、`gen_elements_c.py` | 生成树、房子、道具、玩家/UI 重新着色 |
| `style_audit.py`、`style_unify_compare.py`、`style_concept_ref.py`、`terrain_preview_c.py`、`preview_elements_c.py`、`plants_*.py` | 审查与预览 |

工具链注意事项：
- 部分脚本的默认路径指向 `~/workspace/goals/oasis/files/map-styles/`（概念图与预览输出），不在仓库里，换机器时需传参数。
- `gen_elements_c.py` 一次生成全部元素，重跑会在本分支写出 `crops_c/`、`items_c/`（不需要时不要提交，或批6 时把农场条目从 `build_all` 中拿掉）。
- `player_c/` 与 `ui_c/` 是从**旧资产重新着色**得到的（输入：`core/assets/player/`、`core/assets/ui/`、`core/assets/textures/hud.png`），所以这些旧资产是工具链输入，必须保留。
- `preview_elements_c.py`、`plants_overview.py` 需要 `crops_c/`、`items_c/` 才能完整运行。

### 9.4 main 上的旧资产（全部保留在仓库）

| 路径 | 结论 | 说明 |
|---|---|---|
| `core/assets/player/` | 不用但保留 | 被 `player_c` 取代；是 `player_c` 的着色输入 |
| `core/assets/ui/` | 不用但保留 | 被 `ui_c` 取代；是 `ui_c` 的着色输入 |
| `core/assets/textures/`（hud、mainplayer、player*） | 不用但保留 | `hud.png` 是 `ui_c/hud.png` 的输入 |
| `core/assets/trees/` | 不用但保留 | 被 `trees_c` 取代 |
| `core/assets/tilesets/`（grass、house、island、sample、treeset 的 png+tsx） | 不用但保留 | 旧瓦片集；新地图用 oasis_terrain |
| `core/assets/maps/sxm.tmx`、`forest.tmx` | 不用但保留 | 旧地图；sxm（160×90）可作岛屿尺度参考 |
| `core/assets/crops/`、`core/assets/items/` | 不用但保留 | 农场资产 |
| `assets/Image.png`、`assets/libgdx.png`、`o.png`、`lwjgl3/icons/`、`lwjgl3/src/main/resources/libgdx*.png` | 保留 | 模板/README/窗口图标，未改动 |

---

## 10. 批次计划与验收标准

### 批0（本批）：设计定版、资源盘点、旧玩法剥离、骨架
验收：
- [x] 本文档入库，包含全部定版内容、地图规划、批次计划、复用清单。
- [x] C 风格资产与工具链拷到本分支，路径不变；没有删除任何资产文件。
- [x] 旧农场玩法代码移除，没有残留引用；新包结构建立。
- [x] `javac` 编译 core + lwjgl3 通过（JDK 17，`-Xlint:all` 无警告）。
- [ ] 窗口内试玩：打开窗口 → 在占位地面上 WASD 移动、相机跟随、Esc 退出（需要在有显示器的环境里由人确认）。

### 批1：地图与交互（已完成，待人工试玩确认）
- 程序化岛屿（120×80，固定种子），区域/地标/门控地形、碰撞（贴墙滑动）、浅水减速、深水/锚点门控接口。
- 渲染：地形色块 + 水面动画 + 泡沫边 + y 排序实体（复用 trees_c / buildings_c，塔/沉船/工具棚/天线为色块占位）。
- 昼夜：色调平滑过渡，夜间明显变暗，HUD 显示 Day/时间/时段。
- 交互框架（E 键，头顶 “E: …” 提示）与 7 个交互点；M 键小地图。
- 出生点改为房子门口。
- 未做（按批次划分）：房子内景（批5）、道具发放（批3，工具棚本批只提示）、洞穴/沉船内景与谜题（批4）、收藏品数据（批2）。

验收：
- [x] javac 编译 core + lwjgl3 通过（`-Xlint:all --release 17`，0 错误 0 警告）。
- [x] headless 验证：生成确定性；13 种地形、8 种区域都存在；出生点可走；深水/崖壁/墙/岩/密林不可走、浅水可走；7 个地标站位无道具即可到达（塔除外，需攀爬能力）；7 个交互点从站位可触发。
- [ ] 窗口内试玩：出生点走遍自由区域、被水/崖壁/墙阻挡、树后/房后遮挡、水面动画与泡沫、昼夜变化、E 提示与 M 小地图（需要有显示器的环境由人确认；批1 开发环境无法开窗口）。

### 批2：收藏品与图鉴（已完成，待人工试玩确认）
- `CollectibleCatalog` 登记 30 件（型号/年份/成色/唯一编号/描述/稀有度/获取地点与方式/所需道具）；图标路径规则 `collectibles/<id>.png`，批6 前 UI 用类别色块 + 首字母占位。
- `CodexPanel`（Tab/I）：总完成度 + 类别页签进度；网格（已获=图标+名称+稀有度边框，未获=“?”）；详情（型号/年份/成色/编号/描述/获取记录，未获显示线索）。方向键/WASD 选择，Q/E 切类别，Tab/I/Esc 关闭。HUD 显示 7/30。
- 获取流程：`CollectionState.acquire(id, record)`（首次返回 true）；`InteractionContext.acquire(id, locationId, method)` 生成记录 + 飘字 + 提示，批3/4 直接调用。调试键 F9（仅 `-Doasis.debug=true` 时启用）依次获得下一件。
- 存档 v2（见第 7 节）。

验收：
- [x] javac 编译 core + lwjgl3 通过（`-Xlint:all --release 17`，0 错误 0 警告）。
- [x] headless 验证（/tmp，不入库）：30 件/8 类/唯一 id 与编号/大型 5 件/字段非空/稀有度分布/acquire 不重复/完成度/存档往返与 v1 迁移。
- [ ] 窗口内试玩：图鉴排版、选择与翻页、F9 获得时飘字与 NEW 标记（需要有显示器的环境确认）。

### 批3：道具链（已完成，待人工试玩确认）
- **金属探测器**：工具棚按 E 取得。手持（1）即自动探测：左下 LCD 信号表 10 段 + 百分比，颜色绿→红、指示灯闪烁随距离变快，范围 10 格，信号 = 1 − 距离/范围（单调）；信号到顶时头顶提示 “F: Dig here”，F 挖掘（附近没有交互点时 E 也挖）。挖开的点留下坑。3 个埋藏点见第 5 节；“挖空”= 已挖且奖励都已拥有，批4 往 `DigSite.collectibles` 加收藏品后旧存档会重新有信号。
- **攀爬绳**：棕榈缓存挖出。锚点格有绳可走（攀爬速度 0.45）；在崖脚/崖顶按 E 自动沿锚点爬上/爬下（脚本移动 + 锚点上画出固定的绳子）。无绳时锚点阻挡，撞上去/按 E 都提示缺攀爬绳。崖顶塔下按 E 开木箱得潜水装备。
- **潜水装备**：被动能力，深水可游（0.5 速度，只露上半身 + 水圈）。沉船舱口在船体西侧深水格 (19,38)，只有潜水装备能到；进入后是**独立的水下舱室小场景**（蓝绿色调、气泡、整体减速、75 秒氧气条，用完自动浮出，不惩罚）。船长室木箱得头灯。东南暗舱地板没开头灯时画成全黑、没有头灯不可进入，暗舱宝箱交互点没有头灯时不可见/不可交互（内容批4）。
- **头灯**：获得时自动打开；手持（4）时 F 开关，开关状态与手持无关（戴在头上）。夜间和内景里在玩家处挖一个光圈（径向渐变贴图 + 四周遮罩，轻微闪烁）。洞口按 E：无头灯提示太黑；有头灯进入**洞穴小场景**（几乎全黑，关灯时完全看不见）。洞穴深处（入口步行 61 格）木箱得照相机。
- **照相机**：手持（5）时取景范围内的对象在头顶提示 “F: Photograph …”，F 拍照（白闪）存入相册（对象 + 游戏内时间 + 序号）。线索 3 个：洞穴壁画、瞭望塔全景（崖顶塔下）、沉船铭牌（船长室）；自由目标 4 个：螃蟹（南岸走动）、鹦鹉（小径旁棕榈上）、电台天线、自己的房子。拍齐 3 张线索 → 提示 + 小地图闪烁 V + 电台站西北角显出宝库舱门（交互只提示“封死了”，开启与收藏品批4）。P 打开相册。
- **ToolBelt / HUD**：道具栏用 `ui_c/toolbar.png` 截前 5 格（2 倍）+ `slot_select.png` 选中框；已获=彩色占位图标 + 缩写，未获=暗剪影 + “?”，新道具闪烁 3 秒，头灯亮时第 4 格有亮点。获得道具：飘字 + “NEW TOOL” 提示 + 排队显示下一步线索。左上角 “GOAL” 一行按道具/照片状态推导（不是任务系统）。
- 被门控挡住时（深水/锚点/暗舱/洞口）撞上去会提示缺哪件道具；各门控交互点的提示文字随道具状态变化。
- 存档 v3（见第 7 节）。

验收：
- [x] javac 编译 core + lwjgl3 通过（`-Xlint:all --release 17`，0 错误 0 警告）。
- [x] headless 验证（/tmp，不入库，137 项全过）：从零开始按链依次拿到 5 种道具；每一环“无道具时目标不可达/不可触发 + 提示缺什么”、“有道具后可达”（跨场景 BFS + 像素级脚底盒检查）；信号随距离单调；3 张线索 → 宝库揭示；存档 v3 往返与 v2 迁移。
- [ ] 窗口内试玩：信号表手感、攀爬动画、水下/洞穴光照、相机白闪与相册排版（需要有显示器的环境确认；批3 开发环境无法开窗口）。

### 批4：隐藏地点与运输
- 5 个隐藏地点的内容与谜题；照片线索揭示宝库。
- 手推车：大型物品不能入包，装上手推车后拖运（移速变慢、不能过窄路/攀爬/潜水），拖到家里才算入藏。

验收：5 个地点都可完成；5 件大型物品都能运回家；宝库只有在拍齐 3 张线索照片后出现。

### 批5：展示系统
- 收藏室：展位（小件展柜、大件地台），放置/取下/换位，展示布局进存档。
- 已展示的收藏品在房子里实体可见，可走近查看详情。

验收：任意已获收藏品都能摆放并在重开后保持原位；大型物品只能放大件展位。

### 批6：美术统一
- 按热带复古风调色（`oasis_palette_c` + `style_spec_c` 改分级）重新生成地形/植被/建筑；收藏品与道具的正式像素图标；1990s 电子风 UI 皮肤。
- 头灯/夜视的光照效果。

验收：`style_audit.py` 无出调色板/alpha 问题；所有占位色块被替换。

---

## 11. 已知限制

- 美术是占位级：地形为色块 + 噪点，树/房子/箱桶用复用贴图（未调色），塔、沉船、工具棚、电台天线是色块拼的；批6 统一美术。
- 洞穴/沉船内景是功能性小场景（色块占位、无谜题）；暗舱宝箱、宝库舱门只有提示，内容在批4；房子内景批5。
- 水面“深浅”分明但礁湖深水核心向西直接接外海，没有礁石屏障；批6 可补。
- 玩家进入浅水只减速，没有涉水视觉（水花/半身遮挡）。
- 光照是“全屏叠色 + 玩家处一个光圈”，只支持一个光源（头灯）；正式光照效果批6。
- 默认 BitmapFont 不支持中文，游戏内文字暂用英文（批6 处理字体）。
- 道具与小动物是色块占位图标（批6 换正式像素图）；相册只有列表，没有照片缩略图。
- 头灯门控按“拥有”判断：关着灯也能在洞里/暗舱里走（只是看不见）。
- 批0 存档若位置落在新地图的障碍里，启动时会被送回出生点。
