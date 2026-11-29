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
