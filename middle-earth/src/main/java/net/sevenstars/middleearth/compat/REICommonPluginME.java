package net.sevenstars.middleearth.compat;

import net.sevenstars.middleearth.features.smithing.SmithingRecipes;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializerRegistry;
import me.shedaniel.rei.api.common.plugins.REICommonPlugin;
import me.shedaniel.rei.api.common.registry.display.ServerDisplayRegistry;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.artisan.compat.ArtisanTableDisplay;
import net.sevenstars.middleearth.features.smithing.compat.AlloyingDisplay;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.features.artisan.recipe.ArtisanRecipe;
import net.sevenstars.middleearth.recipe.RecipesME;

public class REICommonPluginME implements REICommonPlugin {
    public static final CategoryIdentifier<ArtisanTableDisplay> ARTISAN_TABLE_CATEGORY = CategoryIdentifier.of(MiddleEarth.MOD_ID, "artisan_table");
    public static final CategoryIdentifier<AlloyingDisplay> FORGE_CATEGORY = CategoryIdentifier.of(MiddleEarth.MOD_ID, "forge");

    @Override
    public void registerDisplaySerializer(DisplaySerializerRegistry registry) {
        REICommonPlugin.super.registerDisplaySerializer(registry);
        registry.register(MiddleEarth.id("artisan_table"), ArtisanTableDisplay.SERIALIZER);
        registry.register(MiddleEarth.id("forge"), AlloyingDisplay.SERIALIZER);
    }

    @Override
    public void registerDisplays(ServerDisplayRegistry registry) {
        REICommonPlugin.super.registerDisplays(registry);

        registry.beginRecipeFiller(ArtisanRecipe.class)
                .filterType(RecipesME.ARTISAN_TABLE_SUPPLIER.get())
                .fill(entry -> new ArtisanTableDisplay(entry.value()));
        registry.beginRecipeFiller(AlloyingRecipe.class)
                .filterType(SmithingRecipes.FORGE)
                .filter(entry -> entry.value().output != MetalTypes.CHICKEN_NUGGY)
                .fill(entry -> new AlloyingDisplay(entry.value()));
    }
}
