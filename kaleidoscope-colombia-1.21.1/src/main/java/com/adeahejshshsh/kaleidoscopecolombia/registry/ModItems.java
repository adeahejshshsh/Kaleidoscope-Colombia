package com.adeahejshshsh.kaleidoscopecolombia.registry;

import com.adeahejshshsh.kaleidoscopecolombia.KaleidoscopeColombia;
import com.adeahejshshsh.kaleidoscopecolombia.item.ExprimidorItem;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Items registered by the mod. */
public final class ModItems {
    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(KaleidoscopeColombia.MODID);

    public static final DeferredItem<Item> BUNUELO = ITEMS.register("bunuelo",
            () -> new Item(food(2, 0.6F).stacksTo(16)));

    public static final DeferredItem<Item> LIMON = ITEMS.register("limon",
            () -> new Item(food(2, 0.1F).stacksTo(16)));

    public static final DeferredItem<Item> LIMON_CORTADO = ITEMS.register("limon_cortado",
            () -> new Item(food(1, 0.1F).stacksTo(16)));

    public static final DeferredItem<ItemNameBlockItem> SEMILLAS_DE_LIMON = ITEMS.register("semillas_de_limon",
            () -> new ItemNameBlockItem(ModBlocks.LIMON_CROP.get(), new Item.Properties().stacksTo(64)));

    public static final DeferredItem<ExprimidorItem> EXPRIMIDOR_DE_LIMONES = ITEMS.register("exprimidor_de_limones",
            () -> new ExprimidorItem(new Item.Properties().stacksTo(1)));

    public static final DeferredItem<Item> JUGO_DE_LIMON = ITEMS.register("jugo_de_limon",
            () -> new Item(new Item.Properties().stacksTo(16)));

    public static final DeferredItem<Item> QUESO = ITEMS.register("queso",
            () -> new Item(food(1, 0.6F)));

    public static final DeferredItem<Item> BUNUELO_CRUDO = ITEMS.register("bunuelo_crudo",
            () -> new Item(food(1, 0.1F).stacksTo(16)));

    private ModItems() {
    }

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder()
                .nutrition(nutrition)
                .saturationModifier(saturation)
                .build());
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
