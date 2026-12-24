package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.features.npcs.classes.pools.DalishNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class DaleBiomeEventPool {
    public final static BiomeEventData DEFAULT;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(DalishNpcClassPool.MILITIA, new PartyMember(DalishNpcClassPool.MILITIA, 0, 2)).withWeight(7),
                new WildSpawnEventData(DalishNpcClassPool.SOLDIER, new PartyMember(DalishNpcClassPool.MILITIA, 1, 2)).withWeight(3),
                new WildSpawnEventData(DalishNpcClassPool.ELITE_ARCHER, new PartyMember(DalishNpcClassPool.ARCHER, 1, 2)).withWeight(3),
                new WildSpawnEventData(DalishNpcClassPool.KNIGHT)
        ));
    }
}
