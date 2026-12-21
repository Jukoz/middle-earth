package net.sevenstars.middleearth.features.generation;

import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedBiomePool;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBiomeData;
import net.sevenstars.middleearth.features.generation.caves.Caves;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import net.sevenstars.middleearth.features.generation.gen.CustomWorldGeneration;
import net.sevenstars.middleearth.features.generation.map.MapPreparation;
import net.sevenstars.middleearth.features.generation.ruins.Ruins;

public class Generation {
    public static void register() {
        StartInMiddleEarth.register();
        Caves.register();
        Ruins.register();
        DeepSpawner.register();

        DimensionRegistryME.register();
        MapBiomeData.loadBiomes();
        BiomeKeyRegistryME.registerModBiomes();
        MapBasedBiomePool.loadBiomes();

        CustomWorldGeneration.generateModWorldGen();

        // the client prepares the map once its window is up (MiddleEarthClient), showing progress on first launch
        if (net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.SERVER) {
            MapPreparation.run();
        }
        // a world never starts before the map data is ready
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTING.register(server -> MapPreparation.awaitReady());
    }
}
