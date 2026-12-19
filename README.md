# Oasis

![小岛场景预览](docs/preview/island-preview.png)

Oasis 是一款基于 libGDX 的 2D 俯视角**开放世界像素寻宝沙盒**（Open-world Collectathon Sandbox）：在加勒比风格的热带小岛上自由探索，用金属探测器、攀爬绳、潜水装备、头灯、照相机一步步打开新区域，把发现的 30 件复古收藏品（包括摩托艇、街机柜这样的大件）弄回自己家里展示。

> 正在重做中（分支 `redesign/collectathon`）。设计定版文档：[`docs/COLLECTATHON_DESIGN.md`](docs/COLLECTATHON_DESIGN.md)。旧的农场玩法代码已移除，旧资产全部保留在仓库中。

## 玩法

开局站在自己家门口，没有任何道具。左上角 **GOAL** 行始终提示下一步；按 `H` 打开“目标链 + 按键表”面板（新开局会自动弹出一次）。

**目标链**（每一步解锁下一片区域）：

1. **工具棚** —— 房子东边，按 `E` 拿到**金属探测器**。
2. **探测与挖掘** —— 手持探测器（`1`）沿海滩走，信号表越高越近，信号到顶时按 `F` 挖：南岸孤零零那棵棕榈下埋着**攀爬绳**。
3. **攀爬** —— 东侧悬崖的铁锚点（地图上 A）按 `E` 爬上高台，瞭望塔下的木箱里有**潜水装备**；塔西侧的梯子用绳子补上断档后能爬到塔顶。
4. **潜水** —— 游到西侧礁湖的沉船，舱口在深水一侧，按 `E` 下潜（注意氧气）。船长室木箱里是**头灯**；暗舱要开着头灯才看得见。
5. **照明** —— 头灯（`4` 然后 `F` 开关）照亮西北角的黑暗洞穴（C），洞穴深处的木箱里是**照相机**。
6. **拍线索** —— 照相机（`5`，`F` 拍照）拍下 3 张线索：洞穴壁画、瞭望塔全景、沉船铭牌（`P` 看相册）。
7. **宝库** —— 线索齐了，电台站西北角的宝库门（V）显形，`E` 开门再进入。
8. **集齐 30 件** —— `Tab` 图鉴里有每件的地点提示。大件（踏板车、街机柜、螺旋桨、摩托艇、青铜雕像）拿不动：把房子旁的**手推车**挂上（车旁 `E`），停到大件旁 `E` 装车，拖回家门口 `E` 卸下才算入藏。挂着推车走得慢，不能下水、攀爬、进洞。
9. **展示** —— 进入房子（收藏室），站在空展位（墙面挂位 / 小展台 / 大件地台）前按 `E` 选一件摆上去；摆好的东西按 `E` 看详情、再按 `E` 取下。

稀有蝴蝶只在夜里出现，洞穴与暗舱里的东西只有头灯开着才看得见。

## 按键表

| 按键 | 功能 |
| --- | --- |
| `W` `A` `S` `D` | 移动 |
| `E` | 交互（靠近时头顶显示 `E: …` 提示）：拾取收藏品、开箱、攀爬、下潜、进出场景、开宝库门；手推车旁挂上推车，挂着时附近没有别的东西按 `E` 放下；装车 / 在家门口卸货；收藏室里摆放 / 查看展品 |
| `F` | 使用当前道具：探测器 = 挖掘，头灯 = 开 / 关，照相机 = 拍照 |
| `1`–`5` | 切换道具：1 金属探测器、2 攀爬绳、3 潜水装备、4 头灯、5 照相机（没拿到的是暗色剪影） |
| `Tab` / `I` | 收藏图鉴：方向键 / `WASD` 选择，`Q` / `E` 切换类别（`PgUp` / `PgDn` 同） |
| `P` | 相册（照片 + 宝库线索进度） |
| `M` | 小地图开关（只在主岛） |
| `H` | 操作说明 / 目标链面板（开局自动弹出一次） |
| `F5` | 存档（`~/.oasis/collectathon-save.json`，不影响旧农场存档 `save.json`；启动时自动读档） |
| `Esc` | 关闭面板 / 小地图（都没有时退出游戏） |
| `Ctrl` + `Enter` | 切换全屏 / 窗口（1280×720） |

收藏室展位面板里：`W` / `S`（或方向键）选择，`E` / `Enter` / `Space` 确认放置或取下，`Esc` 取消。

**调试键 `F9`**（默认关闭）：只有用 `-Doasis.debug=true` 启动时才生效，每按一次直接获得下一件还没拿到的收藏品，用来检查图鉴、横幅与展示室。正常游玩不需要，也不会被误触发。

## 美术

![收藏品图鉴总览](docs/preview/collectibles-overview.png)

热带复古像素风：青绿浅水 / 深蓝外海 / 暖沙 / 浓绿丛林 + 1990 年代电子产品的米灰塑料、橙黄警示色。全部由 `tools/collectathon/` 下的 Python（PIL）脚本生成，可重复运行、结果逐字节一致：

| 脚本 | 产出（`core/assets/` 下） |
| --- | --- |
| `palette_tropical.py` | 163 色 / 31 色阶的热带调色板（由 C 风格调色板 `tools/oasis_palette_c*` 分级而来），导出 `.txt/.gpl/.png` |
| `recolor.py` | 复用 C 风格旧资产按色阶映射重新着色：`collectathon/trees/`（椰子 / 芒果 / 香蕉树）、`collectathon/buildings/`（房子日 / 夜、手推车、木箱、木桶、麻袋、水桶、柴堆）、`collectathon/player/`（16 帧）、`collectathon/ui/`（道具栏、选中框） |
| `gen_terrain.py` | `collectathon/terrain/terrain.png` 地形图集（16×9 格，106 块：沙、湿沙、草、高台、路径、丛林、浅水 / 深水两帧动画、礁石、崖壁 / 崖顶 / 崖脚、锚点、室内地板与墙、洞穴、沉船甲板与船壳、码头、草边与岸线叠加件、地面小装饰） |
| `gen_buildings.py` | `collectathon/buildings/` 工具棚、瞭望塔、电台天线、沉船、飞机残骸 |
| `gen_items.py` | 30 件收藏品图标 `collectibles/<id>.png`（32×32）+ 世界 / 展台版 `collectibles/world/<id>.png`（16×16）+ 5 件大件精灵 `collectibles/large/<id>.png`；5 个道具图标 `collectathon/tools/<tool>.png`（24×24） |
| `gen_all.py` | 依次跑上面全部脚本，再跑 `check_assets.py` |

旧资产（`trees_c/`、`buildings_c/`、`player_c/`、`ui_c/`、`tilesets/oasis_terrain.png` 等）只作为输入读取，原样保留；新图缺失时游戏会退回旧图或色块占位，不会崩。地形选块规则在 `core/.../art/TileArt.java`，建筑 / 植被贴图与偏移在 `art/PropArt.java`，所有路径集中在 `art/ArtPaths.java`。

```bash
python3 tools/collectathon/gen_all.py            # 重新生成全部美术 + 资产检查
tools/collectathon/make_previews.sh [输出目录]     # 生成两张预览图（默认 docs/preview/），需要 JDK 17
```

## 技术栈

- Java 17
- libGDX 1.14.0（LWJGL3 后端，ANGLE GLES 模拟）
- Gradle（使用仓库自带 wrapper）
- 美术生成：Python 3 + Pillow + NumPy

## 项目结构

| 模块 / 目录 | 说明 |
| --- | --- |
| `core` | 全部游戏逻辑与资源（资源目录：`core/assets`） |
| `core/.../island` | 120×80 确定性小岛生成、碰撞与门控、内景、昼夜、渲染 |
| `core/.../tools` | 5 道具链（探测、攀爬、潜水、头灯、照相）与目标链 |
| `core/.../collect` | 30 件收藏品目录、摆放点、收藏状态、收藏室展位 |
| `core/.../interact` | 交互点（工具棚、锚点、沉船、洞穴、宝库、收藏品、展位） |
| `core/.../gui` / `art` | HUD、图鉴 / 相册 / 展位 / 帮助面板；正式美术的路径与选块规则 |
| `lwjgl3` | 唯一的桌面启动器（`Lwjgl3Launcher`），负责窗口配置与打包 |
| `tools/collectathon` | 美术生成脚本、预览图工具、headless 回归与资产检查 |

## 编译与运行

需要 JDK 17 或更高版本。

```bash
./gradlew :lwjgl3:run      # 运行游戏
./gradlew :lwjgl3:jar      # 打包可运行 jar（输出在 lwjgl3/build/libs/）
```

Windows 下使用 `gradlew.bat`。macOS 会自动加上 `-XstartOnFirstThread`。

不开窗口的验证（编译 core + lwjgl3、headless 回归：地图确定性 / 道具链门控 / 30 件可获取 / 展示与存档 / 目标链 / 资产，以及 Python 资产检查）：

```bash
tools/collectathon/run_checks.sh     # 需要 JDK 17 和 gdx / gdx-backend-lwjgl3 / lwjgl 三个 jar（LIBS=目录）
```

## 分支与开发说明

- `main` 为主分支；功能与清理工作在独立分支（如 `redesign/collectathon`）上进行，再合并回 `main`。
- 注意 Java 文件名必须与 public 类名大小写完全一致，否则在 Linux / CI 等大小写敏感的文件系统上无法编译。
- 构建产物（`build/`、`.gradle/`、`*.class`、`__pycache__/`）不入库，已在 `.gitignore` 中忽略。libGDX 原生库由 Gradle 依赖提供，不要放进 `core/assets`。
- `generateAssetList` 任务会在构建时生成 `core/assets/assets.txt`（已忽略，不入库）。
- 游戏内默认 BitmapFont 不含中文，游戏内文字使用英文。
