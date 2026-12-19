# Oasis

![alt text](o.png)

Oasis 是一款基于 libGDX 的 2D 俯视角**开放世界像素寻宝沙盒**（Open-world Collectathon Sandbox）：在加勒比风格的热带小岛上自由探索，用金属探测器、攀爬绳、潜水装备、头灯、照相机一步步打开新区域，把发现的收藏品（包括摩托艇、街机柜这样的大件）弄回自己家里展示。

> 正在重做中（分支 `redesign/collectathon`）。设计定版文档：[`docs/COLLECTATHON_DESIGN.md`](docs/COLLECTATHON_DESIGN.md)。旧的农场玩法代码已移除，旧资产全部保留在仓库中。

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
| `E` | 交互（靠近时头顶显示 `E: …` 提示）：拾取收藏品、开箱、攀爬、进出场景；在手推车旁挂上推车，挂着时附近没有别的东西按 `E` 放下 |
| `F` | 使用当前道具 |
| `1`–`5` | 切换道具 |
| `Tab` / `I` | 背包与收藏图鉴 |
| `P` | 相册（照片 + 宝库线索） |
| `M` | 小地图开关 |
| `F5` | 存档（`~/.oasis/collectathon-save.json`，不影响旧农场存档 `save.json`） |
| `Esc` | 关闭面板/小地图（都没有时退出游戏） |
| `Ctrl + Enter` | 切换全屏 / 窗口（1280×720） |

## 分支与开发说明

- `main` 为主分支；功能与清理工作在独立分支（如 `chore/foundation-cleanup`）上进行，再合并回 `main`。
- 注意 Java 文件名必须与 public 类名大小写完全一致，否则在 Linux / CI 等大小写敏感的文件系统上无法编译。
- 构建产物（`build/`、`.gradle/`、`*.class`）不入库，已在 `.gitignore` 中忽略。libGDX 原生库由 Gradle 依赖提供，不要放进 `core/assets`。
- `generateAssetList` 任务会在构建时生成 `core/assets/assets.txt`（已忽略，不入库）。
