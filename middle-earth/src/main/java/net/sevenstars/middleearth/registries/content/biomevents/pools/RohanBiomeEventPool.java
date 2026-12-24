package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.features.npcs.classes.pools.RohirricNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class RohanBiomeEventPool {
    public final static BiomeEventData DEFAULT;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(RohirricNpcClassPool.MILITIA, new PartyMember(RohirricNpcClassPool.MILITIA, 0, 2)).withWeight(7),
                new WildSpawnEventData(RohirricNpcClassPool.SOLDIER, new PartyMember(RohirricNpcClassPool.MILITIA, 1, 2)).withWeight(3),
                new WildSpawnEventData(RohirricNpcClassPool.KNIGHT, new PartyMember(RohirricNpcClassPool.SOLDIER, 2, 3)).withWeight(2),
                new WildSpawnEventData(RohirricNpcClassPool.EORLING_MARSHAL, new PartyMember(RohirricNpcClassPool.SOLDIER, 2, 3))
        ));
    }
}
