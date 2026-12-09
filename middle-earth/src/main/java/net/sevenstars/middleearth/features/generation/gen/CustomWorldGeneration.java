package net.sevenstars.middleearth.features.generation.gen;

import net.sevenstars.middleearth.features.generation.biomes.caves.CaveBiomesME;
import net.sevenstars.middleearth.features.generation.gen.structure.RulePoolElement;

public class CustomWorldGeneration {

    public static void generateModWorldGen() {
        RulePoolElement.register();
        CaveBiomesME.init();
        FeatureRegistryME.init();
        TreeGenerationME.generateTrees();
    }

}
