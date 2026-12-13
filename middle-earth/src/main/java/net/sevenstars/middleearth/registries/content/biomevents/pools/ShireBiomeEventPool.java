package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;

import java.util.List;

public class ShireBiomeEventPool {
    public final static BiomeEventData DEFAULT;

    static {
        DEFAULT = new BiomeEventData(false, List.of());
    }
}
