package net.sevenstars.middleearth.features.smithing;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.smithing.network.ShapingAnvilRecipePacket;

public class Smithing implements Feature {
    @Override
    public void register() {
        SmithingRecipes.register();
        Feature.load(SmithingBlocks.class, SmithingBlockEntities.class);
        SmithingScreenHandlers.register();
        Feature.load(SmithingItems.class);

        PayloadTypeRegistry.playS2C().register(ShapingAnvilRecipePacket.ID, ShapingAnvilRecipePacket.CODEC);
    }
}
