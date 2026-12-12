# Oasis

![alt text](o.png)

Oasis 是一款基于 libGDX 的 2D 俯视角单人生存/经营游戏：在岛上砍树、种田、采集果实，通过出售作物、完成每日订单和任务赚钱，并管理体力与生命值，支持存档。

## 技术栈

- Java 17
- libGDX 1.14.0（LWJGL3 后端，ANGLE GLES 模拟）
- Gradle（使用仓库自带 wrapper）
- Tiled 地图（`.tmx` / `.tsx`）

## 项目结构

| 模块 | 说明 |
| --- | --- |
| `core` | 全部游戏逻辑与资源（资源目录：`core/assets`） |
| `lwjgl3` | 唯一的桌面启动器（`Lwjgl3Launcher`），负责窗口配置与打包 |

## 编译与运行

需要 JDK 17 或更高版本。

```bash
./gradlew :lwjgl3:run      # 运行游戏
./gradlew :lwjgl3:jar      # 打包可运行 jar（输出在 lwjgl3/build/libs/）
```

Windows 下使用 `gradlew.bat`。macOS 会自动加上 `-XstartOnFirstThread`。

## 按键表

| 按键 | 功能 |
| --- | --- |
| `W` `A` `S` `D` | 移动 |
| `1`–`8` | 选择快捷栏格子 |
| `Space` | 砍树（需手持斧子） |
| `E` | 采集作物 / 果实 |
| `Q` | 浇水（鼠标指向的作物，否则最近的干燥作物） |
| 鼠标左键 | 在鼠标指向的格子种植（点击 UI 区域除外） |
| `C` | 吃掉手持水果，恢复体力 |
| `N` | 睡觉，立即结束当天 |
| `B` | 打开 / 关闭背包 |
| `T` | 丢弃手持物品（`Shift+T` 丢弃整组） |
| `O` | 整理背包（合并同类并按类别排序） |
| `F` | 出售手持物品（整组） |
| `R` | 交付每日订单 |
| `Z` / `X` | 购买小麦种子 / 玉米种子 |
| `F5` | 手动存档 |
| `F10` | 连按两次：删除存档并重新开始 |
| `Ctrl + Enter` | 切换全屏 / 窗口（1280×720） |
| `G` | 调试：在玩家位置生成金币 |
| `H` / `J` | 调试：扣 1 点血 / 回 1 点血 |

## 分支与开发说明

- `main` 为主分支；功能与清理工作在独立分支（如 `chore/foundation-cleanup`）上进行，再合并回 `main`。
- 注意 Java 文件名必须与 public 类名大小写完全一致，否则在 Linux / CI 等大小写敏感的文件系统上无法编译。
- 构建产物（`build/`、`.gradle/`、`*.class`）不入库，已在 `.gitignore` 中忽略。libGDX 原生库由 Gradle 依赖提供，不要放进 `core/assets`。
- `generateAssetList` 任务会在构建时生成 `core/assets/assets.txt`（已忽略，不入库）。
