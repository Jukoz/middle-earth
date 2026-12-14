package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;

import java.util.List;

public class WoodlandRealmBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData SCOUTS;

    static {
        DEFAULT = new BiomeEventData(false, List.of());

        SCOUTS = new BiomeEventData(false, List.of());
    }
}
