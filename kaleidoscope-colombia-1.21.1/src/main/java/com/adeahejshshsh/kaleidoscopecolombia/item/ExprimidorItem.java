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
package com.adeahejshshsh.kaleidoscopecolombia.item;

import com.adeahejshshsh.kaleidoscopecolombia.recipe.SqueezingRecipe;
import com.adeahejshshsh.kaleidoscopecolombia.registry.ModRecipes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import java.util.Optional;

/**
 * Lemon squeezer.
 *
 * <p>Instead of the hard-coded "20 ticks then juice" logic of the 1.20.1 version, the item now
 * looks up {@link ModRecipes#SQUEEZING} recipes for the item held in the off hand.</p>
 */
public class ExprimidorItem extends Item {
    /** Maximum use duration; the actual duration comes from the matched recipe. */
    private static final int MAX_USE_DURATION = 72000;

    public ExprimidorItem(Properties properties) {
        super(properties);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return MAX_USE_DURATION;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack offhand = player.getOffhandItem();

        if (offhand.isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }

        if (findRecipe(level, offhand).isEmpty()) {
            return InteractionResultHolder.fail(stack);
        }

        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (level.isClientSide() || !(entity instanceof Player player)) {
            return;
        }

        ItemStack offhand = player.getOffhandItem();
        Optional<RecipeHolder<SqueezingRecipe>> optional = findRecipe(level, offhand);
        if (optional.isEmpty()) {
            return;
        }

        SqueezingRecipe recipe = optional.get().value();
        int used = this.getUseDuration(stack, entity) - timeLeft;
        if (used < recipe.time()) {
            return;
        }

        ItemStack result = recipe.assemble(new SingleRecipeInput(offhand), level.registryAccess());

        if (!player.getAbilities().instabuild) {
            offhand.shrink(1);
        }

        if (!player.getInventory().add(result)) {
            player.drop(result, false);
        }

        recipe.sound().ifPresent(soundId -> {
            SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(soundId);
            if (sound != null) {
                level.playSound(null, entity.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);
            }
        });
    }

    private static Optional<RecipeHolder<SqueezingRecipe>> findRecipe(Level level, ItemStack input) {
        return level.getRecipeManager()
                .getRecipeFor(ModRecipes.SQUEEZING.get(), new SingleRecipeInput(input), level);
    }
}
