# Kaleidoscope Cookery: Colombia — NeoForge 1.21.1

> 版权：Copyright (C) 2026 adeahejshshsh　|　许可证：GPL-3.0-only

Kaleidoscope Cookery 的哥伦比亚料理附属，从 Forge 1.20.1 移植到 **NeoForge 1.21.1**。

- modid：`kaleidoscope_colombia`
- 包名：`com.adeahejshshsh.kaleidoscopecolombia`
- 版本：1.0.0
- 依赖：Kaleidoscope Cookery `1.6.0-neoforge+mc1.21.1`（必需）、JEI 19.x（可选）、Jade 15.x（可选）
- 环境：Minecraft 1.21.1 / NeoForge 21.1.x / Java 21

移植时把原来写死在代码里的「榨汁」和「采收」改成了**两个真正注册的配方类型**：榨汁时长、采收掉落全部由数据包决定，整合包作者可以直接改 JSON。

## 内容

| 类型 | ID |
| --- | --- |
| 物品 | `bunuelo`、`bunuelo_crudo`、`limon`、`limon_cortado`、`semillas_de_limon`、`jugo_de_limon`、`queso`、`exprimidor_de_limones` |
| 方块 | `limon_crop`（双格、7 阶段、结果状态） |
| 音效 | `exprimir_limon` |
| 配方类型 | `squeezing`、`harvesting`（本模组注册） |
| 主模组配方 | `kaleidoscope_cookery:chopping_board`（柠檬切片）、`pot`（炸饼）、`stockpot`（奶酪） |

## 两个自定义配方类型

### `kaleidoscope_colombia:squeezing`

| 字段 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `ingredient` | Ingredient | 必填 | 被榨取物（副手槽位） |
| `result` | ItemStack | 必填 | 产出 |
| `time` | int | 20 | 需要举持的 tick 数 |
| `sound` | ResourceLocation | 无 | 完成时播放的音效 |

```json
{
  "type": "kaleidoscope_colombia:squeezing",
  "ingredient": { "item": "kaleidoscope_colombia:limon_cortado" },
  "result": { "id": "kaleidoscope_colombia:jugo_de_limon", "count": 1 },
  "time": 20,
  "sound": "kaleidoscope_colombia:exprimir_limon"
}
```

### `kaleidoscope_colombia:harvesting`

| 字段 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `block` | ResourceLocation | 必填 | 目标方块 |
| `min_age` | int | 0 | 最低 `age` 属性（无 age 属性的方块按 0 处理） |
| `results` | ItemStack 列表 | 必填 | 采收掉落 |
| `sound` | ResourceLocation | 无 | 采收音效 |

```json
{
  "type": "kaleidoscope_colombia:harvesting",
  "block": "kaleidoscope_colombia:limon_crop",
  "min_age": 7,
  "results": [ { "id": "kaleidoscope_colombia:limon", "count": 8 } ],
  "sound": "minecraft:block.sweet_berry_bush.pick_berries"
}
```

配方完全数据驱动：`/reload` 或数据包可增删改，JEI 会同步显示。示例文件在 `src/main/resources/data/kaleidoscope_colombia/recipe/`。

## JEI / Jade

- **JEI**：新增「榨汁」「采收」两个配方类别，条目从配方表实时读取，榨汁机与柠檬作物作为 catalyst。
- **Jade**：显示柠檬作物的生长阶段（`age/7`）与是否结果。

两者都是可选依赖，不装也能正常游玩。

## 工程结构

```
├── build.gradle / gradle.properties / settings.gradle
├── src/main/java/com/adeahejshshsh/kaleidoscopecolombia/
│   ├── KaleidoscopeColombia.java     主类（注册入口）
│   ├── ModEvents.java                服务端启动时打印配方加载数量
│   ├── block/LimonCropBlock.java     双格柠檬作物（生长 + 配方化采收）
│   ├── item/ExprimidorItem.java     榨汁机（配方化榨取）
│   ├── recipe/                       Squeezing / Harvesting 配方与序列化器
│   ├── registry/                     Blocks / Items / Sounds / Recipes / CreativeTabs
│   └── compat/
│       ├── jei/                      JEI 插件与两个配方类别
│       └── jade/                     Jade 插件与作物状态显示
├── src/main/resources/               资源与数据包（assets、data、neoforge.mods.toml）
├── docs/                             移植记录、NeoForge 文档摘录、JEI/Jade API 笔记
└── LICENSE                           GPL-3.0 全文
```

## 构建

需要 JDK 21：

```bash
./gradlew build
# 产物 build/libs/kaleidoscope_colombia-1.21.1-1.0.0.jar
```

开发运行：

```bash
./gradlew runClient     # 需要图形环境
./gradlew runServer     # 首次需在 run/eula.txt 写入 eula=true
```

在开发环境中测试 JEI/Jade：把对应的 mod jar 放进 `run/mods/`（它们不在编译期之外被加载）。

## 与 1.20.1 版本的差异

- 两条硬编码逻辑（榨汁、采收）改为注册的配方类型，见上。
- 1.21 数据包布局：`recipe/`、`loot_table/`、物品栈 `id` 字段。
- 全局战利品修改器改用 NeoForge 的 `neoforge:add_table`。
- 新增作物方块战利品表（1.20.1 缺失，破坏不掉种子）。
- 清理模板残留代码与仓库杂物。
- `queso` 可堆叠（原版 `stacksTo(1)` 属于误设）。

## 致谢

- **原作者**：Juju_16_ —— 1.20.1 原版 [Kaleidoscope-Colombia](https://github.com/Juju-16/Kaleidoscope-Colombia)
- **主模组**：[Kaleidoscope Cookery](https://github.com/KaleidoscopeMods/KaleidoscopeCookery) 作者 ysbbbbbb、tartaric_acid、Azumic
- **1.21.1 移植与配方系统重写**：adeahejshshsh

## 许可

本项目以 **GNU General Public License v3.0**（`GPL-3.0-only`）发布，完整文本见 [LICENSE](LICENSE)。
Copyright (C) 2026 Juju_16_, adeahejshshsh。
