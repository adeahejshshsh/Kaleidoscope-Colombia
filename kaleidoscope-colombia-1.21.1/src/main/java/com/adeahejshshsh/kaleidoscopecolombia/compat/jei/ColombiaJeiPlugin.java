package com.adeahejshshsh.kaleidoscopecolombia.compat.jei;

import com.adeahejshshsh.kaleidoscopecolombia.KaleidoscopeColombia;
import com.adeahejshshsh.kaleidoscopecolombia.registry.ModBlocks;
import com.adeahejshshsh.kaleidoscopecolombia.registry.ModItems;
import com.adeahejshshsh.kaleidoscopecolombia.registry.ModRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.Block;

import java.util.List;
import java.util.Objects;

/**
 * JEI integration: shows the two custom recipe types.
 *
 * <p>The entries are read from the client's {@link RecipeManager}, so datapack changes are reflected
 * in JEI automatically; the plugin never hard-codes recipe contents.</p>
 */
@JeiPlugin
public class ColombiaJeiPlugin implements IModPlugin {
    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(KaleidoscopeColombia.MODID, "jei_plugin");

    public static final RecipeType<SqueezingJeiRecipe> SQUEEZING =
            RecipeType.create(KaleidoscopeColombia.MODID, "squeezing", SqueezingJeiRecipe.class);

    public static final RecipeType<HarvestingJeiRecipe> HARVESTING =
            RecipeType.create(KaleidoscopeColombia.MODID, "harvesting", HarvestingJeiRecipe.class);

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new SqueezingRecipeCategory(guiHelper),
                new HarvestingRecipeCategory(guiHelper));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }

        RecipeManager manager = level.getRecipeManager();

        List<SqueezingJeiRecipe> squeezing = manager.getAllRecipesFor(ModRecipes.SQUEEZING.get()).stream()
                .map(holder -> new SqueezingJeiRecipe(
                        holder.id(),
                        holder.value().ingredient(),
                        holder.value().result(),
                        holder.value().time()))
                .toList();
        registration.addRecipes(SQUEEZING, squeezing);

        List<HarvestingJeiRecipe> harvesting = manager.getAllRecipesFor(ModRecipes.HARVESTING.get()).stream()
                .map(holder -> toJeiHarvesting(holder))
                .filter(Objects::nonNull)
                .toList();
        registration.addRecipes(HARVESTING, harvesting);
    }

    private static HarvestingJeiRecipe toJeiHarvesting(RecipeHolder<com.adeahejshshsh.kaleidoscopecolombia.recipe.HarvestingRecipe> holder) {
        Block block = BuiltInRegistries.BLOCK.get(holder.value().block());
        if (block == null) {
            return null;
        }
        return new HarvestingJeiRecipe(holder.id(), block, holder.value().minAge(), holder.value().results());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(SQUEEZING, ModItems.EXPRIMIDOR_DE_LIMONES.get());
        registration.addRecipeCatalysts(HARVESTING, ModBlocks.LIMON_CROP.get());
    }
}
