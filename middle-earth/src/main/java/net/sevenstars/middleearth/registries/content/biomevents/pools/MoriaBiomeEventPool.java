package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;

import java.util.List;

public class MoriaBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData EREGION;

    static {
        DEFAULT = new BiomeEventData(false, List.of());

        EREGION = new BiomeEventData(false, List.of()).withMoreWildSpawns(GenericHostilesBiomeEventPool.WILD_BRIGANDS_EASY);
    }
}
