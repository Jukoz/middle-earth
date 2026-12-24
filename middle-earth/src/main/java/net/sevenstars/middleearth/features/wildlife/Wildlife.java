package net.sevenstars.middleearth.features.wildlife;

import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.wildlife.animals.EastAnimals;
import net.sevenstars.middleearth.features.wildlife.animals.ShirePonies;
import net.sevenstars.middleearth.features.wildlife.animals.Stoutsnouts;
import net.sevenstars.middleearth.features.wildlife.saddlebags.Saddlebags;

/** Regional flora and fauna passes, added to the biomes at load. */
public class Wildlife implements Feature {
    @Override
    public void register() {
        Feature.load(EastPlants.class, EastFish.class, EastBrews.class, EastAnimals.class, ShirePonies.class, Stoutsnouts.class, Saddlebags.class);
        EastPlants.register();
        EastFish.register();
        EastBrews.register();
        EastAnimals.register();
        ShirePonies.register();
        Stoutsnouts.register();
        EastWildlife.register();
        EastFlora.register();
        SteppeHorses.register();
        Saddlebags.register();
    }
}
