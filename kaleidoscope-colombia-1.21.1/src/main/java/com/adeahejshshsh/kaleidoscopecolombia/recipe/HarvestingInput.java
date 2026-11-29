package com.adeahejshshsh.kaleidoscopecolombia.recipe;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Recipe input for {@link HarvestingRecipe}: the block state that is being right-clicked.
 *
 * <p>Vanilla's {@code RecipeManager#getRecipeFor} short-circuits when {@link #isEmpty()} is true, so
 * this input exposes the block's item form in slot 0 instead of reporting a zero-sized inventory.</p>
 */
public record HarvestingInput(BlockState state) implements RecipeInput {
    @Override
    public ItemStack getItem(int slot) {
        if (slot != 0) {
            throw new IllegalArgumentException("Harvesting recipes have a single block input, requested slot " + slot);
        }
        return new ItemStack(this.state.getBlock().asItem());
    }

    @Override
    public int size() {
        return 1;
    }
}
