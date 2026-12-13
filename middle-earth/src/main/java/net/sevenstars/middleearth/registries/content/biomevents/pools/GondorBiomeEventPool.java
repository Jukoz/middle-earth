package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;

import java.util.List;

public class GondorBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData PEASANT_FIEF;
    public final static BiomeEventData OSGILIATH;

    static {
        DEFAULT = new BiomeEventData(false, List.of());

        PEASANT_FIEF = new BiomeEventData(false, List.of());

        OSGILIATH = new BiomeEventData(false, List.of()).withMoreWildSpawns(GenericHostilesBiomeEventPool.WILD_BRIGANDS_EASY);
    }
}
