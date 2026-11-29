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
package com.adeahejshshsh.kaleidoscopecolombia.registry;

import com.adeahejshshsh.kaleidoscopecolombia.KaleidoscopeColombia;
import com.adeahejshshsh.kaleidoscopecolombia.recipe.HarvestingRecipe;
import com.adeahejshshsh.kaleidoscopecolombia.recipe.HarvestingRecipeSerializer;
import com.adeahejshshsh.kaleidoscopecolombia.recipe.SqueezingRecipe;
import com.adeahejshshsh.kaleidoscopecolombia.recipe.SqueezingRecipeSerializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registration of the two custom recipe types.
 *
 * <p>Both the {@link RecipeType} and the {@link RecipeSerializer} are registered against the vanilla
 * registries, exactly as described by the NeoForge recipe documentation.</p>
 */
public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, KaleidoscopeColombia.MODID);

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, KaleidoscopeColombia.MODID);

    /** Right-clicking with the lemon squeezer: one input item, a result and a squeezing time. */
    public static final DeferredHolder<RecipeType<?>, RecipeType<SqueezingRecipe>> SQUEEZING =
            RECIPE_TYPES.register("squeezing", () -> RecipeType.<SqueezingRecipe>simple(
                    ResourceLocation.fromNamespaceAndPath(KaleidoscopeColombia.MODID, "squeezing")));

    /** Right-clicking a fully grown crop block: block state in, item stacks out. */
    public static final DeferredHolder<RecipeType<?>, RecipeType<HarvestingRecipe>> HARVESTING =
            RECIPE_TYPES.register("harvesting", () -> RecipeType.<HarvestingRecipe>simple(
                    ResourceLocation.fromNamespaceAndPath(KaleidoscopeColombia.MODID, "harvesting")));

    public static final DeferredHolder<RecipeSerializer<?>, SqueezingRecipeSerializer> SQUEEZING_SERIALIZER =
            RECIPE_SERIALIZERS.register("squeezing", SqueezingRecipeSerializer::new);

    public static final DeferredHolder<RecipeSerializer<?>, HarvestingRecipeSerializer> HARVESTING_SERIALIZER =
            RECIPE_SERIALIZERS.register("harvesting", HarvestingRecipeSerializer::new);

    private ModRecipes() {
    }

    public static void register(IEventBus modEventBus) {
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
    }
}
