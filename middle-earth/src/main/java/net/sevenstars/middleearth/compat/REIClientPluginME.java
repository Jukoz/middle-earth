package net.sevenstars.middleearth.compat;

import net.sevenstars.middleearth.features.artisan.ArtisanBlocks;
import net.sevenstars.middleearth.features.cooking.CookingBlocks;
import net.sevenstars.middleearth.features.cooking.CookingItems;
import net.sevenstars.middleearth.features.cooking.brew.BrewItems;
import net.sevenstars.middleearth.features.cooking.compat.CookingCategory;
import net.sevenstars.middleearth.features.cooking.compat.CookingDisplays;

import net.sevenstars.middleearth.features.smithing.SmithingBlocks;

import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.screen.OverlayDecider;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.ActionResult;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.features.artisan.compat.ArtisanTableCategory;
import net.sevenstars.middleearth.features.artisan.compat.ArtisanTableDisplay;
import net.sevenstars.middleearth.features.smithing.compat.AlloyingCategory;
import net.sevenstars.middleearth.features.smithing.compat.AlloyingDisplay;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableScreen;
import net.sevenstars.middleearth.gui.structuremanager.bedtag.BedTagScreen;
import net.sevenstars.middleearth.gui.structuremanager.structuremarker.StructureMarkerScreen;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.features.artisan.recipe.ArtisanRecipe;

@Environment(EnvType.CLIENT)
public class REIClientPluginME implements REIClientPlugin {

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new ArtisanTableCategory());
        registry.add(new AlloyingCategory());
        registry.addWorkstations(REICommonPluginME.ARTISAN_TABLE_CATEGORY, EntryStacks.of(ArtisanBlocks.ARTISAN_TABLE));
        registerCooking(registry);
        registry.addWorkstations(REICommonPluginME.FORGE_CATEGORY, EntryStacks.of(SmithingBlocks.FOUNDRY), EntryStacks.of(SmithingBlocks.DWARVEN_FOUNDRY),
                EntryStacks.of(SmithingBlocks.ELVEN_FOUNDRY), EntryStacks.of(SmithingBlocks.ORCISH_FOUNDRY));
    }

    private static void registerCooking(CategoryRegistry registry) {
        String lang = "rei." + net.sevenstars.middleearth.MiddleEarth.MOD_ID + ".category.";
        registry.add(new CookingCategory(CookingDisplays.CROCKPOT, net.minecraft.text.Text.translatable(lang + "crockpot"), CookingBlocks.CROCKPOT));
        registry.add(new CookingCategory(CookingDisplays.SPIT, net.minecraft.text.Text.translatable(lang + "roasting_spit"), CookingBlocks.ROASTING_SPIT));
        registry.add(new CookingCategory(CookingDisplays.BUTCHERING, net.minecraft.text.Text.translatable(lang + "butchering"), net.minecraft.item.Items.CRAFTING_TABLE));
        registry.add(new CookingCategory(CookingDisplays.KEG, net.minecraft.text.Text.translatable(lang + "keg"), BrewItems.KEG));
        registry.addWorkstations(CookingDisplays.CROCKPOT, EntryStacks.of(CookingBlocks.CROCKPOT));
        registry.addWorkstations(CookingDisplays.SPIT, EntryStacks.of(CookingBlocks.ROASTING_SPIT));
        registry.addWorkstations(CookingDisplays.BUTCHERING, EntryStacks.of(net.minecraft.item.Items.CRAFTING_TABLE));
        registry.addWorkstations(CookingDisplays.KEG, EntryStacks.of(BrewItems.KEG), EntryStacks.of(BrewItems.BIG_KEG));
        registry.addWorkstations(CookingDisplays.CAMPFIRE, EntryStacks.of(CookingItems.HEARTH_GRILLE));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        REIClientPlugin.super.registerDisplays(registry);
        registry.beginFiller(ArtisanRecipe.class)
                .fill(ArtisanTableDisplay::new);
        registry.beginFiller(AlloyingRecipe.class)
                .fill(AlloyingDisplay::new);
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        REIClientPlugin.super.registerScreens(registry);
        // These screens tag beds and place markers, not look up items
        registry.registerDecider(new OverlayDecider() {
            @Override
            public <R extends Screen> boolean isHandingScreen(Class<R> screen) {
                return BedTagScreen.class.isAssignableFrom(screen) || StructureMarkerScreen.class.isAssignableFrom(screen);
            }

            @Override
            public <R extends Screen> ActionResult shouldScreenBeOverlaid(R screen) {
                return ActionResult.FAIL;
            }
        });
        registry.registerClickArea(screen -> new Rectangle(75, 30, 20, 30), ArtisanTableScreen.class, REICommonPluginME.ARTISAN_TABLE_CATEGORY);
    }
}
