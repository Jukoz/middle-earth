package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;

import java.util.List;

public class LongbeardsBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData GREY_PLAINS;

    static {
        DEFAULT = new BiomeEventData(false, List.of());

        GREY_PLAINS = new BiomeEventData(false, List.of());
    }
}
