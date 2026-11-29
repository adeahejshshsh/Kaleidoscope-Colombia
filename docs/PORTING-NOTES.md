# 移植说明（1.20.1 Forge → 1.21.1 NeoForge）

## 目标环境

| 项 | 值 |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.268 |
| Java | 21 |
| Gradle | 9.2.1（wrapper） |
| 构建插件 | ModDevGradle 2.0.148（官方 MDK：`NeoForgeMDKs/MDK-1.21.1-ModDevGradle`） |
| 映射 | Parchment `2024.11.17`（1.21.1） |

## 依据的官方文档

- NeoForge 1.21.1 入门与 MDK：<https://docs.neoforged.net/docs/1.21.1/gettingstarted/>
- NeoForge 1.21.1 自定义配方（Recipe / RecipeType / RecipeSerializer、MapCodec + StreamCodec）：<https://docs.neoforged.net/docs/1.21.1/resources/server/recipes/>
- NeoForge 1.21.1 `neoforge.mods.toml`：<https://docs.neoforged.net/docs/1.21.1/gettingstarted/modfiles>
- NeoForge 1.21.1 注册表与 `DeferredRegister`：<https://docs.neoforged.net/docs/1.21.1/concepts/registries>
- JEI 官方 wiki / 源码（19.71.0.475）：<https://github.com/mezz/JustEnoughItems/wiki>
- Jade 官方 wiki / 源码（15.10.6）：<https://github.com/Snownee/Jade/wiki>
- Kaleidoscope Cookery 1.21.1 配方序列化器（用于确认 JSON 字段）：<https://github.com/KaleidoscopeMods/KaleidoscopeCookery/tree/1.21.1-neoforge>

文档原文摘录保存在 `docs/nf-*.md`；JEI/Jade 的逐条 javap 核对记录在 `docs/jei-api-notes.md`、`docs/jade-api-notes.md`。

## 配方类型注册（对照官方 Custom Recipes 章节）

```java
DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, MODID);
DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);

RECIPE_TYPES.register("squeezing", () -> RecipeType.<SqueezingRecipe>simple(id("squeezing")));
RECIPE_SERIALIZERS.register("squeezing", SqueezingRecipeSerializer::new);
```

序列化器按 1.21 规范提供两个 codec：

```java
@Override public MapCodec<SqueezingRecipe> codec() { return CODEC; }
@Override public StreamCodec<RegistryFriendlyByteBuf, SqueezingRecipe> streamCodec() { return STREAM_CODEC; }
```

配方类实现 `Recipe<T extends RecipeInput>`，`T` 为 `SingleRecipeInput`（榨汁）或自定义的 `HarvestingInput`（采收）。

## 1.21 数据包格式差异（逐项改了）

| 1.20.1 | 1.21.1 | 依据 |
| --- | --- | --- |
| `data/<ns>/recipes/` | `data/<ns>/recipe/` | 官方文档 Recipes 章节首段 |
| 物品栈 `{"item": "..."}` | `{"id": "..."}` | 原版 1.21.1 `acacia_planks.json` 等 |
| `data/<ns>/loot_tables/` | `data/<ns>/loot_table/` | 原版 1.21.1 数据包布局 |
| `data/forge/loot_modifiers/global_loot_modifiers.json` + `kaleidoscope_cookery:addition` | `data/neoforge/loot_modifiers/global_loot_modifiers.json` + `neoforge:add_table` | Kaleidoscope Cookery 1.21.1 jar 内的同名文件 |
| `BlockBehaviour.Properties.copy(...)` | `ofFullCopy(...)` | 1.21 官方映射 |
| 方块交互 `use(...)` | `useItemOn(...)` / `useWithoutItem(...)`，返回 `ItemInteractionResult` / `InteractionResult` | 1.21.1 `BlockBehaviour` 字节码 |
| `playerWillDestroy(...)` 返回 `void` | 返回 `BlockState` | 1.21.1 `Block` 字节码 |
| `Item#getUseDuration(ItemStack)` | `getUseDuration(ItemStack, LivingEntity)` | 1.21.1 `Item` 字节码 |
| `FoodProperties.Builder#saturationMod` | `saturationModifier` | 1.21.1 字节码 |
| `RecipeManager#getRecipeFor` 返回通配 `RecipeHolder<? extends Recipe<T>>` | 返回 `RecipeHolder<T>` | 1.21.1 字节码，省去强转 |

## 主模组配方（Kaleidoscope Cookery）兼容性

对照 1.21.1-neoforge 分支源码逐字段确认：

- `chopping_board`：`result` 允许对象或数组（`Codec.either(ItemStack.CODEC, ItemStack.CODEC.listOf())`），`cut_count` 默认 3，`model_id` 可选 → 原数组写法可直接用，仅需把 `item` 改成 `id`。
- `pot`：`time`、`stir_fry_count`、`carrier`、`ingredients`、`result` 均保留。
- `stockpot`：`StockpotVisuals.CODEC` 以 `forGetter` 合并进父对象，因此 `cooking_texture` / `finished_texture` / 两个 `_bubble_color` 仍是**顶层平铺**字段；新增可选 `syrup`。

## JEI / Jade

- JEI：`@JeiPlugin` + `IModPlugin`，靠 NeoForge 的 `ModFileScanData` 扫描发现（无需 annotation processor、无需 `META-INF/services`）。两个类别继承 `AbstractRecipeCategory<T>`，只实现 `setRecipe`，重写 `createRecipeExtras` 画箭头、`getTooltip` 显示时间/成熟度、`getRegistryName` 提供数据包 ID。
- Jade：`@WailaPlugin` + `IWailaPlugin`，在 `registerClient` 里 `registerBlockComponent(provider, LimonCropBlock.class)`；provider 实现 `IBlockComponentProvider#appendTooltip(ITooltip, BlockAccessor, IPluginConfig)`，直接读 `BlockState` 的 `age`/`fruit` 属性，无需服务端数据同步。

## 验证记录

| 验证 | 结果 |
| --- | --- |
| `./gradlew build`（JDK 21，ModDevGradle） | BUILD SUCCESSFUL，产出 `kaleidoscope_colombia-1.21.1-1.0.0.jar`（126 个条目） |
| 专用服务器启动（含 Kaleidoscope Cookery 1.6.0） | `Done (9.914s)!`，`Loaded 1910 recipes`，无配方解析错误 |
| 自定义配方实际加载 | 服务端日志：`Kaleidoscope Colombia loaded 1 squeezing recipe(s) and 1 harvesting recipe(s)` |
| 注册表 | 服务端日志确认模组加载为 `Kaleidoscope Cookery: Colombia 1.0.0 (kaleidoscope_colombia)` |
| JEI / Jade | 仅编译期校验（API 由真实 jar 提供）；无图形环境，未做客户端内可视化验证 |

## 许可

移植版以 **GPL-3.0-only** 发布（`kaleidoscope-colombia-1.21.1/LICENSE`），`neoforge.mods.toml` 与 CurseForge 文案已同步。
Copyright (C) 2026 Juju_16_, adeahejshshsh。
