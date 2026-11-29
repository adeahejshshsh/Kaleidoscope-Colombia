package com.adeahejshshsh.kaleidoscopecolombia.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;

import java.util.Optional;

/** Serializer for {@link HarvestingRecipe}. JSON: block, min_age, results, optional sound. */
public class HarvestingRecipeSerializer implements RecipeSerializer<HarvestingRecipe> {
    public static final MapCodec<HarvestingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("block").forGetter(HarvestingRecipe::block),
            Codec.INT.optionalFieldOf("min_age", 0).forGetter(HarvestingRecipe::minAge),
            ItemStack.CODEC.listOf().fieldOf("results").forGetter(HarvestingRecipe::results),
            ResourceLocation.CODEC.optionalFieldOf("sound").forGetter(HarvestingRecipe::sound)
    ).apply(instance, HarvestingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, HarvestingRecipe> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, HarvestingRecipe::block,
            ByteBufCodecs.VAR_INT, HarvestingRecipe::minAge,
            ItemStack.STREAM_CODEC.apply(ByteBufCodecs.list()), HarvestingRecipe::results,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), HarvestingRecipe::sound,
            HarvestingRecipe::new);

    @Override
    public MapCodec<HarvestingRecipe> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, HarvestingRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}
