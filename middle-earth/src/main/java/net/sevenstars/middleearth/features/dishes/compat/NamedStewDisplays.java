package net.sevenstars.middleearth.features.dishes.compat;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.registry.display.ServerDisplayRegistry;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.CookingItems;
import net.sevenstars.middleearth.features.cooking.compat.CookingDisplay;
import net.sevenstars.middleearth.features.dishes.DishIngredients;

import java.util.List;

/** The named stews' REI page: what a crockpot stew must hold, and the stew under its name. */
public final class NamedStewDisplays {
    public static final CategoryIdentifier<CookingDisplay> NAMED_STEWS = CategoryIdentifier.of(MiddleEarth.MOD_ID, "named_stews");
    private static final String NOTE = "rei." + MiddleEarth.MOD_ID + ".named_stew";

    private NamedStewDisplays() {}

    public static void register(ServerDisplayRegistry registry, MinecraftServer server) {
        server.getRegistryManager().getOptional(DishIngredients.NAMED_STEW).ifPresent(named -> named.forEach(stew -> {
            ItemStack shown = new ItemStack(CookingItems.STEW);
            shown.set(DataComponentTypes.ITEM_NAME, Text.translatable(stew.name()));
            registry.add(new CookingDisplay(NAMED_STEWS.getIdentifier(), stew.needs().stream().map(EntryIngredients::ofIngredient).toList(),
                List.of(EntryIngredients.of(shown)), NOTE, List.of()));
        }));
    }
}
