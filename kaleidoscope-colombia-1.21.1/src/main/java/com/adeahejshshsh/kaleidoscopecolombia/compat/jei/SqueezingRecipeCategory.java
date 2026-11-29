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
package com.adeahejshshsh.kaleidoscopecolombia.compat.jei;

import com.adeahejshshsh.kaleidoscopecolombia.registry.ModItems;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** JEI category for the mod's squeezing recipe type. */
public class SqueezingRecipeCategory extends AbstractRecipeCategory<SqueezingJeiRecipe> {
    public static final int WIDTH = 116;
    public static final int HEIGHT = 54;
    private static final int ARROW_X = 52;
    private static final int ARROW_Y = 19;

    public SqueezingRecipeCategory(IGuiHelper guiHelper) {
        super(
                ColombiaJeiPlugin.SQUEEZING,
                Component.translatable("jei.kaleidoscope_colombia.squeezing"),
                guiHelper.createDrawableIngredient(
                        VanillaTypes.ITEM_STACK,
                        ModItems.EXPRIMIDOR_DE_LIMONES.get().getDefaultInstance()),
                WIDTH,
                HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SqueezingJeiRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(16, 19)
                .setStandardSlotBackground()
                .addIngredients(recipe.ingredient());
        builder.addOutputSlot(94, 19)
                .setOutputSlotBackground()
                .addItemStack(recipe.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, SqueezingJeiRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrowWidget(recipe.time()).setPosition(ARROW_X, ARROW_Y);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, SqueezingJeiRecipe recipe, IRecipeSlotsView recipeSlotsView,
                           double mouseX, double mouseY) {
        if (mouseX >= ARROW_X && mouseX < ARROW_X + 22 && mouseY >= ARROW_Y && mouseY < ARROW_Y + 16) {
            tooltip.add(Component.translatable("jei.kaleidoscope_colombia.squeezing.time", recipe.time()));
        }
    }

    @Override
    public @Nullable ResourceLocation getRegistryName(SqueezingJeiRecipe recipe) {
        return recipe.id();
    }
}
