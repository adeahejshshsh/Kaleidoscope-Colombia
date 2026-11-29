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

import com.adeahejshshsh.kaleidoscopecolombia.registry.ModRecipes;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

/** Startup diagnostics: proves that the custom recipe types are registered and loaded from data. */
public final class ModEvents {
    private ModEvents() {
    }

    public static void onServerStarted(ServerStartedEvent event) {
        int squeezing = event.getServer().getRecipeManager()
                .getAllRecipesFor(ModRecipes.SQUEEZING.get()).size();
        int harvesting = event.getServer().getRecipeManager()
                .getAllRecipesFor(ModRecipes.HARVESTING.get()).size();
        KaleidoscopeColombia.LOGGER.info(
                "Kaleidoscope Colombia loaded {} squeezing recipe(s) and {} harvesting recipe(s)",
                squeezing, harvesting);
    }
}
