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
package com.adeahejshshsh.kaleidoscopecolombia.compat.jade;

import com.adeahejshshsh.kaleidoscopecolombia.KaleidoscopeColombia;
import com.adeahejshshsh.kaleidoscopecolombia.block.LimonCropBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Jade tooltip lines for the lemon crop: growth stage and whether it currently carries fruit. */
public enum LimonCropComponentProvider implements IBlockComponentProvider {
    INSTANCE;

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(KaleidoscopeColombia.MODID, "limon_crop");

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        BlockState state = accessor.getBlockState();
        if (!(state.getBlock() instanceof LimonCropBlock crop)) {
            return;
        }

        int age = crop.getAge(state);
        int maxAge = crop.getMaxAge();
        tooltip.add(Component.translatable("jade.kaleidoscope_colombia.crop.age", age, maxAge));

        Component fruit = Component.translatable(state.getValue(LimonCropBlock.FRUIT)
                ? "jade.kaleidoscope_colombia.yes"
                : "jade.kaleidoscope_colombia.no");
        tooltip.add(Component.translatable("jade.kaleidoscope_colombia.crop.fruit", fruit));
    }

    @Override
    public ResourceLocation getUid() {
        return UID;
    }
}
