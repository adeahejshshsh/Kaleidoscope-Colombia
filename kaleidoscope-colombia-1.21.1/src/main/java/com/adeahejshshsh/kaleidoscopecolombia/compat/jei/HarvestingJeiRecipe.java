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
