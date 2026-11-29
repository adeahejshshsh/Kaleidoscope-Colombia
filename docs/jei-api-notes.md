# JEI 1.21.1 / NeoForge 21.1 插件 API 研究笔记（实测版）

> 目标：为 Kaleidoscope Colombia 的 JEI 集成给出**可编译**的准确 API 用法。
> 原则：所有签名以**本地 jar 的 javap 输出**为准（`jei-1.21.1-neoforge-19.71.0.475.jar`），
> 官方 wiki / GitHub 源码只作为语义与最佳实践来源，且**已标注版本差异**。
>
> 核实日期：2026-11-29。核实人：jei-research（子代理）。

---

## 0. 结论速查（TL;DR）

| 项目 | 结论 |
| --- | --- |
| Maven 仓库 | `https://maven.blamejared.com/`（`mezz.jei` 组） |
| 编译依赖（推荐） | `compileOnly("mezz.jei:jei-1.21.1-neoforge-api:19.71.0.475")` |
| 该 artifact 实际内容 | **只有 3 个 class**（`mezz.jei.api.neoforge.*`），真正的 API 在 `jei-1.21.1-common-api`，由 POM 传递依赖带入 |
| 运行时依赖 | `localRuntime("mezz.jei:jei-1.21.1-neoforge:19.71.0.475")` |
| JEI 19.71.0.475 硬性要求 | NeoForge `[21.1.238,)`、`mezz_config [0.6.10,1.0.0)` |
| 本机实例 NeoForge | **21.1.267**（满足要求） |
| 插件发现 | `@JeiPlugin` 注解 + **无参构造器**；靠 NeoForge `ModFileScanData`（ASM）扫描，**不需要 annotation processor，也不需要 `META-INF/services`** |
| `@JeiPlugin` 保留策略 | 默认 **CLASS**（编译产物里是 `RuntimeInvisibleAnnotations`）→ 反射拿不到，只能用 ASM 扫描，因此必须在自己 mod 的 jar 里 |
| `IRecipeCategory` 必须实现的方法 | **只有 4 个**：`getRecipeType` / `getTitle` / `getIcon` / `setRecipe`；继承 `AbstractRecipeCategory` 后只剩 `setRecipe` |
| 自定义 RecipeType | `RecipeType.create(String namespace, String path, Class<? extends T>)` |
| 鼠标坐标类型 | ⚠️ `double`（不是 `int`），这是最常见的移植错误 |
| 编译验证 | 骨架 5 个文件 + 全签名探针（19 个 `@Override`）`javac` 通过：**exit 0**，只有 deprecation/removal 警告，无 error |

---

## 1. 环境与版本核实

### 1.1 本地 jar

```bash
$ ls -la /storage/emulated/0/FCL/mc/versions/1.21.1-NeoForge/mods/jei-1.21.1-neoforge-19.71.0.475.jar
-rw-rw----. 1 u0_a0 media_rw 7091096 Nov 22 08:33 .../jei-1.21.1-neoforge-19.71.0.475.jar
```

jar 内 `META-INF/neoforge.mods.toml`（`unzip -p <jar> META-INF/neoforge.mods.toml`）实测：

```toml
modId="jei"
version="19.71.0.475"
displayTest="IGNORE_SERVER_VERSION"

[[dependencies.jei]]
    modId="mezz_config"
    type="required"
    versionRange="[0.6.10,1.0.0)"
    ordering="AFTER"

[[dependencies.jei]]
    modId="neoforge"
    type="required"
    versionRange="[21.1.238,)"     # ← 关键：低于这个版本 JEI 不加载
```

> 实例里已装 `mods/mezz_config-1.21.1-neoforge-0.7.1-standalone.jar`，与 `[0.6.10,1.0.0)` 相符。
> **打包分发时不需自带** mezz_config，但开发环境 `runClient` 必须能解析到它，否则 JEI 起不来。

### 1.2 本机 NeoForge 版本

```bash
$ grep -oE "21\.1\.[0-9]+" /storage/emulated/0/FCL/mc/versions/1.21.1-NeoForge/1.21.1-NeoForge.json | sort -u
21.1.267
```
→ 21.1.267 ≥ 21.1.238，满足 JEI 19.71.0.475 的最低要求。

### 1.3 重要：GitHub 源码比 jar 新

`1.21.1` 分支 HEAD 的 `gradle.properties` 是 `specificationVersion=19.76.1`，比本地 jar（19.71.0.475）新。
实测差异例子：HEAD 的 `IModPlugin` 里有 `onRuntimeRefreshed()`（`PluginCaller` 会调用），
但 **19.71.0.475 的 jar 里没有这个方法**：

```bash
$ javap -p -classpath <jar> mezz.jei.api.IModPlugin | grep onRuntime
# （无输出）
```

**所以：签名一律以 javap 为准，不要照抄 wiki/HEAD 源码。** 本笔记已经做过这一步。

---

## 2. Maven 仓库与坐标

### 2.1 仓库

```gradle
repositories {
    maven { url = "https://maven.blamejared.com/" }
}
```

### 2.2 坐标与版本存在性（已核实）

`https://maven.blamejared.com/mezz/jei/jei-1.21.1-neoforge-api/maven-metadata.xml`
实测共 **273** 个版本，`<latest>19.76.1.483</latest>`，并且**确实包含 19.71.0.475**（第 276 行）：

```xml
      <version>19.71.0.475</version>
```

同版本 `19.71.0.47x` 全家桶：`470 471 472 473 474 475`。

文件级验证（HTTP 206 = Range 请求成功，说明文件真实存在）：

```bash
$ curl -s -o /dev/null -w "%{http_code}\n" \
  https://maven.blamejared.com/mezz/jei/jei-1.21.1-neoforge-api/19.71.0.475/jei-1.21.1-neoforge-api-19.71.0.475.pom
206
$ curl -s -o /dev/null -w "%{http_code}\n" \
  https://maven.blamejared.com/mezz/jei/jei-1.21.1-neoforge/19.71.0.475/jei-1.21.1-neoforge-19.71.0.475.jar
206
```

### 2.3 ⚠️ `-neoforge-api` 是个"薄" jar（很容易误会）

下载后实测**只有 3 个 class、2774 字节**：

```bash
$ unzip -l jei-1.21.1-neoforge-api-19.71.0.475.jar
  mezz/jei/api/neoforge/NeoForgeTypes$1.class
  mezz/jei/api/neoforge/NeoForgeTypes.class
  mezz/jei/api/neoforge/package-info.class
```

它的 POM 依赖 `mezz.jei:jei-1.21.1-common-api:19.71.0.475`（compile scope）：

```xml
<dependencies>
  <dependency>
    <groupId>mezz.jei</groupId>
    <artifactId>jei-1.21.1-common-api</artifactId>
    <version>19.71.0.475</version>
  </dependency>
</dependencies>
```

`jei-1.21.1-common-api-19.71.0.475.jar` 才是真正的内容（165 KB / 206 个 class，含
`IModPlugin`、`IRecipeCategory`、`RecipeType`、`AbstractRecipeCategory` 等）。

**实践含义**：

* 只写 `-neoforge-api` 就够了（Gradle 会自动带出 `-common-api`）。
* 如果你手动 `compileOnly` 只挂 `-common-api`，会**缺 `NeoForgeTypes`**（流体等 NeoForge 专属 ingredient）。
* 老 1.20.1 模板里那两行注释就是这两个 artifact：
  ```gradle
  // compileOnly fg.deobf("mezz.jei:jei-${mc_version}-common-api:${jei_version}")
  // compileOnly fg.deobf("mezz.jei:jei-${mc_version}-forge-api:${jei_version}")
  ```
  1.21.1 NeoForge **不需要 `fg.deobf`**（JEI 以 Mojang 官方名发布，`net.minecraft.resources.ResourceLocation` 等）。

### 2.4 推荐的 build.gradle 片段（NeoGradle 7 / ModDevGradle）

来源：wiki `Getting-Started-[Minecraft-1.21-and-1.21.1]`（NeoForge 段落）。

```gradle
repositories {
    maven { url = "https://maven.blamejared.com/" }
}

configurations {
    localRuntime {
        canBeConsumed = false
        canBeResolved = false
    }
    runtimeClasspath.extendsFrom localRuntime
}

dependencies {
    // 只编译期可见，不进运行时 —— 玩家自己装 JEI
    compileOnly("mezz.jei:jei-1.21.1-neoforge-api:19.71.0.475")
    // 开发环境里把完整 JEI 拉进游戏，方便测试
    localRuntime("mezz.jei:jei-1.21.1-neoforge:19.71.0.475")
}
```

`gradle.properties`：

```properties
mc_version=1.21.1
jei_version=19.71.0.475   # 与本机 mods 目录里的 jar 保持一致
```

> 为什么用 `compileOnly`：JEI 是可选依赖，玩家不装 JEI 时你的 mod 也必须能加载。
> 因此**任何直接引用 JEI 类的代码都必须是"只在 JEI 存在时才加载"的类**（见 §7.3）。

---

## 3. 插件发现机制（@JeiPlugin）

### 3.1 结论

* 必须给插件类加 `@mezz.jei.api.JeiPlugin`。
* 必须有 **public 无参构造器**。
* **不需要** annotation processor。
* **不需要** `META-INF/services/mezz.jei.api.IModPlugin`（实测 JEI 自己的 jar 里也没有这个文件：

  ```bash
  $ unzip -l jei-...jar | grep "META-INF/services"
  ... META-INF/services/mezz.jei.common.platform.IPlatformHelper
  ... META-INF/services/mezz.jei.modshade.org.apache.lucene.*
  # 没有 IModPlugin 的 services 文件
  ```
  ）
* Fabric 才需要 `fabric.mod.json` 的 `jei_mod_plugin` entrypoint；NeoForge/Forge 不需要。

### 3.2 源码依据（NeoForge 侧）

`NeoForge/src/main/java/mezz/jei/neoforge/startup/ForgePluginFinder.java`（分支 1.21.1）：

```java
public static List<IModPlugin> getModPlugins() {
    return getInstances(JeiPlugin.class, IModPlugin.class);
}

private static <T> List<T> getInstances(Class<?> annotationClass, Class<T> instanceClass) {
    Type annotationType = Type.getType(annotationClass);
    List<ModFileScanData> allScanData = ModList.get().getAllScanData();
    Set<String> pluginClassNames = new LinkedHashSet<>();
    for (ModFileScanData scanData : allScanData) {
        for (ModFileScanData.AnnotationData a : scanData.getAnnotations()) {
            if (Objects.equals(a.annotationType(), annotationType)) {
                pluginClassNames.add(a.memberName());
            }
        }
    }
    return getInstances(pluginClassNames, instanceClass);
}
// getInstances(...) 里：getDeclaredConstructor() → newInstance()
```

要点：**遍历所有 mod 的 `ModFileScanData`**（NeoForge 对每个 mod jar 做 ASM 扫描得到），
拿到带 `@JeiPlugin` 的类名后 `Class.forName` + 无参构造实例化。
→ 插件类必须**真的编译进你的 mod jar**（或至少在被扫描的 class 输出目录里）。
→ 构造器不能有参数，也不能抛异常（否则 JEI 只记一条 error 日志然后静默跳过）。

### 3.3 `@JeiPlugin` 是 CLASS 保留（这解释了为什么用 ASM）

`Common/src/api/java/mezz/jei/api/JeiPlugin.java` 全文：

```java
package mezz.jei.api;
/**
 * This annotation lets JEI detect mod plugins.
 * All {@link IModPlugin} must have this annotation and a constructor with no arguments.
 */
public @interface JeiPlugin {
}
```

没有 `@Retention` → 默认 **CLASS**。实测我用 javac 编译出的插件类：

```bash
$ javap -v -classpath out com.example.examplemod.jei.KaleidoscopeJeiPlugin | tail
RuntimeInvisibleAnnotations:
  0: #167()
    mezz.jei.api.JeiPlugin
```

`RuntimeInvisibleAnnotations` 正是 CLASS 保留的表现：**运行时反射拿不到**（`getAnnotation` 返回 null），
但字节码里有 → ASM `ModFileScanData` 能读到。所以"用注解但不用注解处理器"是成立的。

### 3.4 插件阶段是否只在客户端

`NeoForge/.../JustEnoughItemsClient.java` 第 59 行才调用 `ForgePluginFinder.getModPlugins()`，
而它只在 `dist.isClient()` 时被 `JustEnoughItemsClientSafeRunner.registerClient()` 触发
（`JustEnoughItems.java`：`if (dist.isClient()) { clientSafeRunner.registerClient(); }`）。

→ **`registerCategories` / `registerRecipes` / `registerRecipeCatalysts` 只在物理客户端执行**，
可以放心引用 `GuiGraphics`、`IDrawable` 等客户端类型。
但仍建议把 JEI 相关类放在独立包/类里，避免被服务端的 `@Mod` 主类静态引用（见 §7.3）。

---

## 4. 关键类型签名（javap 实测，19.71.0.475）

javap 命令模板：

```bash
JAR=/storage/emulated/0/FCL/mc/versions/1.21.1-NeoForge/mods/jei-1.21.1-neoforge-19.71.0.475.jar
JAVAP=/data/data/com.dsharnessmobile.shell/files/usr/lib/jvm/java-21-openjdk/bin/javap
$JAVAP -p -classpath "$JAR" mezz.jei.api.IModPlugin
```

### 4.1 `mezz.jei.api.IModPlugin`

```
public interface mezz.jei.api.IModPlugin {
  public abstract net.minecraft.resources.ResourceLocation getPluginUid();        // ← 唯一必须实现
  public default void configureJei(mezz.jei.api.runtime.IJeiFeatures);
  public default void registerItemSubtypes(mezz.jei.api.registration.ISubtypeRegistration);
  public default <T> void registerFluidSubtypes(mezz.jei.api.registration.ISubtypeRegistration, mezz.jei.api.helpers.IPlatformFluidHelper<T>);
  public default void registerIngredients(mezz.jei.api.registration.IModIngredientRegistration);
  public default void registerExtraIngredients(mezz.jei.api.registration.IExtraIngredientRegistration);
  public default void registerIngredientAliases(mezz.jei.api.registration.IIngredientAliasRegistration);
  public default void registerAdvancedSearch(mezz.jei.api.registration.IAdvancedSearchRegistration);
  public default void registerModInfo(mezz.jei.api.registration.IModInfoRegistration);
  public default void registerCategories(mezz.jei.api.registration.IRecipeCategoryRegistration);
  public default void registerVanillaCategoryExtensions(mezz.jei.api.registration.IVanillaCategoryExtensionRegistration);
  public default void registerRecipes(mezz.jei.api.registration.IRecipeRegistration);
  public default void registerRecipeTransferHandlers(mezz.jei.api.registration.IRecipeTransferRegistration);
  public default void registerRecipeCatalysts(mezz.jei.api.registration.IRecipeCatalystRegistration);
  public default void registerGuiHandlers(mezz.jei.api.registration.IGuiHandlerRegistration);
  public default void registerAdvanced(mezz.jei.api.registration.IAdvancedRegistration);
  public default void registerRuntime(mezz.jei.api.registration.IRuntimeRegistration);
  public default void onRuntimeAvailable(mezz.jei.api.runtime.IJeiRuntime);
  public default void onRuntimeUnavailable();
  public default void onConfigManagerAvailable(mezz.jei.api.runtime.config.IJeiConfigManager);
}
```

注意 `getPluginUid()` 返回的是 **`net.minecraft.resources.ResourceLocation`**（不是 `java.net.URI`，也不是旧的 `mezz.jei.api.recipe.RecipeType` UID 字符串）。

### 4.2 `mezz.jei.api.recipe.category.IRecipeCategory<T>`

```
public interface mezz.jei.api.recipe.category.IRecipeCategory<T> {
  public abstract mezz.jei.api.recipe.RecipeType<T> getRecipeType();
  public abstract net.minecraft.network.chat.Component getTitle();
  public default mezz.jei.api.gui.drawable.IDrawable getBackground();
  public default int getWidth();
  public default int getHeight();
  public abstract mezz.jei.api.gui.drawable.IDrawable getIcon();
  public abstract void setRecipe(mezz.jei.api.gui.builder.IRecipeLayoutBuilder, T, mezz.jei.api.recipe.IFocusGroup);
  public default void createRecipeExtras(mezz.jei.api.gui.widgets.IRecipeExtrasBuilder, T, mezz.jei.api.gui.ingredient.IRecipeSlotsView, mezz.jei.api.recipe.IFocusGroup);
  public default void createRecipeExtras(mezz.jei.api.gui.widgets.IRecipeExtrasBuilder, T, mezz.jei.api.recipe.IFocusGroup);
  public default void draw(T, mezz.jei.api.gui.ingredient.IRecipeSlotsView, net.minecraft.client.gui.GuiGraphics, double, double);
  public default void onDisplayedIngredientsUpdate(T, java.util.List<mezz.jei.api.gui.ingredient.IRecipeSlotDrawable>, mezz.jei.api.recipe.IFocusGroup);
  public default java.util.List<net.minecraft.network.chat.Component> getTooltipStrings(T, mezz.jei.api.gui.ingredient.IRecipeSlotsView, double, double);
  public default void getTooltip(mezz.jei.api.gui.builder.ITooltipBuilder, T, mezz.jei.api.gui.ingredient.IRecipeSlotsView, double, double);
  public default boolean handleInput(T, double, double, com.mojang.blaze3d.platform.InputConstants$Key);
  public default boolean isHandled(T);
  public default net.minecraft.resources.ResourceLocation getRegistryName(T);
  public default java.util.List<net.minecraft.resources.ResourceLocation> getSourceRecipeIds(T);
  public default com.mojang.serialization.Codec<T> getCodec(mezz.jei.api.helpers.ICodecHelper, mezz.jei.api.recipe.IRecipeManager);
  public default boolean needsRecipeBorder();
}
```

**只有 4 个 abstract**：`getRecipeType`、`getTitle`、`getIcon`、`setRecipe`。
其余全是 default，可以不实现。

各方法语义（源码 `Common/src/api/java/mezz/jei/api/recipe/category/IRecipeCategory.java`）：

| 方法 | 说明 / 默认行为 |
| --- | --- |
| `getRecipeType()` | 返回本类别处理的 `RecipeType<T>`（自 9.5.0） |
| `getTitle()` | 页面顶部标题（`Component`，建议 `Component.translatable`） |
| `getIcon()` | 标签页图标，最大 16×16；**返回 null 时 JEI 用第一个 catalyst 当图标** |
| `setRecipe(builder, recipe, focuses)` | 必实现；填 slot 供显示**和搜索**用（自 9.4.0） |
| `getWidth()` / `getHeight()` | 默认取自 `getBackground()`；**若背景为 null 且没重写会抛 `IllegalStateException`** |
| `getBackground()` | `@Deprecated(since="19.19.0", forRemoval=true)`，默认返回 `null`。建议不要再用，改为重写宽高 + 在 `draw` 里画背景 |
| `draw(recipe, slotsView, guiGraphics, mouseX, mouseY)` | 自绘内容；**mouseX/mouseY 是 `double`**，坐标相对 recipe 左上角 |
| `createRecipeExtras(builder, recipe, focuses)` | 推荐用它加箭头/火焰/文字/按钮/输入处理器（自 19.6.0）；旧的 4 参重载已废弃 |
| `getTooltipStrings(...)` | `@Deprecated(since="19.5.4")`，返回 `List<Component>`；空列表=无 tooltip |
| `getTooltip(tooltip, ...)` | 新的 tooltip 写法（自 19.5.4），默认会转调 `getTooltipStrings` |
| `handleInput(...)` | `@Deprecated(since="19.6.0")`，改用 `IRecipeExtrasBuilder#addInputHandler` |
| `isHandled(recipe)` | 默认 true；返回 false 则该配方不显示 |
| `getRegistryName(recipe)` | 默认：若 recipe 是 `RecipeHolder` 返回其 id，否则 **null**；用于 tooltip / 复制配方 id / 书签 |
| `getSourceRecipeIds(recipe)` | 自 19.64.0；默认基于 `getRegistryName`，过滤 null 与以 `/` 开头的合成 id |
| `getCodec(codecHelper, recipeManager)` | 自 19.9.0；书签序列化用，默认走慢路径 |
| `needsRecipeBorder()` | 默认 true；自己画了明显边框可返回 false |

### 4.3 `mezz.jei.api.recipe.category.AbstractRecipeCategory<T>`

**强烈建议继承它**（省掉 4 个样板方法）：

```
public abstract class mezz.jei.api.recipe.category.AbstractRecipeCategory<T>
        implements mezz.jei.api.recipe.category.IRecipeCategory<T> {
  public mezz.jei.api.recipe.category.AbstractRecipeCategory(mezz.jei.api.recipe.RecipeType<T>,
      net.minecraft.network.chat.Component, mezz.jei.api.gui.drawable.IDrawable, int, int);
  public final mezz.jei.api.recipe.RecipeType<T> getRecipeType();
  public final net.minecraft.network.chat.Component getTitle();
  public final mezz.jei.api.gui.drawable.IDrawable getIcon();
  public final int getWidth();
  public final int getHeight();
}
```

构造器参数顺序：`(RecipeType, title, icon, width, height)`；四个 getter 都是 `final`（不能重写）。

### 4.4 `mezz.jei.api.recipe.RecipeType<T>`

```
public final class mezz.jei.api.recipe.RecipeType<T> {
  public static <T> mezz.jei.api.recipe.RecipeType<T> create(java.lang.String, java.lang.String, java.lang.Class<? extends T>);
  public static <R extends net.minecraft.world.item.crafting.Recipe<?>> mezz.jei.api.recipe.RecipeType<net.minecraft.world.item.crafting.RecipeHolder<R>> createFromVanilla(net.minecraft.world.item.crafting.RecipeType<R>);
  public static <R extends ...> mezz.jei.api.recipe.RecipeType<RecipeHolder<R>> createRecipeHolderType(net.minecraft.resources.ResourceLocation);
  public static <R extends ...> java.util.function.Supplier<mezz.jei.api.recipe.RecipeType<RecipeHolder<R>>> createFromDeferredVanilla(java.util.function.Supplier<net.minecraft.world.item.crafting.RecipeType<R>>);
  public mezz.jei.api.recipe.RecipeType(net.minecraft.resources.ResourceLocation, java.lang.Class<? extends T>);
  public net.minecraft.resources.ResourceLocation getUid();
  public java.lang.Class<? extends T> getRecipeClass();
  public boolean equals(java.lang.Object);
  public int hashCode();
  public java.lang.String toString();
}
```

自定义配方用 `RecipeType.create(namespace, path, YourRecipe.class)`；
若配方本身是原版 `Recipe` 类型，也可 `createFromVanilla(RecipeType)`（返回 `RecipeHolder<R>` 版本）。
`RecipeType` 有 `equals/hashCode`（基于 uid + class），但**实践上仍应保持单一静态实例**。

### 4.5 注册接口

```
public interface mezz.jei.api.registration.IRecipeCategoryRegistration {
  public abstract mezz.jei.api.helpers.IJeiHelpers getJeiHelpers();
  public abstract void addRecipeCategories(mezz.jei.api.recipe.category.IRecipeCategory<?>...);
}

public interface mezz.jei.api.registration.IRecipeCatalystRegistration {
  public abstract mezz.jei.api.runtime.IIngredientManager getIngredientManager();
  public abstract mezz.jei.api.helpers.IJeiHelpers getJeiHelpers();
  public abstract void addRecipeCatalysts(mezz.jei.api.recipe.RecipeType<?>, net.minecraft.world.level.ItemLike...);
  public default void addRecipeCatalysts(mezz.jei.api.recipe.RecipeType<?>, net.minecraft.world.item.ItemStack...);
  public abstract void addRecipeCatalyst(mezz.jei.api.recipe.RecipeType<?>, java.util.function.Consumer<mezz.jei.api.gui.builder.IIngredientAcceptor<?>>);
  public abstract <T> void addRecipeCatalysts(mezz.jei.api.recipe.RecipeType<?>, mezz.jei.api.ingredients.IIngredientType<T>, java.util.List<T>);
  public default void addRecipeCatalyst(net.minecraft.world.level.ItemLike, mezz.jei.api.recipe.RecipeType<?>...);
  public default void addRecipeCatalyst(net.minecraft.world.item.ItemStack, mezz.jei.api.recipe.RecipeType<?>...);
  public abstract <T> void addRecipeCatalyst(mezz.jei.api.ingredients.IIngredientType<T>, T, mezz.jei.api.recipe.RecipeType<?>...);
}

public interface mezz.jei.api.registration.IRecipeRegistration {
  public abstract mezz.jei.api.helpers.IJeiHelpers getJeiHelpers();
  public abstract mezz.jei.api.runtime.IIngredientManager getIngredientManager();
  public abstract mezz.jei.api.recipe.vanilla.IVanillaRecipeFactory getVanillaRecipeFactory();
  public default mezz.jei.api.runtime.IIngredientVisibility getIngredientVisibility();
  public abstract <T> void addRecipes(mezz.jei.api.recipe.RecipeType<T>, java.util.List<T>);
  public abstract <T> void addIngredientInfo(T, mezz.jei.api.ingredients.IIngredientType<T>, net.minecraft.network.chat.Component...);
  public abstract <T> void addIngredientInfo(java.util.List<T>, mezz.jei.api.ingredients.IIngredientType<T>, net.minecraft.network.chat.Component...);
  public default void addIngredientInfo(net.minecraft.world.level.ItemLike, net.minecraft.network.chat.Component...);
  public default void addItemStackInfo(net.minecraft.world.item.ItemStack, net.minecraft.network.chat.Component...);
  public default void addItemStackInfo(java.util.List<net.minecraft.world.item.ItemStack>, net.minecraft.network.chat.Component...);
}
```

**注意方法名**：是 `addRecipeCatalysts`（复数，ItemLike 可变参数版本；单个物品也用它），
不是老的 `addRecipeCatalyst(RecipeType, Object...)`。单数重载是"一个催化剂 → 多个 RecipeType"的方向。

### 4.6 GUI 相关

```
public interface mezz.jei.api.gui.builder.IRecipeLayoutBuilder {
  public default mezz.jei.api.gui.builder.IRecipeSlotBuilder addInputSlot(int, int);
  public default mezz.jei.api.gui.builder.IRecipeSlotBuilder addInputSlot();
  public default mezz.jei.api.gui.builder.IRecipeSlotBuilder addOutputSlot(int, int);
  public default mezz.jei.api.gui.builder.IRecipeSlotBuilder addOutputSlot();
  public default mezz.jei.api.gui.builder.IRecipeSlotBuilder addSlot(mezz.jei.api.recipe.RecipeIngredientRole, int, int);
  public abstract mezz.jei.api.gui.builder.IRecipeSlotBuilder addSlot(mezz.jei.api.recipe.RecipeIngredientRole);
  public abstract mezz.jei.api.gui.builder.IRecipeSlotBuilder addSlotToWidget(...);
  public abstract mezz.jei.api.gui.builder.IIngredientAcceptor<?> addInvisibleIngredients(mezz.jei.api.recipe.RecipeIngredientRole);
  public abstract void moveRecipeTransferButton(int, int);
  public abstract void setShapeless();
  public abstract void setShapeless(int, int);
  public abstract void createFocusLink(mezz.jei.api.gui.builder.IIngredientAcceptor<?>...);
  public abstract void createFocusLink(java.util.Collection<? extends mezz.jei.api.gui.builder.IIngredientAcceptor<?>>);
}

public interface mezz.jei.api.gui.drawable.IDrawable {
  public abstract int getWidth();
  public abstract int getHeight();
  public default void draw(net.minecraft.client.gui.GuiGraphics);
  public abstract void draw(net.minecraft.client.gui.GuiGraphics, int, int);
  public default void draw(net.minecraft.client.gui.GuiGraphics, int, int, mezz.jei.api.ingredients.rendering.IIngredientRenderContext);
}

public interface mezz.jei.api.gui.ingredient.IRecipeSlotsView {
  public abstract java.util.List<mezz.jei.api.gui.ingredient.IRecipeSlotView> getSlotViews();
  public default java.util.List<mezz.jei.api.gui.ingredient.IRecipeSlotView> getSlotViews(mezz.jei.api.recipe.RecipeIngredientRole);
  public default java.util.Optional<mezz.jei.api.gui.ingredient.IRecipeSlotView> findSlotByName(java.lang.String);
}

public interface mezz.jei.api.recipe.IFocusGroup {
  public abstract boolean isEmpty();
  public abstract java.util.List<mezz.jei.api.recipe.IFocus<?>> getAllFocuses();
  public abstract java.util.stream.Stream<mezz.jei.api.recipe.IFocus<?>> getFocuses(mezz.jei.api.recipe.RecipeIngredientRole);
  public abstract <T> java.util.stream.Stream<mezz.jei.api.recipe.IFocus<T>> getFocuses(mezz.jei.api.ingredients.IIngredientType<T>);
  public abstract <T> java.util.stream.Stream<mezz.jei.api.recipe.IFocus<T>> getFocuses(mezz.jei.api.ingredients.IIngredientType<T>, mezz.jei.api.recipe.RecipeIngredientRole);
  public default java.util.stream.Stream<mezz.jei.api.recipe.IFocus<net.minecraft.world.item.ItemStack>> getItemStackFocuses();
  public default java.util.stream.Stream<mezz.jei.api.recipe.IFocus<net.minecraft.world.item.ItemStack>> getItemStackFocuses(mezz.jei.api.recipe.RecipeIngredientRole);
}
```

`IGuiHelper`（只列常用，全部为 javap 实测）：

```
public default mezz.jei.api.gui.drawable.IDrawableStatic createDrawable(net.minecraft.resources.ResourceLocation, int, int, int, int);
public abstract mezz.jei.api.gui.drawable.IDrawableBuilder drawableBuilder(net.minecraft.resources.ResourceLocation, int, int, int, int);
public default mezz.jei.api.gui.drawable.IDrawable createDrawableItemStack(net.minecraft.world.item.ItemStack);
public default mezz.jei.api.gui.drawable.IDrawable createDrawableItemLike(net.minecraft.world.level.ItemLike);
public abstract <V> mezz.jei.api.gui.drawable.IDrawable createDrawableIngredient(mezz.jei.api.ingredients.IIngredientType<V>, V);
public abstract mezz.jei.api.gui.drawable.IDrawableStatic getSlotDrawable();
public abstract mezz.jei.api.gui.drawable.IDrawableStatic getOutputSlot();
public abstract mezz.jei.api.gui.drawable.IDrawableStatic getRecipeArrow();
public abstract mezz.jei.api.gui.drawable.IDrawableAnimated createAnimatedRecipeArrow(int);
public abstract mezz.jei.api.gui.drawable.IDrawableStatic createBlankDrawable(int, int);
```

`IRecipeSlotBuilder` 常用链式方法（`addInputSlot(...)` 之后）：

```
addIngredients(net.minecraft.world.item.crafting.Ingredient)          // default
addItemStack(net.minecraft.world.item.ItemStack)                      // default
addItemStacks(java.util.List<ItemStack>)                              // default
addIngredient(IIngredientType, I) / addIngredients(IIngredientType, List<I>)
addFluidStack(Fluid) / addFluidStack(Fluid, long)
setStandardSlotBackground()
setOutputSlotBackground()
setSlotName(String)
addRichTooltipCallback(IRecipeSlotRichTooltipCallback)                 // 加 slot tooltip 的推荐方式
setCustomRenderer(IIngredientType<T>, IIngredientRenderer<T>)
```

`VanillaTypes`（实测确实存在）：

```
public final class mezz.jei.api.constants.VanillaTypes {
  public static final mezz.jei.api.ingredients.IIngredientTypeWithSubtypes<net.minecraft.world.item.Item, net.minecraft.world.item.ItemStack> ITEM_STACK;
}
```

注意：这个版本 `VanillaTypes` **只有 `ITEM_STACK`**（流体在 NeoForge 侧走 `mezz.jei.api.neoforge.NeoForgeTypes`，来自 `-neoforge-api` 那个薄 jar）。

### 4.7 `IRecipeExtrasBuilder` 里加箭头（19.71 的正确写法）

```
public default void addAnimatedRecipeArrow(int ticksPerCycle, int xPos, int yPos);   // @Deprecated(since="19.19.1", forRemoval=true)
public abstract mezz.jei.api.gui.placement.IPlaceable<?> addAnimatedRecipeArrow(int ticksPerCycle);  // @Deprecated(since="19.51.0", forRemoval=true)
public abstract mezz.jei.api.gui.widgets.IDrawableWidget addAnimatedRecipeArrowWidget(int ticksPerCycle);  // ← 用这个
```

`IDrawableWidget` 自带 `IDrawableWidget setPosition(int, int)`，所以：

```java
builder.addAnimatedRecipeArrowWidget(recipe.ticks()).setPosition(52, 19);
```

wiki 上的 `builder.addAnimatedRecipeArrow(200).setPosition(45, 19)` 在 19.71 仍能编译，但**已被标记为移除**。

---

## 5. 自定义 RecipeType 的创建

```java
public static final RecipeType<JuicingRecipe> JUICING =
    RecipeType.create("kaleidoscope_colombia", "juicing", JuicingRecipe.class);
```

* 全名：`mezz.jei.api.recipe.RecipeType.create(String namespace, String path, Class<? extends T> recipeClass)`
* namespace 用你的 mod id；path 小写、唯一。
* 也可以用 public 构造器 `new RecipeType<>(ResourceLocation, Class<? extends T>)`，效果等价。
* **同一个 RecipeType 实例**必须贯穿：`IRecipeCategory#getRecipeType()`、`addRecipes(...)`、
  `addRecipeCatalysts(...)`、recipe transfer handler、click area。写成 `public static final` 最省事。
* 配方类**不必**是原版 `Recipe`；任意 POJO / record 都行。

---

## 6. 为自定义配方注册 catalyst

```java
@Override
public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
    registration.addRecipeCatalysts(JUICING, ExampleMod.EXPRIMIDOR_DE_LIMONES.get()); // Item
    registration.addRecipeCatalysts(HARVESTING, ModBlocks.LIMON_CROP.get());          // Block（Block implements ItemLike）
}
```

* 签名：`addRecipeCatalysts(RecipeType<?>, ItemLike...)`。
* `Block` 与 `Item` 都 `implements ItemLike`，所以方块/物品都能直接传。
* 效果：在 JEI 里对着该物品按 `U` 能看到这些配方，且该物品会出现在类别标签页的"用途/来源"里。
* 注意 `DeferredRegister` 的 holder 要 `.get()`（1.20.1 的 `RegistryObject` 与 1.21.1 的 `DeferredHolder` 都有 `get()`）。
* 其它重载：`addRecipeCatalysts(RecipeType, ItemStack...)`、`addRecipeCatalyst(RecipeType, Consumer<IIngredientAcceptor<?>>)`（复杂催化剂，如带 NBT/流体的机器）、
  `addRecipeCatalyst(ItemLike, RecipeType<?>...)`（一个物品对多个类别）。

---

## 7. 最小插件骨架（已通过 javac 验证）

文件目录：`docs/jei-plugin-skeleton/com/example/examplemod/jei/`
（5 个文件，可直接复制到 `src/main/java/com/example/examplemod/jei/`）

### 7.1 `KaleidoscopeJeiPlugin.java`

```java
package com.example.examplemod.jei;

import java.util.List;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.ModBlocks;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

@JeiPlugin
public class KaleidoscopeJeiPlugin implements IModPlugin {
	public static final String MODID = "kaleidoscope_colombia";

	private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(MODID, "jei_plugin");

	public static final RecipeType<JuicingRecipe> JUICING =
		RecipeType.create(MODID, "juicing", JuicingRecipe.class);
	public static final RecipeType<HarvestingRecipe> HARVESTING =
		RecipeType.create(MODID, "harvesting", HarvestingRecipe.class);

	@Override
	public ResourceLocation getPluginUid() {
		return UID;
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
		registration.addRecipeCategories(
			new JuicingRecipeCategory(guiHelper),
			new HarvestingRecipeCategory(guiHelper)
		);
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		List<JuicingRecipe> juicing = List.of(
			new JuicingRecipe(
				ResourceLocation.fromNamespaceAndPath(MODID, "juicing/limon_cortado"),
				Ingredient.of(ExampleMod.LIMON_CORTADO.get()),
				new ItemStack(ExampleMod.JUGO_DE_LIMON.get()),
				40
			)
		);
		List<HarvestingRecipe> harvesting = List.of(
			new HarvestingRecipe(
				ResourceLocation.fromNamespaceAndPath(MODID, "harvesting/limon_crop"),
				ModBlocks.LIMON_CROP.get(),
				List.of(
					new ItemStack(ExampleMod.LIMON.get(), 2),
					new ItemStack(ExampleMod.SEMILLAS_DE_LIMON.get())
				)
			)
		);
		registration.addRecipes(JUICING, juicing);
		registration.addRecipes(HARVESTING, harvesting);
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addRecipeCatalysts(JUICING, ExampleMod.EXPRIMIDOR_DE_LIMONES.get());
		registration.addRecipeCatalysts(HARVESTING, ModBlocks.LIMON_CROP.get());
	}
}
```

### 7.2 `JuicingRecipe.java` / `HarvestingRecipe.java`

```java
package com.example.examplemod.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

public record JuicingRecipe(ResourceLocation id, Ingredient input, ItemStack output, int ticks) {
	public JuicingRecipe {
		output = output.copy(); // ItemStack 可变，必须复制
	}
}
```

```java
package com.example.examplemod.jei;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public record HarvestingRecipe(ResourceLocation id, ItemLike crop, List<ItemStack> drops) {
	public HarvestingRecipe {
		drops = drops.stream().map(ItemStack::copy).toList();
	}
}
```

### 7.3 `JuicingRecipeCategory.java`

```java
package com.example.examplemod.jei;

import com.example.examplemod.ExampleMod;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public class JuicingRecipeCategory extends AbstractRecipeCategory<JuicingRecipe> {
	public static final int WIDTH = 116;
	public static final int HEIGHT = 54;

	private static final int ARROW_X = 52;
	private static final int ARROW_Y = 19;
	private static final int ARROW_WIDTH = 22;
	private static final int ARROW_HEIGHT = 16;

	public JuicingRecipeCategory(IGuiHelper guiHelper) {
		super(
			KaleidoscopeJeiPlugin.JUICING,
			Component.translatable("jei.kaleidoscope_colombia.juicing"),
			guiHelper.createDrawableIngredient(
				VanillaTypes.ITEM_STACK,
				ExampleMod.EXPRIMIDOR_DE_LIMONES.get().getDefaultInstance()
			),
			WIDTH,
			HEIGHT
		);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, JuicingRecipe recipe, IFocusGroup focuses) {
		builder.addInputSlot(16, 19)
			.setStandardSlotBackground()
			.addIngredients(recipe.input());

		builder.addOutputSlot(94, 19)
			.setOutputSlotBackground()
			.addItemStack(recipe.output());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, JuicingRecipe recipe, IFocusGroup focuses) {
		builder.addAnimatedRecipeArrowWidget(recipe.ticks())
			.setPosition(ARROW_X, ARROW_Y);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, JuicingRecipe recipe, IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY) {
		boolean overArrow = mouseX >= ARROW_X && mouseX < ARROW_X + ARROW_WIDTH
			&& mouseY >= ARROW_Y && mouseY < ARROW_Y + ARROW_HEIGHT;
		if (overArrow) {
			tooltip.add(Component.translatable("jei.kaleidoscope_colombia.juicing.time", recipe.ticks()));
		}
	}

	@Override
	public ResourceLocation getRegistryName(JuicingRecipe recipe) {
		return recipe.id();
	}
}
```

### 7.4 `HarvestingRecipeCategory.java`

```java
package com.example.examplemod.jei;

import java.util.List;

import com.example.examplemod.ModBlocks;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class HarvestingRecipeCategory extends AbstractRecipeCategory<HarvestingRecipe> {
	public static final int WIDTH = 116;
	public static final int HEIGHT = 54;

	private static final int INPUT_X = 16;
	private static final int OUTPUT_X = 52;
	private static final int SLOT_Y = 19;
	private static final int SLOT_SPACING = 20;

	public HarvestingRecipeCategory(IGuiHelper guiHelper) {
		super(
			KaleidoscopeJeiPlugin.HARVESTING,
			Component.translatable("jei.kaleidoscope_colombia.harvesting"),
			guiHelper.createDrawableItemLike(ModBlocks.LIMON_CROP.get()),
			WIDTH,
			HEIGHT
		);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, HarvestingRecipe recipe, IFocusGroup focuses) {
		builder.addInputSlot(INPUT_X, SLOT_Y)
			.setStandardSlotBackground()
			.addItemStack(new ItemStack(recipe.crop()));

		List<ItemStack> drops = recipe.drops();
		for (int i = 0; i < drops.size(); i++) {
			builder.addOutputSlot(OUTPUT_X + i * SLOT_SPACING, SLOT_Y)
				.setOutputSlotBackground()
				.addItemStack(drops.get(i));
		}
	}

	@Override
	public ResourceLocation getRegistryName(HarvestingRecipe recipe) {
		return recipe.id();
	}
}
```

### 7.5 语言文件（否则标签页标题显示 raw key）

`src/main/resources/assets/kaleidoscope_colombia/lang/en_us.json`：

```json
{
  "jei.kaleidoscope_colombia.juicing": "Juicing",
  "jei.kaleidoscope_colombia.juicing.time": "Time: %s ticks",
  "jei.kaleidoscope_colombia.harvesting": "Harvesting"
}
```

（JEI 类别标题用 `Component.translatable`，key 由你随意命名，但必须有对应 lang 条目。）

---

## 8. 编译验证记录（重要证据）

我没有只靠"读签名"下结论，而是**真的用 javac 编译了上面这套骨架**，
classpath 用的是从 maven 下载的**官方 API artifact**，不是本地 mod jar：

```bash
$ curl -s -o jei-common-api.jar \
    https://maven.blamejared.com/mezz/jei/jei-1.21.1-common-api/19.71.0.475/jei-1.21.1-common-api-19.71.0.475.jar
$ curl -s -o jei-api.jar \
    https://maven.blamejared.com/mezz/jei/jei-1.21.1-neoforge-api/19.71.0.475/jei-1.21.1-neoforge-api-19.71.0.475.jar

$ javac -encoding UTF-8 -Xlint:all -d out -cp jei-common-api.jar:jei-api.jar \
    <骨架 5 个文件> <Minecraft 桩类> <SignatureProbe.java>
=== javac exit: 0
# 只有 4 条 [removal] 警告，全部来自探针里"故意重写废弃方法"的那几行；
# 骨架本身 0 警告 0 error。
```

产物：

```
com/example/examplemod/jei/KaleidoscopeJeiPlugin.class
com/example/examplemod/jei/JuicingRecipe.class
com/example/examplemod/jei/HarvestingRecipe.class
com/example/examplemod/jei/JuicingRecipeCategory.class
com/example/examplemod/jei/HarvestingRecipeCategory.class
```

说明：
* 因为本机没有 1.21.1 的**反混淆 Minecraft jar**（FCL 实例里只有混淆的客户端 jar），
  Minecraft 侧（`ResourceLocation` / `Component` / `ItemStack` / `ItemLike` / `Ingredient` / `GuiGraphics`）
  用了**极小桩类**代替；这些桩严格按原版签名写（如 `Component extends FormattedText`、
  `Block implements ItemLike`、`ItemStack(ItemLike, int)`）。
* **JEI 侧的每一次调用都是对着真 jar 编译的**，这才是风险点，已验证通过。
* 另外写了一个 `SignatureProbe implements IRecipeCategory<String>`，把 §4.2 里
  **全部 19 个方法声明（18 个方法名 + `createRecipeExtras` 的 1 个重载）**都 `@Override` 了一遍
  （包括 `draw(...)` 的 `double` 参数、`getTooltipStrings`、`handleInput`、`getCodec`、
  `onDisplayedIngredientsUpdate`）——只要签名有一个对不上就编译失败。结果：通过（19 个 `@Override`）。

* **额外收获**：用 `-Xlint:all` 编译时，javac 自己吐出的 `[removal]` 警告就是一份权威废弃清单，
  与 §4.2 的 `@Deprecated` 标注完全一致：

  ```
  warning: [removal] getBackground() in IRecipeCategory has been deprecated and marked for removal
  warning: [removal] getTooltipStrings(T,IRecipeSlotsView,double,double) in IRecipeCategory has been deprecated and marked for removal
  warning: [removal] handleInput(T,double,double,Key) in IRecipeCategory has been deprecated and marked for removal
  warning: [removal] createRecipeExtras(IRecipeExtrasBuilder,T,IRecipeSlotsView,IFocusGroup) in IRecipeCategory has been deprecated and marked for removal
  ```

  → 19.71.0.475 里**已标记移除**的就这 4 个（+ 前文提到的 `addAnimatedRecipeArrow`）。
  骨架只用了 `createRecipeExtras` 的 3 参重载，所以没有触发任何警告。

---

## 9. 坑（按踩到的概率排序）

1. **JEI 19.71.0.475 要求 NeoForge ≥ 21.1.238**（`neoforge.mods.toml` 里 `versionRange="[21.1.238,)"`）。
   本机是 21.1.267，OK；但如果你换 21.1.1xx 的老整合包，JEI 直接不加载。
2. **JEI 19.71 起强依赖 `mezz_config`**（`required`，`[0.6.10,1.0.0)`）。
   开发环境 `runClient` 里缺它 → JEI 报缺失依赖、插件不执行。发行时不用自带。
3. **仓库/坐标容易写错**：`-neoforge-api` 只是薄壳，真正的类在 `-common-api`；
   两个都要在（Gradle 靠 POM 传递依赖自动搞定）。老模板的 `-common-api` + `-forge-api` 两行是 1.20.1 时代的写法。
4. **1.21.1 NeoForge 不需要 `fg.deobf`**，直接 `compileOnly("mezz.jei:jei-1.21.1-neoforge-api:19.71.0.475")` 即可
   （wiki 的 NeoForge 段落就是这么写的）。`fg` 是 **ForgeGradle** 的扩展，
   NeoGradle / ModDevGradle 里根本没有这个 DSL —— 照抄 1.20.1 模板那两行 `fg.deobf(...)`
   会在脚本配置阶段直接报错（不是编译报错），排查起来很容易走偏。
5. **鼠标坐标是 `double`**：`draw(..., double mouseX, double mouseY)`、
   `getTooltipStrings(..., double, double)`、`handleInput(..., double, double, Key)`。
   写成 `int` → `@Override` 直接编译失败（或者更糟：参数类型对上但覆盖错方法）。
6. **`draw` 的第一个参数是 recipe，不是 slots**：`draw(T recipe, IRecipeSlotsView, GuiGraphics, double, double)`；
   而 `createRecipeExtras(builder, recipe, focuses)` 是 3 参、**没有** slotsView 参数（4 参版本已废弃）。
7. **`getBackground()` 已废弃（19.19.0，forRemoval=true）**：默认返回 `null`，
   此时**不重写 `getWidth()/getHeight()` 会抛 `IllegalStateException`**。
   用 `AbstractRecipeCategory` 最稳（构造器直接给宽高）。
8. **`addAnimatedRecipeArrow(int)` 自 19.51.0 起标记移除** → 用 `addAnimatedRecipeArrowWidget(int)`。
9. **`getTooltipStrings` 已废弃（19.5.4）** → 用 `getTooltip(ITooltipBuilder, ...)`；
   但**不需要**两个都重写（默认实现会转调），重写 `getTooltipStrings` 会吃 deprecation 警告。
10. **`handleInput` 已废弃（19.6.0）** → 用 `IRecipeExtrasBuilder#addInputHandler`。
11. **插件类必须 public + 无参构造器**，构造器里**不要**做重活/抛异常：
    JEI 的 `ForgePluginFinder` 捕获异常后只 log 一行 `Failed to load: <类名>`，插件静默失效，很难查。
12. **`@JeiPlugin` 是 CLASS 保留**：不能用 `Class#getAnnotation` 判断自己有没有被识别；
    排查时看日志里有没有 `Registering categories...` 以及你的插件 uid。
13. **非 `RecipeHolder` 的自定义配方没有天然 id**：不重写 `getRegistryName` 就返回 `null`，
    书签/复制配方 id/高级 tooltip 都会缺失（`getSourceRecipeIds` 也返回空）。
    骨架里给 recipe 加了 `ResourceLocation id` 并重写返回它。
14. **`ItemStack` 必须防御性复制**：JEI 会长时间持有并反复渲染，配方里的 stack 被外部改动会串味。
15. **wiki/源码与 19.71.0.475 有版本差**：例如 HEAD 的 `IModPlugin` 有 `onRuntimeRefreshed()`，19.71 没有。
    照抄 wiki 时若用了新 API，编译/运行都会炸。**以 javap 为准。**
16. **本仓库现状是 Forge 1.20.1，不是 NeoForge 1.21.1**：
    `repo/build.gradle` 用的是 `net.minecraftforge.gradle` + `forge 47.4.10` + `parchment 2023.08.20-1.20.1`，
    `gradle.properties` 里 `minecraft_version=1.20.1`。要跑 1.21.1 必须整体迁移
    （NeoGradle 7 / ModDevGradle、Java 21、注册方式改写等），不是只加一行 JEI 依赖就行。
    注册 API 的官方说法（NeoForge 文档 `Blocks` 页）：
    > They are created via `DeferredRegister.createBlocks("yourmodid")` instead of the regular
    > `DeferredRegister.create(...)` method. `#register` returns a `DeferredBlock<T extends Block>`,
    > which extends `DeferredHolder<Block, T>`.

    同理物品侧是 `DeferredRegister.createItems(...)` → `DeferredItem<Item>`；
    1.20.1 的 `RegistryObject` 在 1.21.1 已不再是主流写法（用 `DeferredHolder`/`DeferredBlock`/`DeferredItem`）。
    骨架里我特意只调用 holder 的 `.get()`，所以 `RegistryObject`（1.20.1）与
    `DeferredHolder`（1.21.1，`extends Supplier`）两边都能编译，方便你分阶段迁移。
17. **配方数据来源**：`registerRecipes` 里给的列表是演示用的。
    真实项目应从**客户端可得的**数据构造（1.21.1 客户端会收到服务端同步的 `RecipeManager`，
    即 `Minecraft.getInstance().level.getRecipeManager()`），否则多人游戏里产物会对不上。

---

## 10. 来源清单

**官方 wiki（分支 wiki，1.21.1 专属页面）**

* Getting Started（1.21–1.21.1）— 仓库地址、`compileOnly`/`localRuntime` 配置
  https://github.com/mezz/JustEnoughItems/wiki/Getting-Started-%5BMinecraft-1.21-and-1.21.1%5D
* Creating Plugins（1.21–1.21.1）— `@JeiPlugin`、无参构造器、`getPluginUid`、Fabric 与 NeoForge 差异
  https://github.com/mezz/JustEnoughItems/wiki/Creating-Plugins-%5BMinecraft-1.21-and-1.21.1%5D
* Recipe Categories（1.21–1.21.1）— `AbstractRecipeCategory`、`setRecipe`、`createRecipeExtras`、`getRegistryName`
  https://github.com/mezz/JustEnoughItems/wiki/Recipe-Categories-%5BMinecraft-1.21-and-1.21.1%5D
* Recipes Overview（1.21–1.21.1）— `RecipeType.create(...)`、三步注册、`addRecipeCatalysts`
  https://github.com/mezz/JustEnoughItems/wiki/Recipes-Overview-%5BMinecraft-1.21-and-1.21.1%5D
* wiki 仓库本体（`git clone https://github.com/mezz/JustEnoughItems.wiki.git`，可离线全文检索）

**源码（GitHub，分支 `1.21.1`，commit 对应 19.76.1，仅作语义参考）**

* `Common/src/api/java/mezz/jei/api/recipe/category/IRecipeCategory.java`
  https://raw.githubusercontent.com/mezz/JustEnoughItems/1.21.1/Common/src/api/java/mezz/jei/api/recipe/category/IRecipeCategory.java
* `Common/src/api/java/mezz/jei/api/recipe/RecipeType.java`
* `Common/src/api/java/mezz/jei/api/JeiPlugin.java`
* `NeoForge/src/main/java/mezz/jei/neoforge/startup/ForgePluginFinder.java`（插件发现）
* `NeoForge/src/main/java/mezz/jei/neoforge/JustEnoughItemsClient.java`（`getModPlugins()` 调用点，仅客户端）
* `Library/src/main/java/mezz/jei/library/load/PluginLoader.java`（`Registering categories/recipes/recipe catalysts`）
* `Library/src/main/java/mezz/jei/library/load/PluginCaller.java`（异常只记日志）
* `gradle.properties`（`neoforgeVersionRange=[21.1.238,)`、`mezzConfigVersionRange`、`apiArchivesName`）

**Maven / 元数据**

* `https://maven.blamejared.com/mezz/jei/jei-1.21.1-neoforge-api/maven-metadata.xml`（含 19.71.0.475）
* `https://maven.blamejared.com/mezz/jei/jei-1.21.1-neoforge-api/19.71.0.475/jei-1.21.1-neoforge-api-19.71.0.475.pom`
  （依赖 `jei-1.21.1-common-api:19.71.0.475`）
* `https://maven.blamejared.com/net/mezzdev/config/mezz_config-1.21.1-config-api/maven-metadata.xml`（0.6.10 / 0.7.1 均存在）

**本地 jar 实测（最权威）**

```bash
JAR=/storage/emulated/0/FCL/mc/versions/1.21.1-NeoForge/mods/jei-1.21.1-neoforge-19.71.0.475.jar
JAVAP=/data/data/com.dsharnessmobile.shell/files/usr/lib/jvm/java-21-openjdk/bin/javap

$JAVAP -p -classpath "$JAR" mezz.jei.api.IModPlugin
$JAVAP -p -classpath "$JAR" mezz.jei.api.recipe.category.IRecipeCategory
$JAVAP -p -classpath "$JAR" mezz.jei.api.recipe.RecipeType
$JAVAP -p -classpath "$JAR" mezz.jei.api.registration.IRecipeRegistration
$JAVAP -p -classpath "$JAR" mezz.jei.api.registration.IRecipeCategoryRegistration
$JAVAP -p -classpath "$JAR" mezz.jei.api.registration.IRecipeCatalystRegistration
$JAVAP -p -classpath "$JAR" mezz.jei.api.gui.builder.IRecipeLayoutBuilder
$JAVAP -p -classpath "$JAR" mezz.jei.api.gui.drawable.IDrawable
$JAVAP -p -classpath "$JAR" mezz.jei.api.helpers.IGuiHelper
$JAVAP -p -classpath "$JAR" mezz.jei.api.gui.ingredient.IRecipeSlotsView
$JAVAP -p -classpath "$JAR" mezz.jei.api.recipe.IFocusGroup
$JAVAP -p -classpath "$JAR" mezz.jei.api.constants.VanillaTypes
$JAVAP -p -classpath "$JAR" mezz.jei.api.recipe.category.AbstractRecipeCategory
$JAVAP -p -classpath "$JAR" mezz.jei.api.gui.widgets.IRecipeExtrasBuilder
$unzip -p "$JAR" META-INF/neoforge.mods.toml
$unzip -l "$JAR" | grep "META-INF/services"
```

**其它**

* NeoForge 官方文档（registry holder 用 `DeferredHolder#get()`）：
  https://docs.neoforged.net/docs/concepts/registries/
