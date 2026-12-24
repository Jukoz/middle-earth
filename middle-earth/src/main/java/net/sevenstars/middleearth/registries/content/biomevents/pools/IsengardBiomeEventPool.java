package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.features.npcs.classes.pools.IsengardNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class IsengardBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData SCOUTS;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(IsengardNpcClassPool.SNAGA).withWeight(6),
                new WildSpawnEventData(IsengardNpcClassPool.WARRIOR, new PartyMember(IsengardNpcClassPool.SNAGA, 0, 2)).withWeight(5),
                new WildSpawnEventData(IsengardNpcClassPool.URUK_HAI_SCOUT, new PartyMember(IsengardNpcClassPool.URUK_HAI_SCOUT, 0, 2)).withWeight(8),
                new WildSpawnEventData(IsengardNpcClassPool.URUK_HAI_SOLDIER).withWeight(7),
                new WildSpawnEventData(IsengardNpcClassPool.URUK_HAI_VETERAN).withWeight(4),
                new WildSpawnEventData(IsengardNpcClassPool.URUK_HAI_BERSERKER).withWeight(2),
                new WildSpawnEventData(IsengardNpcClassPool.URUK_HAI_LEADER, new PartyMember(IsengardNpcClassPool.URUK_HAI_SOLDIER, 2, 3))
        ));

        SCOUTS = new BiomeEventData(false, List.of(
                new WildSpawnEventData(IsengardNpcClassPool.URUK_HAI_SCOUT, new PartyMember(IsengardNpcClassPool.URUK_HAI_SCOUT, 1, 2)).withWeight(3),
                new WildSpawnEventData(IsengardNpcClassPool.WARRIOR).withWeight(2)
        ));
    }
}
