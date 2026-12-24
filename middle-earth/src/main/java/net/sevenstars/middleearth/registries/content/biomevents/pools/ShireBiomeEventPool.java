package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.features.npcs.classes.pools.ShireNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class ShireBiomeEventPool {
    public final static BiomeEventData DEFAULT;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(ShireNpcClassPool.PEASANT).withWeight(12),
                new WildSpawnEventData(ShireNpcClassPool.MILITIA, new PartyMember(ShireNpcClassPool.MILITIA, 0, 2)).withWeight(3),
                new WildSpawnEventData(ShireNpcClassPool.SHIRRIFF)
        ));
    }
}
