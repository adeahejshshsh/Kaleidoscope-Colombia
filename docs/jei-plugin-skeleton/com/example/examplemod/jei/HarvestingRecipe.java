package com.example.examplemod.jei;

import java.util.List;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * A harvesting entry: right-clicking the crop yields these drops.
 *
 * <p>{@link ItemLike} is used for the crop so both a Block and an Item can be supplied.
 */
public record HarvestingRecipe(ResourceLocation id, ItemLike crop, List<ItemStack> drops) {
	public HarvestingRecipe {
		drops = drops.stream().map(ItemStack::copy).toList();
	}
}
