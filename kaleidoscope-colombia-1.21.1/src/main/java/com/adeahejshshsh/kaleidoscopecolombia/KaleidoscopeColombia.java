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
package com.adeahejshshsh.kaleidoscopecolombia;

import com.adeahejshshsh.kaleidoscopecolombia.registry.ModBlocks;
import com.adeahejshshsh.kaleidoscopecolombia.registry.ModCreativeTabs;
import com.adeahejshshsh.kaleidoscopecolombia.registry.ModItems;
import com.adeahejshshsh.kaleidoscopecolombia.registry.ModRecipes;
import com.adeahejshshsh.kaleidoscopecolombia.registry.ModSounds;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Kaleidoscope Cookery: Colombia - NeoForge 1.21.1 port.
 *
 * <p>The mod is deliberately data driven: items, the lemon crop and the creative tab are the only
 * hard content, while every player-facing conversion (squeezing lemons, harvesting the crop) is a
 * registered recipe type backed by JSON files under {@code data/kaleidoscope_colombia/recipe}.</p>
 */
@Mod(KaleidoscopeColombia.MODID)
public final class KaleidoscopeColombia {
    public static final String MODID = "kaleidoscope_colombia";
    public static final Logger LOGGER = LogUtils.getLogger();

    public KaleidoscopeColombia(IEventBus modEventBus, ModContainer modContainer) {
        ModSounds.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModRecipes.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        // Game-bus listeners are registered explicitly; the annotation's bus() is deprecated in 1.21.1.
        NeoForge.EVENT_BUS.addListener(ModEvents::onServerStarted);
    }
}
