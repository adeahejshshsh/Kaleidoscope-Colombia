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

import com.adeahejshshsh.kaleidoscopecolombia.registry.ModRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;
import java.util.Optional;

/**
 * Data-driven replacement for the hard-coded lemon crop harvest of the 1.20.1 version.
 *
 * <p>The recipe declares which block can be harvested, the minimum growth stage and the item
 * stacks that are dropped when a player harvests it.</p>
 */
public class HarvestingRecipe implements Recipe<HarvestingInput> {
    private final ResourceLocation block;
    private final int minAge;
    private final List<ItemStack> results;
    private final Optional<ResourceLocation> sound;

    public HarvestingRecipe(ResourceLocation block, int minAge, List<ItemStack> results, Optional<ResourceLocation> sound) {
        this.block = block;
        this.minAge = minAge;
        this.results = List.copyOf(results);
        this.sound = sound;
    }

    public ResourceLocation block() {
        return this.block;
    }

    public int minAge() {
        return this.minAge;
    }

    public List<ItemStack> results() {
        return this.results;
    }

    public Optional<ResourceLocation> sound() {
        return this.sound;
    }

    /** Reads the {@code age} property when the block has one; blocks without an age count as stage 0. */
    public static int ageOf(BlockState state) {
        return state.hasProperty(BlockStateProperties.AGE_7) ? state.getValue(BlockStateProperties.AGE_7) : 0;
    }

    @Override
    public boolean matches(HarvestingInput input, Level level) {
        BlockState state = input.state();
        return BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(this.block)
                && ageOf(state) >= this.minAge;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return this.results.isEmpty() ? ItemStack.EMPTY : this.results.getFirst();
    }

    @Override
    public ItemStack assemble(HarvestingInput input, HolderLookup.Provider registries) {
        return this.results.isEmpty() ? ItemStack.EMPTY : this.results.getFirst().copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        return NonNullList.create();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.HARVESTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.HARVESTING.get();
    }
}
