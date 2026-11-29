package com.adeahejshshsh.kaleidoscopecolombia.compat.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

import java.util.List;

/** JEI-only view of a harvesting recipe. */
public record HarvestingJeiRecipe(ResourceLocation id, ItemLike block, int minAge, List<ItemStack> results) {
    public HarvestingJeiRecipe {
        results = results.stream().map(ItemStack::copy).toList();
    }
}
