package net.sevenstars.middleearth.features.smithing;

import net.sevenstars.middleearth.common.feature.Feature;

public class Smithing implements Feature {
    @Override
    public void register() {
        SmithingRecipes.register();
        Feature.load(SmithingBlocks.class, SmithingBlockEntities.class);
        SmithingScreenHandlers.register();
        Feature.load(SmithingItems.class, net.sevenstars.middleearth.features.smithing.ithildin.IthildinInlay.class,
            net.sevenstars.middleearth.features.smithing.rack.SmithingRacks.class);
        net.sevenstars.middleearth.features.smithing.ithildin.IthildinInlay.register();
        net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem.registerLock();
    }
}
