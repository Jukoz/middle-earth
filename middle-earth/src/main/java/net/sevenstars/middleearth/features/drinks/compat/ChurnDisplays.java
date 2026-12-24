package net.sevenstars.middleearth.features.drinks.compat;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.registry.display.ServerDisplayRegistry;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.features.cooking.brew.DrinkVesselItem;
import net.sevenstars.middleearth.features.cooking.compat.CookingDisplay;
import net.sevenstars.middleearth.features.drinks.DrinkIngredients;

import java.util.List;
import java.util.Optional;

/** The butter churn's REI page: milk skimmed for cream, or churned on into butter and buttermilk. */
public final class ChurnDisplays {
    public static final CategoryIdentifier<CookingDisplay> BUTTER_CHURN = CategoryIdentifier.of(MiddleEarth.MOD_ID, "butter_churn");
    private static final String NOTE = "rei." + MiddleEarth.MOD_ID + ".butter_churn.";

    private ChurnDisplays() {}

    public static void register(ServerDisplayRegistry registry, MinecraftServer server) {
        registry.add(new CookingDisplay(BUTTER_CHURN.getIdentifier(), List.of(EntryIngredients.of(Items.MILK_BUCKET), EntryIngredients.of(Items.GLASS_BOTTLE)),
            List.of(EntryIngredients.of(DrinkIngredients.CREAM)), NOTE + "cream", List.of()));
        ItemStack buttermilk = DrinkVesselItem.bottle(server.getOverworld(),
            new BrewContents(MiddleEarth.id("buttermilk"), 0, Optional.empty(), Optional.empty(), Optional.empty()));
        registry.add(new CookingDisplay(BUTTER_CHURN.getIdentifier(), List.of(EntryIngredients.of(Items.MILK_BUCKET), EntryIngredients.of(new ItemStack(Items.GLASS_BOTTLE, 3))),
            List.of(EntryIngredients.of(new ItemStack(DrinkIngredients.BUTTER, 2)), EntryIngredients.of(buttermilk.copyWithCount(3))),
            NOTE + "butter", List.of()));
    }
}
