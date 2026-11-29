package com.example.examplemod.jei;

import com.example.examplemod.ExampleMod;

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

/**
 * "Juicing" category: one input item, one output item, an animated arrow.
 *
 * <p>{@link AbstractRecipeCategory} supplies getRecipeType/getTitle/getIcon/getWidth/getHeight;
 * only {@link #setRecipe} is mandatory on top of the constructor.
 */
public class JuicingRecipeCategory extends AbstractRecipeCategory<JuicingRecipe> {
	public static final int WIDTH = 116;
	public static final int HEIGHT = 54;

	private static final int ARROW_X = 52;
	private static final int ARROW_Y = 19;
	private static final int ARROW_WIDTH = 22;
	private static final int ARROW_HEIGHT = 16;

	public JuicingRecipeCategory(IGuiHelper guiHelper) {
		super(
			KaleidoscopeJeiPlugin.JUICING,
			Component.translatable("jei.kaleidoscope_colombia.juicing"),
			guiHelper.createDrawableIngredient(
				VanillaTypes.ITEM_STACK,
				ExampleMod.EXPRIMIDOR_DE_LIMONES.get().getDefaultInstance()
			),
			WIDTH,
			HEIGHT
		);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, JuicingRecipe recipe, IFocusGroup focuses) {
		builder.addInputSlot(16, 19)
			.setStandardSlotBackground()
			.addIngredients(recipe.input());

		builder.addOutputSlot(94, 19)
			.setOutputSlotBackground()
			.addItemStack(recipe.output());
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, JuicingRecipe recipe, IFocusGroup focuses) {
		// Non-deprecated form in 19.71.0.475: addAnimatedRecipeArrowWidget returns a
		// placeable widget. (addAnimatedRecipeArrow(int) still exists but is @Deprecated
		// since 19.51.0, forRemoval = true.)
		builder.addAnimatedRecipeArrowWidget(recipe.ticks())
			.setPosition(ARROW_X, ARROW_Y);
	}

	@Override
	public void getTooltip(ITooltipBuilder tooltip, JuicingRecipe recipe, IRecipeSlotsView recipeSlotsView, double mouseX, double mouseY) {
		boolean overArrow = mouseX >= ARROW_X && mouseX < ARROW_X + ARROW_WIDTH
			&& mouseY >= ARROW_Y && mouseY < ARROW_Y + ARROW_HEIGHT;
		if (overArrow) {
			tooltip.add(Component.translatable("jei.kaleidoscope_colombia.juicing.time", recipe.ticks()));
		}
	}

	@Override
	public ResourceLocation getRegistryName(JuicingRecipe recipe) {
		return recipe.id();
	}
}
