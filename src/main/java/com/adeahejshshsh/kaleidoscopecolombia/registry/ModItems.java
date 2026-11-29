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
