package com.adeahejshshsh.kaleidoscopecolombia.compat.jei;

import com.adeahejshshsh.kaleidoscopecolombia.registry.ModBlocks;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** JEI category for the mod's harvesting recipe type. */
public class HarvestingRecipeCategory extends AbstractRecipeCategory<HarvestingJeiRecipe> {
    public static final int WIDTH = 150;
    public static final int HEIGHT = 54;
    private static final int ARROW_X = 52;
    private static final int ARROW_Y = 19;

    public HarvestingRecipeCategory(IGuiHelper guiHelper) {
        super(
                ColombiaJeiPlugin.HARVESTING,
                Component.translatable("jei.kaleidoscope_colombia.harvesting"),
                guiHelper.createDrawableIngredient(
                        VanillaTypes.ITEM_STACK,
                        ModBlocks.LIMON_CROP.get().asItem().getDefaultInstance()),
                WIDTH,
                HEIGHT);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, HarvestingJeiRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(16, 19)
                .setStandardSlotBackground()
                .addItemStack(new ItemStack(recipe.block().asItem()));

        List<ItemStack> results = recipe.results();
        for (int i = 0; i < results.size(); i++) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, 94 + i * 20, 19)
                    .setOutputSlotBackground()
                    .addItemStack(results.get(i));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder,
                                   HarvestingJeiRecipe recipe, IFocusGroup focuses) {
        builder.addRecipeArrowWidget().setPosition(ARROW_X, ARROW_Y);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, HarvestingJeiRecipe recipe,
                           IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY) {
        tooltip.add(Component.translatable("jei.kaleidoscope_colombia.harvesting.min_age", recipe.minAge()));
    }

    @Override
    public @Nullable ResourceLocation getRegistryName(HarvestingJeiRecipe recipe) {
        return recipe.id();
    }
}
