package com.adeahejshshsh.kaleidoscopecolombia.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import com.mojang.serialization.Codec;

import java.util.Optional;

/** Serializer for {@link SqueezingRecipe}. JSON: ingredient, result, optional time, optional sound. */
public class SqueezingRecipeSerializer implements RecipeSerializer<SqueezingRecipe> {
    public static final MapCodec<SqueezingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("ingredient").forGetter(SqueezingRecipe::ingredient),
            ItemStack.CODEC.fieldOf("result").forGetter(SqueezingRecipe::result),
            Codec.INT.optionalFieldOf("time", 20).forGetter(SqueezingRecipe::time),
            ResourceLocation.CODEC.optionalFieldOf("sound").forGetter(SqueezingRecipe::sound)
    ).apply(instance, SqueezingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, SqueezingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, SqueezingRecipe::ingredient,
            ItemStack.STREAM_CODEC, SqueezingRecipe::result,
            ByteBufCodecs.VAR_INT, SqueezingRecipe::time,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), SqueezingRecipe::sound,
            SqueezingRecipe::new);

    @Override
    public MapCodec<SqueezingRecipe> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, SqueezingRecipe> streamCodec() {
        return STREAM_CODEC;
    }
}
