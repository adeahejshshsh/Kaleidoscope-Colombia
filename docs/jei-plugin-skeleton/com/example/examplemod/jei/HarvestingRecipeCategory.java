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

/**
 * "Harvesting" category: a crop block as input, a variable number of drops as outputs.
 * Demonstrates a category whose output slot count depends on the recipe.
 */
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
