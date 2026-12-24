package net.sevenstars.middleearth.compat;

import net.sevenstars.middleearth.features.smithing.SmithingRecipes;

import dev.architectury.utils.GameInstance;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializerRegistry;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.plugins.REICommonPlugin;
import me.shedaniel.rei.api.common.registry.display.ServerDisplayRegistry;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.recipe.RecipeEntry;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.artisan.compat.ArtisanTableDisplay;
import net.sevenstars.middleearth.features.smithing.compat.AlloyingDisplay;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.features.artisan.recipe.ArtisanRecipe;
import net.sevenstars.middleearth.recipe.RecipesME;

import java.util.Collection;
import java.util.List;

public class REICommonPluginME implements REICommonPlugin {
    public static final CategoryIdentifier<ArtisanTableDisplay> ARTISAN_TABLE_CATEGORY = CategoryIdentifier.of(MiddleEarth.MOD_ID, "artisan_table");
    public static final CategoryIdentifier<AlloyingDisplay> FORGE_CATEGORY = CategoryIdentifier.of(MiddleEarth.MOD_ID, "forge");

    @Override
    public void registerDisplaySerializer(DisplaySerializerRegistry registry) {
        REICommonPlugin.super.registerDisplaySerializer(registry);
        registry.register(MiddleEarth.id("artisan_table"), ArtisanTableDisplay.SERIALIZER);
        registry.register(MiddleEarth.id("forge"), AlloyingDisplay.SERIALIZER);
        registry.register(MiddleEarth.id("cooking"), net.sevenstars.middleearth.features.cooking.compat.CookingDisplay.SERIALIZER);
    }

    @Override
    public void registerDisplays(ServerDisplayRegistry registry) {
        REICommonPlugin.super.registerDisplays(registry);

        Collection<RecipeEntry<ArtisanRecipe>> recipeEntryList = GameInstance.getServer().getRecipeManager().getAllOfType(RecipesME.ARTISAN_TABLE_SUPPLIER.get());
        for(RecipeEntry<ArtisanRecipe> recipeEntry : recipeEntryList) {
            ArtisanRecipe artisanRecipe = recipeEntry.value();
            List<EntryIngredient> inputs = ArtisanTableDisplay.getInputs(artisanRecipe);
            registry.add(new ArtisanTableDisplay(inputs, List.of(EntryIngredients.of(artisanRecipe.getOutput())), artisanRecipe.category));
        }

        Collection<RecipeEntry<AlloyingRecipe>> alloyRecipeEntryList = GameInstance.getServer().getRecipeManager().getAllOfType(SmithingRecipes.FORGE);
        for(RecipeEntry<AlloyingRecipe> recipeEntry : alloyRecipeEntryList) {
            AlloyingRecipe alloyRecipe = recipeEntry.value();
            if(!alloyRecipe.output.contains("nugget")) {
                List<EntryIngredient> inputs = AlloyingDisplay.getInputs(alloyRecipe);
                registry.add(new AlloyingDisplay(inputs, alloyRecipe.output, alloyRecipe.amount));
            }
        }

        net.sevenstars.middleearth.features.cooking.compat.CookingDisplays.register(registry, GameInstance.getServer());
        net.sevenstars.middleearth.features.remedies.compat.RemedyDisplays.register(registry, GameInstance.getServer());
        net.sevenstars.middleearth.features.cooking.compat.DryingDisplays.register(registry);
        net.sevenstars.middleearth.features.drinks.compat.ChurnDisplays.register(registry, GameInstance.getServer());
        net.sevenstars.middleearth.features.drinks.compat.NamedBrewDisplays.register(registry, GameInstance.getServer());
        net.sevenstars.middleearth.features.dishes.compat.NamedStewDisplays.register(registry, GameInstance.getServer());
    }
}
