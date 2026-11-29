package com.adeahejshshsh.kaleidoscopecolombia.registry;

import com.adeahejshshsh.kaleidoscopecolombia.KaleidoscopeColombia;
import com.adeahejshshsh.kaleidoscopecolombia.block.LimonCropBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Blocks registered by the mod. */
public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(KaleidoscopeColombia.MODID);

    public static final DeferredBlock<LimonCropBlock> LIMON_CROP = BLOCKS.register(
            "limon_crop",
            () -> new LimonCropBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.WHEAT)
                    .noCollission()
                    .randomTicks()
                    .instabreak()));

    private ModBlocks() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
    }
}
