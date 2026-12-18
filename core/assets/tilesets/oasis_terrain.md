# oasis_terrain 图集说明（批1 地形）

16px 瓦片，16 列 × 15 行（256x240 px）。色板 oasis_palette_c（57 色）。每格含义、wangset 规则见下。

## 行布局（id = 行×16 + 列）

| 行 | id 范围 | 内容 |
|---|---|---|
| 0 | 0–5 | sand_0..5 干沙（4=波纹多，5=石子） |
| 0 | 6–8 | wet_sand_0..2 湿沙 |
| 0 | 9–12 | dune_0..3 沙丘背阴面（斜向条纹） |
| 1 | 16–19 | grass_0..3 草 |
| 1 | 20–21 | grass_flower_0..1 花草 |
| 1 | 22–23 | grass_clover_0..1 三叶草 |
| 1 | 24–27 | path_0..3 泥路（不透明整格，wangset "path" 的“全泥”格） |
| 1 | 28–31 | farm_dry_0/1 + farm_dry_furrow_0/1 干耕地/犁沟 |
| 2 | 32–35 | farm_wet_0/1 + farm_wet_furrow_0/1 湿耕地/犁沟 |
| 2 | 36–39 | water_0_f0,water_0_f1,water_1_f0,water_1_f1 水 2 帧动画 ×2 变体 |
| 3 | 48–63 | sand_grass v0 过渡（列号 = bits，1..14；0/15 留空） |
| 4 | 64–79 | sand_grass v1 过渡（列号 = bits，1..14；0/15 留空） |
| 5 | 80–95 | grass_water v0 帧0 过渡（列号 = bits，1..14；0/15 留空） |
| 6 | 96–111 | grass_water v0 帧1 过渡（列号 = bits，1..14；0/15 留空） |
| 7 | 112–127 | sand_water v0 帧0 过渡（列号 = bits，1..14；0/15 留空） |
| 8 | 128–143 | sand_water v0 帧1 过渡（列号 = bits，1..14；0/15 留空） |
| 9 | 144–159 | sand_dune v0 过渡（列号 = bits，1..14；0/15 留空） |
| 10 | 160–175 | path_edge_01..14：泥路 alpha 叠加过渡（wangset "path"，盖在沙/草上，列号 = bits） |
| 11 | 176–191 | farm_dry_edge_*（13 件：c n ne e se s sw w nw + 内角 in_ne in_se in_sw in_nw），alpha 叠加层 |
| 12 | 192–207 | farm_wet_edge_*（同上，湿土） |
| 13–14 | 208–239 | decor：rock_0..4、pebbles_0..3、cactus_0..2、cactus_tall_top/bottom（2 格叠放）、dry_tuft_0..3、flower_*×6、clover_0..1、shrub_0..2、fence_h/v/post（均为 alpha 精灵，放上层） |

## Wangset “terrain”（Tiled corner 类型）

- 颜色：1 sand、2 grass、3 water、4 dune（沙丘背阴面）。泥路不在这个 wangset 里（见下方 “path”）。
- 一格 = 4 个角，每个角是 2 种地形之一；合法组合（只提供这些，其余 Tiled 会选最接近）：**sand+grass、grass+water、sand+water、sand+dune**。
- 不允许一格出现 3 种地形（例如沙+草+水）；铺图时让“水—沙”“水—草”之间留一圈过渡，沙丘与草/水之间隔一圈沙，泥路用独立叠加层，不受此限制（但不要铺到水/沙丘面上）。
- 泥路 wangset “path”：单颜色 dirt（corner=1 泥，0 空）。path_edge_XX 是 alpha 叠加件，必须放在 ground 之上的独立层，盖在沙/草任意组合上，所以路可以自由跨过沙草边界。
- 过渡行里 bits：NW=1 NE=2 SE=4 SW=8，置位 = 该角是 pair 里的“上层”地形（hi：草盖沙、草盖水、沙盖水、沙丘盖沙、泥盖草/沙）。例如 grass_water_0f0_03 = 北侧两角是草、南侧两角是水（北岸线）。
- 内角/外角：单角（bits=1,2,4,8）= 水塘的内凹角或草地的外凸角，三角（7,11,13,14）反之；对角（5,10）为鞍形。岸线靠 noise 偏移 + 同 pair 共用的 NOISE0，相邻瓦片边缘路径衔接。
- sand_grass 有 2 个变体行（长边不重复）。水相关过渡（grass_water、sand_water）带 2 帧动画（450ms/帧）：f0 行进 wangset，f1 行仅作为动画帧。
- 水相关过渡的水面是不透明烘焙的，不需要垫水层；每格属性 water_corners 给出水角数（0–4），可用来推碰撞（≥1 即贴水，≥3 基本不可走）。water_* 平铺格带 solid=true。
- 每格有 `type`（Tiled class）：sand / wet_sand / dune / grass / path / farm_dry / farm_wet / farm_edge / water / trans_<pair> / decor，及 `name` 属性。
- 农田：farm_*_edge 是 alpha 叠加件，放在草地层之上；中心用 farm_dry/wet(_furrow)。湿土边件与干土边件各一套。
- 半透明像素：仅 decor 的地面投影（调色板中最暗暖色，alpha 96）；其余全部 alpha 0/255。
