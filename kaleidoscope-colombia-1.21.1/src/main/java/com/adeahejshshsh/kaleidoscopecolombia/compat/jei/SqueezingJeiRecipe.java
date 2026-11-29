package com.adeahejshshsh.kaleidoscopecolombia.compat.jei;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** JEI-only view of a squeezing recipe, carrying the datapack id for bookmarks/copy-id. */
public record SqueezingJeiRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, int time) {
    public SqueezingJeiRecipe {
        result = result.copy();
    }
}
