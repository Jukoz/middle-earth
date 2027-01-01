package net.sevenstars.middleearth.compat;

import net.sevenstars.middleearth.features.artisan.ArtisanBlocks;

import net.sevenstars.middleearth.features.smithing.SmithingBlocks;

import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.screen.ScreenRegistry;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.ScreenRect;
import net.sevenstars.middleearth.features.artisan.compat.ArtisanTableCategory;
import net.sevenstars.middleearth.features.smithing.compat.AlloyingCategory;
import net.sevenstars.middleearth.features.artisan.gui.ArtisanTableScreen;
import net.sevenstars.middleearth.features.smithing.gui.forge.ForgeAlloyingScreen;

@Environment(EnvType.CLIENT)
public class REIClientPluginME implements REIClientPlugin {

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new ArtisanTableCategory());
        registry.add(new AlloyingCategory());
        registry.addWorkstations(REICommonPluginME.ARTISAN_TABLE_CATEGORY, EntryStacks.of(ArtisanBlocks.ARTISAN_TABLE),
                EntryStacks.of(ArtisanBlocks.ORCISH_ARTISAN_TABLE));
        registry.addWorkstations(REICommonPluginME.FORGE_CATEGORY, EntryStacks.of(SmithingBlocks.FORGE));
    }

    @Override
    public void registerScreens(ScreenRegistry registry) {
        REIClientPlugin.super.registerScreens(registry);
        // The artisan table has no arrow, so its title is the click area
        registry.registerContainerClickArea(screen -> toClickArea(screen.getTitleArea()), ArtisanTableScreen.class, REICommonPluginME.ARTISAN_TABLE_CATEGORY);
        // The arrow is thin, so give it some margin
        Rectangle forgeArrow = toClickArea(ForgeAlloyingScreen.PROGRESS_ARROW);
        forgeArrow.grow(2, 2);
        registry.registerContainerClickArea(forgeArrow, ForgeAlloyingScreen.class, REICommonPluginME.FORGE_CATEGORY);
    }

    private static Rectangle toClickArea(ScreenRect area) {
        return new Rectangle(area.getLeft(), area.getTop(), area.width(), area.height());
    }
}
