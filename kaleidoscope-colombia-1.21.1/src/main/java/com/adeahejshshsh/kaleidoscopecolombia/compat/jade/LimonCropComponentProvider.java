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
