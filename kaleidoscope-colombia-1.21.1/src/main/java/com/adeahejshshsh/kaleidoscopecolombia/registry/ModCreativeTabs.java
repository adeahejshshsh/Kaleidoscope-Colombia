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
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The mod's creative tab. */
public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, KaleidoscopeColombia.MODID);

    /** Vanilla/NeoForge tab sorting key of Kaleidoscope Cookery's food tab. */
    private static final ResourceKey<CreativeModeTab> COOKERY_FOOD_TAB = ResourceKey.create(
            Registries.CREATIVE_MODE_TAB,
            ResourceLocation.fromNamespaceAndPath("kaleidoscope_cookery", "cookery_food"));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> COLOMBIA_TAB = TABS.register(
            "colombia_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.kaleidoscope_colombia.colombia_tab"))
                    .withTabsBefore(COOKERY_FOOD_TAB)
                    .icon(() -> ModItems.BUNUELO.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.BUNUELO.get());
                        output.accept(ModItems.LIMON.get());
                        output.accept(ModItems.LIMON_CORTADO.get());
                        output.accept(ModItems.SEMILLAS_DE_LIMON.get());
                        output.accept(ModItems.EXPRIMIDOR_DE_LIMONES.get());
                        output.accept(ModItems.JUGO_DE_LIMON.get());
                        output.accept(ModItems.QUESO.get());
                        output.accept(ModItems.BUNUELO_CRUDO.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }

    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
    }
}
