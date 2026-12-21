package net.sevenstars.middleearth.features.wildlife;

import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.wildlife.animals.EastAnimals;

/** Regional flora and fauna passes, added to the biomes at load. */
public class Wildlife implements Feature {
    @Override
    public void register() {
        Feature.load(EastPlants.class, EastFish.class, EastBrews.class, EastAnimals.class);
        EastPlants.register();
        EastFish.register();
        EastBrews.register();
        EastAnimals.register();
        EastWildlife.register();
        EastFlora.register();
        SteppeHorses.register();
    }
}
