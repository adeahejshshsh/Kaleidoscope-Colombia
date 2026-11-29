# Kaleidoscope Colombia

[Kaleidoscope Cookery](https://github.com/KaleidoscopeMods/KaleidoscopeCookery) 的哥伦比亚料理附属，从 Forge 1.20.1 移植到 **NeoForge 1.21.1**。

- modid：`kaleidoscope_colombia`
- 包名：`com.adeahejshshsh.kaleidoscopecolombia`
- 版本：1.0.0
- 环境：Minecraft 1.21.1 / NeoForge 21.1.268 / Java 21
- 依赖：Kaleidoscope Cookery `1.6.0-neoforge+mc1.21.1`（必需）、JEI 19.x（可选）、Jade 15.x（可选）

## 内容

| 类型 | ID |
| --- | --- |
| 物品 | `bunuelo`、`bunuelo_crudo`、`limon`、`limon_cortado`、`semillas_de_limon`、`jugo_de_limon`、`queso`、`exprimidor_de_limones` |
| 方块 | `limon_crop`（双格、7 阶段、结果状态） |
| 音效 | `exprimir_limon` |
| 自定义配方类型 | `squeezing`、`harvesting` |
| 主模组配方 | `kaleidoscope_cookery:chopping_board`（柠檬切片）、`pot`（炸饼）、`stockpot`（奶酪） |

## 两个数据驱动的配方类型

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

配方完全数据驱动：数据包可增删改，`/reload` 生效，JEI 会同步显示。

## JEI / Jade

- **JEI**：注册 `squeezing`、`harvesting` 两个配方类别，条目在重载时从 `RecipeManager` 实时读取，并挂载榨汁机、柠檬作物作为 catalyst。
- **Jade**：为 `limon_crop` 显示生长阶段（`age/7`）与是否结果，直接读取 BlockState。

## 构建

需要 JDK 21：

```bash
./gradlew build
# 产物 build/libs/kaleidoscope_colombia-1.21.1-1.0.0.jar
```

预构建产物见 `releases/`。

## 目录

| 路径 | 说明 |
| --- | --- |
| `kaleidoscope-colombia-1.21.1/` | NeoForge 1.21.1 工程 |
| `docs/` | 官方文档摘录、JEI/Jade API 调研笔记、移植记录 |
| `releases/` | 构建产物与 SHA256 |

## 致谢

- 原作者：Juju_16_（[Kaleidoscope-Colombia](https://github.com/Juju-16/Kaleidoscope-Colombia)）
- 主模组：[Kaleidoscope Cookery](https://github.com/KaleidoscopeMods/KaleidoscopeCookery)

## 许可

本项目以 **GNU General Public License v3.0**（`GPL-3.0-only`）发布，完整文本见仓库根目录的 [LICENSE](LICENSE)。
Copyright (C) 2026 Juju_16_, adeahejshshsh。
