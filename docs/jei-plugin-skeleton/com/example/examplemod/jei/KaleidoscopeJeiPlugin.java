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

/**
 * JEI 19.71.0.475 / Minecraft 1.21.1 / NeoForge 21.1 plugin for Kaleidoscope Colombia.
 *
 * <p>Discovery: JEI's NeoForge plugin finder (mezz.jei.neoforge.startup.ForgePluginFinder)
 * reads the mod scan data of every loaded mod, collects classes annotated with
 * {@link JeiPlugin} and instantiates them through a public no-arg constructor.
 * No annotation processor and no META-INF/services file are involved.
 */
@JeiPlugin
public class KaleidoscopeJeiPlugin implements IModPlugin {
	public static final String MODID = "kaleidoscope_colombia";

	/** Must be unique across all plugins. Namespace = your mod id. */
	private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(MODID, "jei_plugin");

	/**
	 * One RecipeType instance per category, created once and reused by the category,
	 * addRecipes() and addRecipeCatalysts() -- JEI matches them by identity/uid.
	 */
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
		// TODO replace these demo lists with your real recipe source
		// (datapack RecipeManager lookup, a static registry, a config file, ...).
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
		// Variadic ItemLike: a Block or an Item both work.
		registration.addRecipeCatalysts(JUICING, ExampleMod.EXPRIMIDOR_DE_LIMONES.get());
		registration.addRecipeCatalysts(HARVESTING, ModBlocks.LIMON_CROP.get());
	}
}
