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
package com.adeahejshshsh.kaleidoscopecolombia.block;

import com.adeahejshshsh.kaleidoscopecolombia.recipe.HarvestingInput;
import com.adeahejshshsh.kaleidoscopecolombia.recipe.HarvestingRecipe;
import com.adeahejshshsh.kaleidoscopecolombia.registry.ModItems;
import com.adeahejshshsh.kaleidoscopecolombia.registry.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.Optional;

/**
 * Double-block lemon crop.
 *
 * <p>The crop only defines growth; what a harvest actually drops is looked up from
 * {@link ModRecipes#HARVESTING} recipes, so datapacks can change or remove the drops.</p>
 */
public class LimonCropBlock extends CropBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final BooleanProperty FRUIT = BooleanProperty.create("fruit");

    public LimonCropBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(AGE, 0)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(FRUIT, false));
    }

    @Override
    protected Item getBaseSeedId() {
        return ModItems.SEMILLAS_DE_LIMON.get();
    }

    @Override
    public IntegerProperty getAgeProperty() {
        return BlockStateProperties.AGE_7;
    }

    @Override
    public int getMaxAge() {
        return 7;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(Blocks.FARMLAND);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, HALF, FRUIT);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        // The upper half never grows on its own.
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            return;
        }

        // Fully grown but fruitless: wait for the fruit to regrow.
        if (state.getValue(AGE) == 7 && !state.getValue(FRUIT)) {
            if (random.nextInt(5) == 0) {
                level.setBlock(pos, state.setValue(FRUIT, true), 2);
                BlockPos upperPos = pos.above();
                BlockState upperState = level.getBlockState(upperPos);
                if (upperState.is(this) && upperState.getValue(HALF) == DoubleBlockHalf.UPPER) {
                    level.setBlock(upperPos, upperState.setValue(FRUIT, true), 2);
                }
            }
            return;
        }

        // Before growing from stage 4 to stage 5 we need room above.
        if (state.getValue(AGE) == 4 && !level.isEmptyBlock(pos.above())) {
            return;
        }

        super.randomTick(state, level, pos, random);

        BlockState newState = level.getBlockState(pos);

        // From stage 5 on a second block half is required.
        if (newState.is(this) && newState.getValue(AGE) >= 5) {
            BlockPos upperPos = pos.above();
            BlockState upperState = level.getBlockState(upperPos);

            BlockState desiredUpper = newState.setValue(HALF, DoubleBlockHalf.UPPER);
            if (newState.getValue(AGE) == 7) {
                newState = newState.setValue(FRUIT, true);
                level.setBlock(pos, newState, 2);
                desiredUpper = newState.setValue(HALF, DoubleBlockHalf.UPPER);
            }

            if (upperState.is(this) && upperState.getValue(HALF) == DoubleBlockHalf.UPPER) {
                level.setBlock(upperPos, desiredUpper, 2);
            } else if (level.isEmptyBlock(upperPos)) {
                level.setBlock(upperPos, desiredUpper, 3);
            }
        }
    }

    @Override
    public void growCrops(Level level, BlockPos pos, BlockState state) {
        // Bone meal on the upper half is redirected to the lower half.
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
            state = level.getBlockState(pos);
        }

        if (!state.is(this)) {
            return;
        }

        int currentAge = state.getValue(AGE);
        if (currentAge >= getMaxAge()) {
            return;
        }

        int newAge = currentAge + 1;
        BlockPos upperPos = pos.above();

        if (newAge >= 5) {
            BlockState upperState = level.getBlockState(upperPos);
            boolean validSpace = level.isEmptyBlock(upperPos)
                    || (upperState.is(this) && upperState.getValue(HALF) == DoubleBlockHalf.UPPER);
            if (!validSpace) {
                return;
            }
        }

        BlockState newLowerState = state.setValue(AGE, newAge).setValue(HALF, DoubleBlockHalf.LOWER);
        if (newAge == 7) {
            newLowerState = newLowerState.setValue(FRUIT, true);
        }
        level.setBlock(pos, newLowerState, 2);

        if (newAge >= 5) {
            level.setBlock(upperPos, newLowerState.setValue(HALF, DoubleBlockHalf.UPPER), 3);
        }
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
            state = level.getBlockState(pos);
        }

        if (!state.is(this)) {
            return false;
        }

        int age = state.getValue(AGE);
        if (age >= getMaxAge()) {
            return false;
        }
        if (age < 5) {
            return true;
        }

        BlockState upperState = level.getBlockState(pos.above());
        return upperState.is(this)
                && upperState.getValue(HALF) == DoubleBlockHalf.UPPER
                && upperState.getValue(AGE) == age;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockState belowState = level.getBlockState(pos.below());
            return belowState.is(this)
                    && belowState.getValue(HALF) == DoubleBlockHalf.LOWER
                    && belowState.getValue(AGE) == state.getValue(AGE);
        }
        return super.canSurvive(state, level, pos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos belowPos = pos.below();
            BlockState belowState = level.getBlockState(belowPos);
            if (belowState.is(this) && belowState.getValue(HALF) == DoubleBlockHalf.LOWER) {
                level.destroyBlock(belowPos, false);
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!tryHarvest(state, level, pos)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        if (!tryHarvest(state, level, pos)) {
            return InteractionResult.PASS;
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * Runs the harvesting recipe for the clicked block state.
     *
     * @return whether a recipe matched (used for the client-side swing prediction)
     */
    private boolean tryHarvest(BlockState state, Level level, BlockPos pos) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            pos = pos.below();
            state = level.getBlockState(pos);
        }

        if (!state.is(this)) {
            return false;
        }

        if (state.getValue(AGE) < getMaxAge() || !state.getValue(FRUIT)) {
            return false;
        }

        Optional<RecipeHolder<HarvestingRecipe>> holder = level.getRecipeManager()
                .getRecipeFor(ModRecipes.HARVESTING.get(), new HarvestingInput(state), level);

        if (holder.isEmpty()) {
            return false;
        }

        if (level.isClientSide()) {
            return true;
        }

        HarvestingRecipe recipe = holder.get().value();
        final BlockPos harvestPos = pos;

        for (ItemStack result : recipe.results()) {
            Block.popResource(level, pos, result.copy());
        }

        recipe.sound().ifPresent(soundId -> {
            SoundEvent sound = BuiltInRegistries.SOUND_EVENT.get(soundId);
            if (sound != null) {
                level.playSound(null, harvestPos, sound, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        });

        // Remove the fruits without changing the growth stage.
        level.setBlock(pos, state.setValue(FRUIT, false), 2);

        BlockPos upperPos = pos.above();
        BlockState upperState = level.getBlockState(upperPos);
        if (upperState.is(this) && upperState.getValue(HALF) == DoubleBlockHalf.UPPER) {
            level.setBlock(upperPos, upperState.setValue(FRUIT, false), 2);
        }

        return true;
    }
}
