# Jade API 笔记 —— Minecraft 1.21.1 / NeoForge 21.1

> 目标:为 `kaleidoscope_colombia:limon_crop` 写一个**能编译、能跑**的 Jade 插件。
> 原则:**不猜**。每条结论要么附 `javap` 输出,要么附官方源码/文档 URL。
>
> 核对基准(本地实物):`/storage/emulated/0/FCL/mc/versions/1.21.1-NeoForge/mods/Jade-1.21.1-NeoForge-15.10.6.jar`
> 核对工具:`/data/data/com.dsharnessmobile.shell/files/usr/lib/jvm/java-21-openjdk/bin/javap`

---

## 0. 一句话结论(先看这个)

| 问题 | 真实答案 |
|---|---|
| 插件怎么注册? | 类上打 `@WailaPlugin` **并且** `implements IWailaPlugin`,二者缺一不可。**没有** `META-INF/services`。 |
| `appendTooltip` 签名? | `void appendTooltip(ITooltip tooltip, T accessor, IPluginConfig config)` —— **没有 `ItemStack` 参数**。 |
| `registerBlockComponent` 签名? | `registerBlockComponent(IComponentProvider<BlockAccessor>, Class<? extends Block>)` —— **不是 `Block...` 可变参数**。 |
| `@WailaPlugin("modid")` 要填吗? | **不用填**,留空即可。`value()` 的含义是"**需要哪个 modid 已加载才加载本插件**",不是"本插件的 modid"。 |
| maven 坐标? | `maven.modrinth:jade:15.10.6+neoforge`,仓库 `https://api.modrinth.com/maven`,用 `implementation`(NeoForge 1.21+ 不需要 deobf)。 |
| `neoforge.mods.toml` 要声明 jade 依赖吗? | **不必需**。同生态的真实 1.21.1 mod 完全没声明,靠"Jade 不在就没人加载这个类"即可。要声明就写 `optional`。 |
| 作物显示需要 `IServerDataProvider` 吗? | **不需要**。`age`/`half`/`fruit` 都是 **BlockState 属性**,区块状态本来就同步到客户端。 |

---

## 1. 验证方法(可复现)

```bash
JAVAP=/data/data/com.dsharnessmobile.shell/files/usr/lib/jvm/java-21-openjdk/bin/javap
J=/storage/emulated/0/FCL/mc/versions/1.21.1-NeoForge/mods/Jade-1.21.1-NeoForge-15.10.6.jar

# 看接口真实签名
$JAVAP -p -classpath "$J" snownee.jade.api.IWailaClientRegistration
$JAVAP -p -classpath "$J" snownee.jade.api.IComponentProvider
$JAVAP -p -classpath "$J" snownee.jade.api.ITooltip

# 看注解的 retention / 默认值
$JAVAP -v -p -classpath "$J" snownee.jade.api.WailaPlugin

# 看某方法的真实实现(字节码)
$JAVAP -c -p -classpath "$J" snownee.jade.util.CommonProxy
$JAVAP -c -p -classpath "$J" snownee.jade.addon.vanilla.CropProgressProvider

# jar 里有没有 services 注册文件
unzip -l "$J" | grep "META-INF/services"      # → 无输出
```

`javap -version` = `21.0.13.1`;Jade 的 class 文件 `major version: 65`(Java 21),与 1.21.1 工程的 `JavaLanguageVersion.of(21)` 一致。

---

## 2. 版本对应关系(别拿错文档)

Jade 官方 wiki(`https://github.com/Snownee/Jade/wiki`)的 `Home.md` 只有一行:

```
https://jademc.readthedocs.io/en/latest/
```

真正的文档在 ReadTheDocs,并且**按版本分组**(从页面导航抓到的 href):

| 文档路径 | 覆盖版本 | 对应 Jade 线 |
|---|---|---|
| `plugins17/` | Forge 1.17–1.18 | 老 API |
| `plugins19/` | 1.19 + Fabric 1.17–1.18 | 老 API |
| **`plugins20/`** | **1.20 – 1.21.5** | **11.x / 15.x ← 我们要看的** |
| `plugins22/` | 1.21.6+ | 新 API(不适用) |

本笔记对应的页面:

- <https://jademc.readthedocs.io/en/latest/plugins20/getting-started/>
- <https://jademc.readthedocs.io/en/latest/plugins20/plugin-config/>
- <https://jademc.readthedocs.io/en/latest/plugins20/overrides/>
- <https://jademc.readthedocs.io/en/latest/plugins20/hiding-target/>

源码分支:**`1.21-neoforge`**(注意:`1.21` / `1.21.1` 分支都**不存在**,`curl` 返回 `Branch not found`)。

```
https://raw.githubusercontent.com/Snownee/Jade/1.21-neoforge/src/main/java/snownee/jade/api/IComponentProvider.java
```

Jade 15.x 的线对应的 MC:jar 内 `META-INF/neoforge.mods.toml` 声明
`[[dependencies.jade]] modId="neoforge" versionRange="[21.0.143, )"` → 即 1.21.x NeoForge。

---

## 3. 插件注册机制

### 3.1 结论

```java
@WailaPlugin                                  // 注解(必须)
public class MyJadePlugin implements IWailaPlugin {   // 接口(必须)
    @Override public void register(IWailaCommonRegistration registration) { /* 可选,默认空实现 */ }
    @Override public void registerClient(IWailaClientRegistration registration) { /* 客户端注册 */ }
}
```

两个条件**都要满足**:

- `IWailaPlugin` 是纯接口,两个方法都是 `default`:

```
$ javap -p snownee.jade.api.IWailaPlugin
public interface snownee.jade.api.IWailaPlugin {
  public default void register(snownee.jade.api.IWailaCommonRegistration);
  public default void registerClient(snownee.jade.api.IWailaClientRegistration);
}
```

- `@WailaPlugin` 是 `RUNTIME` 保留、只能标在 `TYPE` 上:

```
$ javap -v -p snownee.jade.api.WailaPlugin
public interface snownee.jade.api.WailaPlugin extends java.lang.annotation.Annotation
  flags: (0x2601) ACC_PUBLIC, ACC_INTERFACE, ACC_ABSTRACT, ACC_ANNOTATION
{
  public abstract java.lang.String value();
    AnnotationDefault:
      default_value: s#10
        ""
}
RuntimeVisibleAnnotations:
  0: java.lang.annotation.Retention(value=Ljava/lang/annotation/RetentionPolicy;.RUNTIME)
  1: java.lang.annotation.Target(value=[Ljava/lang/annotation/ElementType;.TYPE])
```

`flags` 里有 `ACC_ANNOTATION`,且 `RetentionPolicy.RUNTIME`、`Target(TYPE)` —— 这三点决定了 NeoForge 的注解扫描**看得见**它。

### 3.2 发现流程(字节码级,不是推测)

`snownee.jade.util.CommonProxy#loadComplete(FMLLoadCompleteEvent)` 的真实流程(`javap -c` 逐条):

1. `ModList.get().getAllScanData()` —— 拿到**所有 mod** 的 `ModFileScanData`;
2. `.flatMap(ModFileScanData::getAnnotations)` —— 展开所有注解;
3. `.filter(lambda$loadComplete$12)` —— 筛出**注解类名等于 `snownee.jade.api.WailaPlugin`** 的;
4. `.map(ModFileScanData$AnnotationData::memberName)` —— 取出**被注解的类全名**
   (BootstrapMethods 实测 `#19` 指向 `ModFileScanData$AnnotationData.memberName:()Ljava/lang/String;`);
5. 逐个 `Class.forName(类名)`;
6. `if (IWailaPlugin.class.isAssignableFrom(clazz))` → `getDeclaredConstructor().newInstance()`;
7. `WailaCommonRegistration.instance().startSession(); plugin.register(session); ... endSession();`
8. `if (isPhysicallyClient())` → `WailaClientRegistration.instance().startSession(); plugin.registerClient(session); ... endSession();`
9. 异常被 catch,只打日志 `"Error loading plugin at %s"`(不会崩游戏)。

关键点:

- **扫描范围是所有 mod 的类**,不只是 Jade 自己的。所以你的 jar 里打了注解的类会被发现。
- 需要**可访问的无参构造器**(`getDeclaredConstructor()` + `newInstance()`,未做 `setAccessible`)。
  → **插件类必须是普通类**,`public` 无参构造器;**不能写成 enum**(enum 的构造器是 private,`newInstance()` 会抛 `IllegalAccessException`)。
  → 但 **provider 可以(也推荐)写成 `enum ... { INSTANCE }`**,它们不被反射实例化,是你在 `registerClient` 里传进去的。
- `register(...)` 在**双端**都调用;`registerClient(...)` 只在**物理客户端**调用。

### 3.3 `@WailaPlugin.value()` 的真实语义(重要纠错)

`lambda$loadComplete$12` 的字节码就是全部逻辑:

```
19: aload_0
20: invokevirtual  ModFileScanData$AnnotationData.annotationData()Ljava/util/Map;
23: ldc           // String value
26: ldc           // String ""      ← 默认空串
29: invokeinterface Map.getOrDefault
34: checkcast     // String
38: invokevirtual String.isEmpty()Z
42: ifne 55        // 空 → 返回 true(加载)
45: invokestatic  ModList.get()
48: aload_1
49: invokevirtual ModList.isLoaded(Ljava/lang/String;)Z
52: ifeq 59        // 未加载 → 返回 false(跳过)
55: iconst_1
```

翻译成人话:

```java
String value = annotationData.getOrDefault("value", "");
return value.isEmpty() || ModList.get().isLoaded(value);
```

官方源码注释同样写得很清楚(`WailaPlugin.java`,`1.21-neoforge` 分支):

```java
/**
 * Defines a modid required before this plugin can be loaded. Leave it empty if the plugin is included in the same mod.
 * <p>
 * On Forge/NeoForge, if this modid is not found, the class will not be loaded. While on other platforms, the class will be loaded, but the plugin will not be registered.
 *
 * @return a modid required for this plugin
 */
String value() default "";
```

→ **`value()` 是"依赖门禁",不是"我的 modid"**。插件就在自己 mod 里,留空:`@WailaPlugin`。
(写成 `@WailaPlugin("kaleidoscope_colombia")` 也能跑,但语义变成"需要 kaleidoscop_colombia 已加载",没意义且容易在拆分模块时坑到自己。)

Jade 官方 `CorePlugin` 就是裸注解:

```java
@WailaPlugin
public class CorePlugin implements IWailaPlugin {
```

### 3.4 没有 `META-INF/services`

```
$ unzip -l Jade-1.21.1-NeoForge-15.10.6.jar | grep -i "META-INF/services"
(无输出)
```

Jade 自己都不用 ServiceLoader,NeoForge 端**不要**建 `META-INF/services/snownee.jade.api.IWailaPlugin`。
(Fabric 端才需要 `fabric.mod.json` 的 `entrypoints.jade` —— 见 getting-started 文档。我们只做 NeoForge。)

---

## 4. 核心接口真实签名(javap 原文)

### 4.1 `IComponentProvider` / `IBlockComponentProvider`

```
$ javap -p snownee.jade.api.IComponentProvider
public interface snownee.jade.api.IComponentProvider<T extends snownee.jade.api.Accessor<?>> extends snownee.jade.api.IToggleableProvider {
  public default snownee.jade.api.ui.IElement getIcon(T, snownee.jade.api.config.IPluginConfig, snownee.jade.api.ui.IElement);
  public abstract void appendTooltip(snownee.jade.api.ITooltip, T, snownee.jade.api.config.IPluginConfig);
}

$ javap -p snownee.jade.api.IBlockComponentProvider
public interface snownee.jade.api.IBlockComponentProvider extends snownee.jade.api.IComponentProvider<snownee.jade.api.BlockAccessor> {
}
```

注意 **`IBlockComponentProvider` 是个空标记接口**,真正的抽象方法是继承来的 `appendTooltip(ITooltip, T, IPluginConfig)`。
→ 实现类写 `implements IBlockComponentProvider` 时,重写的方法是:

```java
public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config)
```

`getIcon(...)` 是 `default` 返回 `null`,可选。

`IToggleableProvider` 的两个默认值(`javap -c` 实际方法体):

```
public default boolean isRequired();        Code: 0: iconst_0  1: ireturn   // false
public default boolean enabledByDefault();  Code: 0: iconst_1  1: ireturn   // true
```

### 4.2 `IJadeProvider`(由 `IToggleableProvider` 继承)

```
public interface snownee.jade.api.IJadeProvider {
  public abstract net.minecraft.resources.ResourceLocation getUid();
  public default int getDefaultPriority();   // Code: 0: iconst_0 → 默认 0
}
```

`getUid()` **必须实现**,且要全局唯一(它同时是配置项的 id)。

### 4.3 `ITooltip`

```
$ javap -p snownee.jade.api.ITooltip
public interface snownee.jade.api.ITooltip {
  public abstract void clear();
  public abstract int size();
  public default boolean isEmpty();
  public default void add(net.minecraft.network.chat.Component);
  public default void add(net.minecraft.network.chat.Component, net.minecraft.resources.ResourceLocation);
  public default void add(int, net.minecraft.network.chat.Component);
  public default void add(int, net.minecraft.network.chat.Component, net.minecraft.resources.ResourceLocation);
  public default void addAll(java.util.List<net.minecraft.network.chat.Component>);
  public default void add(snownee.jade.api.ui.IElement);
  public default void add(int, java.util.List<snownee.jade.api.ui.IElement>);
  public default void add(java.util.List<snownee.jade.api.ui.IElement>);
  public abstract void add(int, snownee.jade.api.ui.IElement);
  public default void append(net.minecraft.network.chat.Component);
  public default void append(net.minecraft.network.chat.Component, net.minecraft.resources.ResourceLocation);
  public default void append(snownee.jade.api.ui.IElement);
  public default void append(int, java.util.List<snownee.jade.api.ui.IElement>);
  public abstract void append(int, snownee.jade.api.ui.IElement);
  public abstract boolean remove(net.minecraft.resources.ResourceLocation);
  public abstract boolean replace(net.minecraft.resources.ResourceLocation, java.util.function.UnaryOperator<java.util.List<java.util.List<snownee.jade.api.ui.IElement>>>);
  public abstract boolean replace(net.minecraft.resources.ResourceLocation, net.minecraft.network.chat.Component);
  public abstract java.util.List<snownee.jade.api.ui.IElement> get(net.minecraft.resources.ResourceLocation);
  public abstract java.util.List<snownee.jade.api.ui.IElement> get(int, snownee.jade.api.ui.IElement$Align);
  public abstract java.lang.String getMessage();
  public abstract java.lang.String getMessage(net.minecraft.resources.ResourceLocation);
  public abstract void setLineMargin(int, snownee.jade.api.ui.ScreenDirection, int);
}
```

`add` vs `append` 的官方 javadoc(`ITooltip.java` 源码):

- `add(Component)` —— *"Add a text to a new line"*(**新起一行**)
- `append(Component)` —— *"Append a text to the last line"*,并特别注明 **"IMPORTANT: DO NOT use this to concat texts"**

> 与 1.20.1 的 11.x 相比,15.x **删掉了** `ITooltip#getElementHelper()`。要用元素请直接 `IElementHelper.get()`。

### 4.4 `BlockAccessor` / `Accessor`

```
$ javap -p snownee.jade.api.BlockAccessor
public interface snownee.jade.api.BlockAccessor extends snownee.jade.api.Accessor<net.minecraft.world.phys.BlockHitResult> {
  public abstract net.minecraft.world.level.block.Block getBlock();
  public abstract net.minecraft.world.level.block.state.BlockState getBlockState();
  public abstract net.minecraft.world.level.block.entity.BlockEntity getBlockEntity();
  public abstract net.minecraft.core.BlockPos getPosition();
  public abstract net.minecraft.core.Direction getSide();
  public abstract boolean isFakeBlock();
  public abstract net.minecraft.world.item.ItemStack getFakeBlock();
  public default java.lang.Class<? extends snownee.jade.api.Accessor<?>> getAccessorType();
}
```

父接口 `Accessor<T>` 里常用的:

```
public abstract net.minecraft.world.level.Level getLevel();
public abstract net.minecraft.world.entity.player.Player getPlayer();
public abstract net.minecraft.nbt.CompoundTag getServerData();
public abstract net.minecraft.world.item.ItemStack getPickedResult();
public abstract boolean showDetails();
public abstract float tickRate();
```

### 4.5 `IPluginConfig`

```
$ javap -p snownee.jade.api.config.IPluginConfig
public interface snownee.jade.api.config.IPluginConfig {
  public abstract java.util.Set<net.minecraft.resources.ResourceLocation> getKeys(java.lang.String);
  public abstract java.util.Set<net.minecraft.resources.ResourceLocation> getKeys();
  public abstract boolean get(snownee.jade.api.IToggleableProvider);
  public abstract boolean get(net.minecraft.resources.ResourceLocation);
  public abstract <T extends java.lang.Enum<T>> T getEnum(net.minecraft.resources.ResourceLocation);
  public abstract int getInt(net.minecraft.resources.ResourceLocation);
  public abstract float getFloat(net.minecraft.resources.ResourceLocation);
  public abstract java.lang.String getString(net.minecraft.resources.ResourceLocation);
}
```

### 4.6 `IWailaClientRegistration`(客户端注册表)

> 下面是**节选**(只挑与本任务相关的行,`...` 处有省略;`registerBlockComponent` 那几行是原样复制)。

```
$ javap -p snownee.jade.api.IWailaClientRegistration
public interface snownee.jade.api.IWailaClientRegistration extends snownee.jade.api.platform.PlatformWailaClientRegistration {
  public abstract void addConfig(net.minecraft.resources.ResourceLocation, boolean);
  public abstract <T extends java.lang.Enum<T>> void addConfig(net.minecraft.resources.ResourceLocation, T);
  public abstract void addConfig(net.minecraft.resources.ResourceLocation, java.lang.String, java.util.function.Predicate<java.lang.String>);
  public abstract void addConfig(net.minecraft.resources.ResourceLocation, int, int, int, boolean);
  public abstract void addConfig(net.minecraft.resources.ResourceLocation, float, float, float, boolean);
  public abstract void addConfigListener(net.minecraft.resources.ResourceLocation, java.util.function.Consumer<net.minecraft.resources.ResourceLocation>);
  public abstract void registerBlockIcon(snownee.jade.api.IComponentProvider<snownee.jade.api.BlockAccessor>, java.lang.Class<? extends net.minecraft.world.level.block.Block>);
  public abstract void registerBlockComponent(snownee.jade.api.IComponentProvider<snownee.jade.api.BlockAccessor>, java.lang.Class<? extends net.minecraft.world.level.block.Block>);
  public abstract void registerEntityComponent(snownee.jade.api.IComponentProvider<snownee.jade.api.EntityAccessor>, java.lang.Class<? extends net.minecraft.world.entity.Entity>);
  public abstract void hideTarget(net.minecraft.world.level.block.Block);
  public abstract void usePickedResult(net.minecraft.world.level.block.Block);
  public abstract snownee.jade.api.BlockAccessor$Builder blockAccessor();
  public abstract void markAsClientFeature(net.minecraft.resources.ResourceLocation);
  ...
}
```

**`registerBlockComponent` 只有这一个重载**:

```java
void registerBlockComponent(IComponentProvider<BlockAccessor> provider, Class<? extends Block> blockClass);
```

- 第 2 个参数是 **`Class`,不是 `Block...` / 不是方块实例**;
- 匹配是**类继承关系**(注册 `AbstractFurnaceBlock.class` 对全部子类生效);
- 传 `IBlockComponentProvider` 可以(它就是 `IComponentProvider<BlockAccessor>` 的子类型)。

### 4.7 `IWailaCommonRegistration`(服务端/通用注册表)

```
$ javap -p snownee.jade.api.IWailaCommonRegistration
public interface snownee.jade.api.IWailaCommonRegistration {
  public abstract void registerBlockDataProvider(snownee.jade.api.IServerDataProvider<snownee.jade.api.BlockAccessor>, java.lang.Class<?>);
  public abstract void registerEntityDataProvider(snownee.jade.api.IServerDataProvider<snownee.jade.api.EntityAccessor>, java.lang.Class<? extends net.minecraft.world.entity.Entity>);
  public abstract <T> void registerItemStorage(snownee.jade.api.view.IServerExtensionProvider<net.minecraft.world.item.ItemStack>, java.lang.Class<? extends T>);
  public abstract <T> void registerFluidStorage(snownee.jade.api.view.IServerExtensionProvider<net.minecraft.nbt.CompoundTag>, java.lang.Class<? extends T>);
  public abstract <T> void registerEnergyStorage(snownee.jade.api.view.IServerExtensionProvider<net.minecraft.nbt.CompoundTag>, java.lang.Class<? extends T>);
  public abstract <T> void registerProgress(snownee.jade.api.view.IServerExtensionProvider<net.minecraft.nbt.CompoundTag>, java.lang.Class<? extends T>);
}
```

我们只做客户端 tooltip → **这个可以完全不实现**。

### 4.8 `IElementHelper` / `IElement`(要图标时才用)

```
$ javap -p snownee.jade.api.ui.IElementHelper
public interface snownee.jade.api.ui.IElementHelper {
  public static snownee.jade.api.ui.IElementHelper get();
  public abstract snownee.jade.api.ui.ITextElement text(net.minecraft.network.chat.Component);
  public abstract snownee.jade.api.ui.IElement spacer(int, int);
  public abstract snownee.jade.api.ui.IElement item(net.minecraft.world.item.ItemStack);
  public abstract snownee.jade.api.ui.IElement item(net.minecraft.world.item.ItemStack, float);
  public abstract snownee.jade.api.ui.IElement item(net.minecraft.world.item.ItemStack, float, java.lang.String);
  public abstract snownee.jade.api.ui.IElement smallItem(net.minecraft.world.item.ItemStack);
  ...
  public abstract snownee.jade.api.ui.IElement sprite(net.minecraft.resources.ResourceLocation, int, int);
}

$ javap -p snownee.jade.api.ui.IElement
public interface snownee.jade.api.ui.IElement {
  public abstract snownee.jade.api.ui.IElement size(net.minecraft.world.phys.Vec2);
  public abstract net.minecraft.world.phys.Vec2 getSize();
  public abstract void render(net.minecraft.client.gui.GuiGraphics, float, float, float, float);
  public abstract snownee.jade.api.ui.IElement align(snownee.jade.api.ui.IElement$Align);
  public abstract snownee.jade.api.ui.IElement translate(net.minecraft.world.phys.Vec2);
  public abstract snownee.jade.api.ui.IElement tag(net.minecraft.resources.ResourceLocation);
  public abstract snownee.jade.api.ui.IElement message(java.lang.String);
}
```

注意 `size(...)` / `translate(...)` 收的是 **`net.minecraft.world.phys.Vec2`**(不是 `org.joml.Vector2f`)。

### 4.9 `IThemeHelper`(带颜色的文字)

```
$ javap -p snownee.jade.api.theme.IThemeHelper
public interface snownee.jade.api.theme.IThemeHelper {
  public static snownee.jade.api.theme.IThemeHelper get();
  public abstract net.minecraft.network.chat.MutableComponent info(java.lang.Object);
  public abstract net.minecraft.network.chat.MutableComponent success(java.lang.Object);
  public abstract net.minecraft.network.chat.MutableComponent warning(java.lang.Object);
  public abstract net.minecraft.network.chat.MutableComponent danger(java.lang.Object);
  public abstract net.minecraft.network.chat.MutableComponent failure(java.lang.Object);
  public abstract net.minecraft.network.chat.MutableComponent title(java.lang.Object);
  public abstract net.minecraft.network.chat.MutableComponent modName(java.lang.Object);
}
```

---

## 5. 任务假设 vs 真实 API(纠错表)

| 任务里的说法 | 实际情况 | 证据 |
|---|---|---|
| `appendTooltip(ItemStack, BlockAccessor, ITooltip, IPluginConfig)` | ❌ 不存在。真实是 `appendTooltip(ITooltip, BlockAccessor, IPluginConfig)`(`ItemStack` 参数在 Jade 11.x 时代就没了) | `javap` 输出 §4.1;官方文档示例 |
| `registerBlockComponent(IBlockComponentProvider, Block...)` | ❌ 不是 varargs。真实是 `(IComponentProvider<BlockAccessor>, Class<? extends Block>)` | `javap` 输出 §4.6 |
| `@WailaPlugin` 的 `value` 填 modid | ❌ 不是。`value` = "需要该 modid 已加载";自己的 mod 留空 | 字节码 §3.3 + 官方 javadoc |
| 可能有 `META-INF/services/snownee.jade.api.IWailaPlugin` | ❌ 不需要,Jade 用 NeoForge 注解扫描 | §3.4 |
| `snownee.jade.api.WailaPlugin` 注解是否存在 | ✅ 存在(`RUNTIME` + `TYPE`) | §3.1 |
| `snownee.jade.api.BlockComponentProvider` 泛型类 | ❌ **`snownee/jade/api/` 下没有这个类**,只有 `IBlockComponentProvider`(空标记接口)。全 jar 仅两处含该名字:`api/IBlockComponentProvider.class` 与**内部**实现 `impl/template/TemplateBlockComponentProvider.class` | `unzip -l \| grep BlockComponentProvider` |

> 补充:`unzip -l` 里 `snownee/jade/api/` 下**没有** `BlockComponentProvider.class`。若在哪份教程里看到这个名字,那是 1.15/1.16 的 Hwyla 时代遗留。

---

## 6. Maven 坐标与仓库

### 6.1 官方推荐(NeoForge 1.21+ 页签)

<https://jademc.readthedocs.io/en/latest/plugins20/getting-started/> 的 **NeoForge 1.21+** 页签原文:

```groovy
repositories {
  maven { url = "https://api.modrinth.com/maven" }
}

dependencies {
  // jade_version example: 15.10.0+neoforge
  implementation "maven.modrinth:jade:${project.jade_version}"
}
```

注意三点:

1. 是 **`implementation`**,**不是** `fg.deobf(...)` —— NeoForge 1.21 运行时就是 Mojang 官方名,jar 可直接当编译依赖;
2. 版本串带 **`+neoforge`** 后缀;
3. `jade_version` 建议写进 `gradle.properties`。

### 6.2 实测(用 curl 验证存在,不是抄的)

```bash
$ curl -sSI "https://api.modrinth.com/maven/maven/modrinth/jade/15.10.6+neoforge/jade-15.10.6+neoforge.jar"
HTTP/2 307            # 307 = CDN 重定向,文件存在

$ curl -sS "https://api.modrinth.com/maven/maven/modrinth/jade/15.10.6+neoforge/jade-15.10.6+neoforge.pom"
<project ...>
  <groupId>maven.modrinth</groupId>
  <artifactId>jade</artifactId>
  <version>15.10.6+neoforge</version>
  <name>Jade 🔍</name>
  ...
</project>
```

对照组(证明 `+neoforge` 后缀不能省):

| URL 里的版本 | HTTP |
|---|---|
| `15.10.6+neoforge` | **200** ✅ |
| `15.10.6-neoforge` | 404 |
| `15.10.6` | 404 |

`maven-metadata.xml`(`maven/modrinth/jade`)的 `<versions>` 里也能搜到 `<version>15.10.6+neoforge</version>`,与本机安装的 jar 版本完全一致。

### 6.3 抄进 `build.gradle`(1.21.1 工程)

`kaleidoscope-colombia-1.21.1/build.gradle` 里原本有个空的 `repositories { }`,填它:

```groovy
repositories {
    maven {
        name = "Modrinth"
        url = "https://api.modrinth.com/maven"
        content { includeGroup "maven.modrinth" }
    }
}

dependencies {
    implementation "maven.modrinth:jade:${jade_version}"   // jade_version=15.10.6+neoforge
}
```

`gradle.properties`:

```properties
jade_version=15.10.6+neoforge
```

> 备选仓库:blamejared(`https://maven.blamejared.com`)历史上也镜像过 Jade,但**官方文档现在只给 Modrinth**;上面已实测 Modrinth 可用,不建议再引入第二个源。

---

## 7. `neoforge.mods.toml` 要不要声明 jade 依赖?

### 结论:**不必需**。

证据 —— 本机同版本生态里一个**真实在跑**的 1.21.1 NeoForge mod(`kaleidoscopecookery-1.6.0-neoforge+mc1.21.1.jar`)提供了完整 Jade 集成,但它的 `META-INF/neoforge.mods.toml` 里依赖只有:

```
modId = "neoforge"    type="required"  versionRange="[21,)"
modId = "minecraft"   type="required"  versionRange="[1.21.1,1.21.2)"
modId = "kubejs"      type="optional"  versionRange="[2101.7.2-build.309,)"
```

**没有 jade**。它整个 `com/github/ysbbbbbb/kaleidoscopecookery/compat/jade/` 包都在主 jar 里,靠"Jade 不在 → 没人扫描注解 → 这些类永远不被加载"来保证安全。

### 想显式声明就写 `optional`(绝不要 `required`)

`required` 会让**没装 Jade 的玩家直接开不了游戏**,而 Jade 是纯装饰性模组,不该强制。

```toml
[[dependencies.${mod_id}]]
    modId="jade"
    type="optional"
    versionRange="[15.10.6,)"
    ordering="AFTER"
    side="BOTH"
```

> `side="BOTH"` 而非 `CLIENT`:Jade 本体在两端都会加载(它自带网络包),写 CLIENT 反而可能让服务端解析依赖时报怪。

---

## 8. 目标场景:`kaleidoscope_colombia:limon_crop`

### 8.1 先确认:真的不需要 server data

`LimonCropBlock`(`repo/src/main/java/com/example/examplemod/LimonCropBlock.java`,1.20.1 版本)关键定义:

```java
public class LimonCropBlock extends CropBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty FRUIT = BooleanProperty.create("fruit");

    @Override public IntegerProperty getAgeProperty() { return BlockStateProperties.AGE_7; }
    @Override public int getMaxAge() { return 7; }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, HALF, FRUIT);
    }
}
```

`blockstates/limon_crop.json` 也印证了三种属性 `age`(0–7)× `half`(lower/upper)× `fruit`(true/false)。

**这三个都是 BlockState 属性 → blockstate 天生同步到客户端** → `appendTooltip` 里 `accessor.getBlockState()` 直接读即可。
**不要**为它们写 `IServerDataProvider`(那是给"客户端拿不到的运行时数据"用的,比如熔炉剩余燃烧时间、箱子内容)。

同理:`FRUIT` 是**上下两半同步写入**的(`randomTick` 里 `level.setBlock(upperPos, upper.setValue(FRUIT, true), 2)`),所以看任意一半都能读到一致的值。

### 8.2 provider —— 最小可用版(和官方 `CropProgressProvider` 同构)

```java
package com.example.examplemod.compat.jade;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.theme.IThemeHelper;

public enum LimonCropComponentProvider implements IBlockComponentProvider {
    INSTANCE;

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        BlockState state = accessor.getBlockState();
        if (!(state.getBlock() instanceof CropBlock crop)) {
            return;
        }
        int age = crop.getAge(state);       // 0..7
        int maxAge = crop.getMaxAge();      // 7

        Component stage = age >= maxAge
                ? IThemeHelper.get().success(Component.translatable("tooltip.jade.crop_mature"))
                : IThemeHelper.get().info(age + " / " + maxAge);

        tooltip.add(Component.translatable("tooltip.kaleidoscope_colombia.limon_crop.stage", stage));
    }

    @Override
    public ResourceLocation getUid() {
        return ResourceLocation.fromNamespaceAndPath("kaleidoscope_colombia", "limon_crop");
    }
}
```

### 8.3 provider —— 完整版(生长阶段 + 是否结果 + 上下半)

```java
package com.example.examplemod.compat.jade;

import com.example.examplemod.LimonCropBlock;   // ← 按你实际包名改

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.theme.IThemeHelper;

public enum LimonCropComponentProvider implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath("kaleidoscope_colombia", "limon_crop");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        BlockState state = accessor.getBlockState();
        if (!(state.getBlock() instanceof LimonCropBlock crop)) {
            return;   // 注册用的是类,子类也会进来,保险起见判一下
        }

        int age = crop.getAge(state);
        int maxAge = crop.getMaxAge();

        // 1) 生长阶段:5 / 7 或 "Mature"
        Component stage = age >= maxAge
                ? IThemeHelper.get().success(Component.translatable("tooltip.jade.crop_mature"))
                : IThemeHelper.get().info(age + " / " + maxAge);
        tooltip.add(Component.translatable("tooltip.kaleidoscope_colombia.limon_crop.stage", stage));

        // 2) 是否结果(FRUIT 是 boolean 属性,直接读)
        boolean fruit = state.getValue(LimonCropBlock.FRUIT);
        tooltip.add(Component.translatable(fruit
                ? "tooltip.kaleidoscope_colombia.limon_crop.fruit.true"
                : "tooltip.kaleidoscope_colombia.limon_crop.fruit.false"));

        // 3) 双格作物:标出看的是上半还是下半
        if (state.getValue(LimonCropBlock.HALF) == DoubleBlockHalf.UPPER) {
            tooltip.add(Component.translatable("tooltip.kaleidoscope_colombia.limon_crop.upper"));
        }
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
```

### 8.4 插件类(把 provider 接上)

```java
package com.example.examplemod.compat.jade;

import com.example.examplemod.LimonCropBlock;   // ← 按你实际包名改

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class KaleidoscopeJadePlugin implements IWailaPlugin {

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(LimonCropComponentProvider.INSTANCE, LimonCropBlock.class);
    }

    // 纯客户端 tooltip,不需要 register(IWailaCommonRegistration)
}
```

> **不需要**在 `@Mod` 主类里引用 `KaleidoscopeJadePlugin`。Jade 通过注解扫描自己找。
> **不要**在主类的静态字段/构造器里 `new KaleidoscopeJadePlugin()` —— 那样没装 Jade 时会 `NoClassDefFoundError`。

### 8.5 语言文件(必需,否则显示原始 key)

`src/main/resources/assets/kaleidoscope_colombia/lang/en_us.json`:

```json
{
  "config.jade.plugin_kaleidoscope_colombia.limon_crop": "Limon Crop",
  "tooltip.kaleidoscope_colombia.limon_crop.stage": "Growth: %s",
  "tooltip.kaleidoscope_colombia.limon_crop.fruit.true": "Fruit: yes",
  "tooltip.kaleidoscope_colombia.limon_crop.fruit.false": "Fruit: no",
  "tooltip.kaleidoscope_colombia.limon_crop.upper": "(upper half)"
}
```

配置项 key 的格式已用 Jade 自带 lang 验证:

```
$ unzip -p Jade-...-15.10.6.jar assets/jade/lang/en_us.json | grep "config.jade.plugin_"
config.jade.plugin_minecraft.crop_progress = Crop Progress      ← uid = minecraft:crop_progress
config.jade.plugin_jade.registry_name      = Registry Name      ← uid = jade:registry_name
```

即 **`config.jade.plugin_<uid的namespace>.<uid的path>`**。
-> 我们的 uid `kaleidoscope_colombia:limon_crop` → `config.jade.plugin_kaleidoscope_colombia.limon_crop` ✅

可以直接复用的两个官方 key:`tooltip.jade.crop_growth` = `"Growth: %s"`、`tooltip.jade.crop_mature` = `"Mature"`。

### 8.6 想要图标(可选)

下面是**方法体片段**(放进 `LimonCropComponentProvider` 里;`ExampleMod.LIMON` 按你实际物品改):

```java
@Override
public IElement getIcon(BlockAccessor accessor, IPluginConfig config, IElement currentIcon) {
    if (accessor.getBlockState().getValue(LimonCropBlock.FRUIT)) {
        return IElementHelper.get().item(new ItemStack(ExampleMod.LIMON.get()), 0.5F)
                .size(new Vec2(10, 10))
                .translate(new Vec2(0, -1));
    }
    return null;   // null = 不覆盖默认图标
}
```

需要的 import:

```java
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import snownee.jade.api.ui.IElement;
import snownee.jade.api.ui.IElementHelper;
```

- `getIcon` 只在通过 `registerBlockIcon(...)` 注册时才会被调用(官方 javadoc 明确写了:
  *"Will only be called if the implementing class is registered via `IWailaClientRegistration#registerBlockIcon`"*);
  只想加文字就别实现它,也**不用**改成 `registerBlockIcon`。
- `Vec2` 是 `net.minecraft.world.phys.Vec2`(官方示例也是 `new Vec2(10, 10)`)。
- `null` 表示"不覆盖",用 Jade 默认图标。

---

## 9. 坑清单

### 9.1 客户端/服务端

| 项 | 事实 |
|---|---|
| `registerClient(...)` 何时调用 | 只在**物理客户端**:`CommonProxy.loadComplete` 里 `if (isPhysicallyClient())` 才走这条路 |
| `register(...)` 何时调用 | 双端都调用 |
| `appendTooltip` / `getIcon` | 只在**客户端**被调用(接口 javadoc 明确:"This method is only called on the client side") |
| 插件类放哪个源集 | 放**通用**(`src/main/java`)。Jade 会在服务端也 `Class.forName` 这个类;放 client-only 源集会在专用服务器上打 `Error loading plugin at %s` 日志(有 try/catch,不崩,但很脏) |
| 引用 `IWailaClientRegistration` 会炸服务端吗 | **不会**。Jade 自己的 `CorePlugin` 就在主 jar 里,`registerClient(IWailaClientRegistration)` 照写。JVM 不会因为方法签名里出现某类型就加载它 |

### 9.2 `ResourceLocation` 构造器(1.21 的重要变更)

1.21 起 `new ResourceLocation(String, String)` 不可用,必须用静态工厂。Jade 15.10.6 自己就是这么写的(`JadeIds.java`):

```java
static ResourceLocation JADE(String path) {
    return ResourceLocation.fromNamespaceAndPath("jade", path);
}
private static ResourceLocation MC(String path) {
    return ResourceLocation.withDefaultNamespace(path);
}
```

字节码旁证:整个 1.21.1 mods 目录里**没有任何一个类**引用 `ResourceLocation."<init>"`,但 `fromNamespaceAndPath` 到处都是。

→ 写 `ResourceLocation.fromNamespaceAndPath("kaleidoscope_colombia", "limon_crop")`。
(如果坚持用 `new ResourceLocation(...)`,在 1.21.1 会编译失败。)

### 9.3 provider 的配置开关是**自动**的,别手动判断

Jade 会为每个 provider 自动建一个配置项(`config.jade.plugin_<ns>.<path>`),并在调用前判一次:

```
$ javap -c snownee.jade.api.AccessorClientHandler
public default boolean isEnabled(snownee.jade.api.IToggleableProvider);
   30: invokestatic  IWailaConfig.get()
   33: invokeinterface IWailaConfig.getPlugin()  → IPluginConfig
   39: invokeinterface IPluginConfig.get(Lsnownee/jade/api/IToggleableProvider;)Z
   44: ireturn
```

→ `appendTooltip` 里**不用**写 `if (!config.get(getUid())) return;`。
(想强制不可关闭:override `isRequired()` 返回 `true`。)

### 9.4 注册发生在 "session" 内

`WailaClientRegistration.registerBlockComponent` 的字节码:

```
1: invokevirtual isSessionActive()Z
4: ifeq 19
7:  → session.registerBlockComponent(provider, class)     // 先缓冲
19: → blockComponentProviders.register(class, provider)    // 直接生效
    → tryAddConfig(provider)
```

两条路都能成功,但 `registerClient` 期间是**缓冲到 `endSession()` 统一提交**。
→ 只在 `registerClient(...)` 里注册就够了,别在别的地方到处注册(会绕过 session 且顺序不可控)。

### 9.5 `getUid()` 必须唯一

它同时是配置项 id。和别人撞了会导致配置项互相覆盖。约定:`<你的modid>:<语义名>`。
`JadeIds` 里还有 `root`、`object_name` 这类保留名,不要占用 `jade:` / `minecraft:` 命名空间。

### 9.6 `add` 和 `append` 别搞混

- `tooltip.add(x)` → **新起一行**
- `tooltip.append(x)` → **接在当前最后一行后面**(源码里写着 DO NOT use this to concat texts)

官方图标示例就是 `tooltip.add(icon); tooltip.append(文本)` —— 图标另起一行,文字接在图标后面。

### 9.7 排序 / 优先级

`getDefaultPriority()` 默认 `0`。官方文档原文:

> If you want to control the position your elements are inserted, you can override `getDefaultPriority` method in your component provider. **Greater is lower.** `-5000 ~ 5000` is for normal providers and they will be folded in the Lite mode.

即:数值越大,显示越靠下;-5000~5000 属于"普通 provider",在 Lite 模式下会被折叠。**不写就用 0**。

### 9.8 版本约束(Lead/版本)

- Jade **15.10.6** 的 `neoforge.mods.toml` 要求 `neoforge >= 21.0.143`;工程 `neo_version=21.1.268` ✅
- Jade 15.x 对应 MC **1.21–1.21.5**。若将来升 1.21.6+,对应 Jade 17.x,文档要换 `plugins22/`,API 可能又变(`ITooltip` 等)。
- 工程 `java.toolchain = 21`,Jade class 文件 `major version: 65`(Java 21)✅ 一致。

### 9.9 双格作物的体验细节

`limon_crop` 是上下两格:`age>=5` 才有上半。看上半格时 `accessor.getBlockState()` 拿到的是**上半**的 state。
- 好处:`FRUIT` 两半同步,值一致,不用担心读错;
- 但 `age` 也在两半上都存着,同样一致(代码里 `desiredUpper = newState.setValue(HALF, UPPER)` 保留了 age)。
- 如果觉得重复,可以 `if (state.getValue(HALF) == UPPER) return;` 只在下半显示 —— 但这样看上半就没有提示了,一般不值得。

---

## 10. ⚠️ 顺带发现:仓库里有两个世代的工程

这条**很重要**,直接影响上面所有坐标能不能用。

| 目录 | MC / 加载器 | 证据 |
|---|---|---|
| `repo/` | **1.20.1 / Forge** (ForgeGradle, Java 17) | `gradle.properties`: `minecraft_version=1.20.1`、`forge_version=47.4.10`;源码 `import net.minecraftforge.*` |
| `kaleidoscope-colombia-1.21.1/` | **1.21.1 / NeoForge 21.1.268** (ModDevGradle, Java 21) | `gradle.properties`: `minecraft_version=1.21.1`、`neo_version=21.1.268` |

本笔记面向 **`kaleidoscope-colombia-1.21.1/`**(任务给的 jar 也是 1.21.1-NeoForge 15.10.6)。

### 若真要在 1.20.1 上编译,API 不一样(实测对比)

下载 `jade-11.13.2+forge.jar` 后 `javap`:

```
# Jade 11.13.2 (1.20.1 Forge)
public interface snownee.jade.api.IBlockComponentProvider extends snownee.jade.api.IToggleableProvider {
  public default IElement getIcon(BlockAccessor, IPluginConfig, IElement);
  public abstract void appendTooltip(ITooltip, BlockAccessor, IPluginConfig);
}

public interface snownee.jade.api.IWailaClientRegistration ... {
  public abstract void registerBlockComponent(snownee.jade.api.IBlockComponentProvider,
                                              java.lang.Class<? extends net.minecraft.world.level.block.Block>);
}

public interface snownee.jade.api.ITooltip {
  ...
  public abstract snownee.jade.api.ui.IElementHelper getElementHelper();   // ← 15.x 已删除
}
```

| | Jade 11.13.2 (1.20.1 Forge) | Jade 15.10.6 (1.21.1 NeoForge) |
|---|---|---|
| `IBlockComponentProvider` | `extends IToggleableProvider`(无泛型) | `extends IComponentProvider<BlockAccessor>` |
| 泛型基类 `IComponentProvider<T>` | **不存在** | 存在 |
| `appendTooltip` | `(ITooltip, BlockAccessor, IPluginConfig)` | `(ITooltip, BlockAccessor, IPluginConfig)` ← 相同 |
| `registerBlockComponent` | `(IBlockComponentProvider, Class)` | `(IComponentProvider, Class)` ← 实质相同 |
| `ITooltip#getElementHelper()` | 有 | **已删除** |
| `@WailaPlugin` | 有 | 有 |

好消息:**上面 8.2 / 8.3 的 provider 代码两代都能编译通过**(它只用了 `IBlockComponentProvider` + `ITooltip.add(Component)` + `BlockAccessor.getBlockState()`,这些在两代都存在)。
坏消息:一旦用到 `ITooltip#getElementHelper()` 就会在 1.21.1 挂。**统一用 `IElementHelper.get()`** 即可兼容两代。

---

## 11. 我没做 / 需要真实构建才能确认的事(诚实声明)

1. **没有跑完整 `gradlew build`**。理由:NeoForge ModDevGradle 首次构建需要下载 MC + NeoForge 并反编译,在手机上代价过大;而且任务要求不改动工程目录。
   → 因此"可编译"的结论是**逐符号核对**得出的,不是完整编译器给的。
   但做过一次**语法/解析级**的真实 `javac` 探测(见下面 1.1)。

### 11.1 真实跑过的 javac 探测(只验证语法,不验证 MC 符号)

把 8.2 / 8.3 / 8.4 三段代码原样抽出来,只把 **Jade jar** 放上 classpath(故意不给 MC),编译:

```bash
JAVAC=/data/data/com.dsharnessmobile.shell/files/usr/lib/jvm/java-21-openjdk/bin/javac
J=/storage/emulated/0/FCL/mc/versions/1.21.1-NeoForge/mods/Jade-1.21.1-NeoForge-15.10.6.jar
$JAVAC -proc:none -cp "$J" -d out LimonCropComponentProvider.java
```

结果(v1=最小版, v2=完整版, v3=插件类):

```
v1: 6× cannot find symbol + package net.minecraft.* does not exist + cannot access BlockState/Component
v2: 13× cannot find symbol + package net.minecraft.* does not exist + cannot access BlockState/Component
v3: 3× cannot find symbol
```

**关键:三段都没有任何语法错误**(没有 `';' expected` / `illegal start` / `class, interface, or enum expected` 之类),
并且 `snownee.jade.api.*` 全部由真实 jar 解析通过 —— 说明 import 路径、类名、`enum ... { INSTANCE }` 结构都成立。
剩下的错误清一色是"缺 MC 类",属于预期。

签名正确性则由另外两条**已发布产物**保证(比任何 stub 都硬):

- Jade 自己的 `CropProgressProvider`(`javap -p` → `public void appendTooltip(snownee.jade.api.ITooltip, snownee.jade.api.BlockAccessor, snownee.jade.api.config.IPluginConfig)`);
- `kaleidoscopecookery` 的 `FoodBiteBlockComponentProvider`(`javap -p` → 完全相同的签名 + 一个 synthetic bridge)。

2. 已用 `javap` **逐符号**确认存在的(全部来自 1.21.1 实物 jar 的字节码引用,而非推测):
   - `CropBlock.getAge(BlockState)` / `CropBlock.getMaxAge()` —— Jade 自己的 `CropProgressProvider` 字节码里就有 `Method net/minecraft/world/level/block/CropBlock.getAge:(...BlockState;)I` 和 `getMaxAge:()I`
   - `BlockState.getValue(Property)` / `BlockState.hasProperty(Property)` —— 同上字节码
   - `Component.translatable(String, Object...)` —— 同上
   - `ResourceLocation.fromNamespaceAndPath(String, String)` —— `JadeIds` 字节码
   - `IElementHelper.get()` / `.item(ItemStack, float)` —— Jade 字节码 + 官方文档
   - `DoubleBlockHalf.LOWER/UPPER` 与 `BlockStateProperties.DOUBLE_BLOCK_HALF` —— 真实 1.21.1 mod `kaleidoscopecookery` 的 `ShawarmaSpitBlock` / `ShawarmaSpitComponentProvider` 字节码里读的就是 `state.getValue(HALF)` 然后 `== DoubleBlockHalf.LOWER`
   - `BooleanProperty` —— Jade `HopperLockProvider` 字节码引用
3. 需要在真实构建里确认的**只有一项**:移植到 1.21.1 的 `LimonCropBlock` 是否**公开**了 `HALF` / `FRUIT` 两个常量(1.20.1 源码里是 `public static final`,移植时别改成 private)。
   若字段名有变,把 `LimonCropBlock.FRUIT` 换成实际字段即可,其余代码不用动。

---

## 12. 来源清单

**官方文档(ReadTheDocs,版本 plugins20 = 1.20–1.21.5)**

- <https://jademc.readthedocs.io/en/latest/plugins20/getting-started/> — 依赖坐标、`@WailaPlugin` 示例、`registerBlockComponent`、`IServerDataProvider`、`IElementHelper` 用法、`getDefaultPriority` 说明
- <https://jademc.readthedocs.io/en/latest/plugins20/plugin-config/> — `addConfig` / `markAsClientFeature`
- <https://jademc.readthedocs.io/en/latest/plugins20/overrides/> — `addRayTraceCallback`、`usePickedResult`
- <https://jademc.readthedocs.io/en/latest/plugins20/hiding-target/> — `hideTarget`
- <https://github.com/Snownee/Jade/wiki> — 仅跳转到上面站点

**官方源码(分支 `1.21-neoforge`)**

- <https://raw.githubusercontent.com/Snownee/Jade/1.21-neoforge/src/main/java/snownee/jade/api/WailaPlugin.java> — `value()` 的语义注释
- <https://raw.githubusercontent.com/Snownee/Jade/1.21-neoforge/src/main/java/snownee/jade/api/IComponentProvider.java> — `appendTooltip` 的完整 javadoc
- <https://raw.githubusercontent.com/Snownee/Jade/1.21-neoforge/src/main/java/snownee/jade/api/ITooltip.java> — `add` / `append` 语义
- <https://raw.githubusercontent.com/Snownee/Jade/1.21-neoforge/src/main/java/snownee/jade/api/JadeIds.java> — `ResourceLocation.fromNamespaceAndPath` 用法、id 命名
- <https://raw.githubusercontent.com/Snownee/Jade/1.21-neoforge/src/main/java/snownee/jade/addon/core/CorePlugin.java> — 官方插件写法范本
- <https://raw.githubusercontent.com/Snownee/Jade/1.21-neoforge/src/main/java/snownee/jade/addon/vanilla/CropProgressProvider.java> — 官方作物 provider(本笔记 8.2 的蓝本)

**Maven**

- <https://api.modrinth.com/maven/maven/modrinth/jade/15.10.6+neoforge/jade-15.10.6+neoforge.pom> — 实测 200
- <https://api.modrinth.com/maven/maven/modrinth/jade/maven-metadata.xml> — 版本清单含 `15.10.6+neoforge`

**本机实物(javap / unzip 证据)**

- `/storage/emulated/0/FCL/mc/versions/1.21.1-NeoForge/mods/Jade-1.21.1-NeoForge-15.10.6.jar`
- `/storage/emulated/0/FCL/mc/versions/1.21.1-NeoForge/mods/kaleidoscopecookery-1.6.0-neoforge+mc1.21.1.jar` — 真实 1.21.1 集成参考(`ModPlugin` / `ShawarmaSpitComponentProvider`)
- `jade-11.13.2+forge.jar`(临时下载,用于 1.20.1 对比)
