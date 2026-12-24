package net.sevenstars.middleearth.features.drinks;

import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.render.BlockRenderLayer;
import net.sevenstars.middleearth.common.feature.ClientFeature;

/** The drink and dish plants and the churn draw with cut-out edges. */
public class DrinksClient implements ClientFeature {
    @Override
    public void registerClient() {
        for (var block : new net.minecraft.block.Block[]{DrinkIngredients.MILLET_CROP, DrinkIngredients.CARDAMOM_CROP, DrinkIngredients.WILD_MILLET,
            DrinkIngredients.WILD_CARDAMOM, DrinkIngredients.ELDER_BUSH, DrinkIngredients.BUTTER_CHURN,
            net.sevenstars.middleearth.features.dishes.DishIngredients.OATS_CROP, net.sevenstars.middleearth.features.dishes.DishIngredients.WILD_OATS}) {
            BlockRenderLayerMap.putBlock(block, BlockRenderLayer.CUTOUT);
        }
    }
}
