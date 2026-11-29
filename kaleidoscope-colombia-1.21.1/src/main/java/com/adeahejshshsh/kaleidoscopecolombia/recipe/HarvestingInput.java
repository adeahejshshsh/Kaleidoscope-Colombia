/*
 * Kaleidoscope Colombia - NeoForge 1.21.1 port
 * Copyright (C) 2026 Juju_16_, adeahejshshsh
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, version 3 of the License.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <https://www.gnu.org/licenses/>.
 */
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
