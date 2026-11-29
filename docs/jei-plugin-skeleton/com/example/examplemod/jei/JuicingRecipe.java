package com.example.examplemod.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * A plain JEI-only display recipe. It does not have to be a vanilla
 * {@code net.minecraft.world.item.crafting.Recipe}; JEI can display any object.
 *
 * <p>The explicit {@code id} gives JEI a stable identity for advanced tooltips,
 * "copy recipe id" and bookmarking (see {@code IRecipeCategory#getRegistryName}).
 * It must be unique among the recipes of this RecipeType.
 */
public record JuicingRecipe(ResourceLocation id, Ingredient input, ItemStack output, int ticks) {
	public JuicingRecipe {
		// Defensive copy: JEI may keep the stack for a long time and ItemStack is mutable.
		output = output.copy();
	}
}
