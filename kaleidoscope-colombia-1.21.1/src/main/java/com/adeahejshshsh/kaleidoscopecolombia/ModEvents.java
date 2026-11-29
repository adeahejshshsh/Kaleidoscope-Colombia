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
