package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.features.npcs.classes.pools.BrigandNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.MoriaNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class MoriaBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData EREGION;

    static {
        // Its goblins and warriors live underground, where wild folk are not placed
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(MoriaNpcClassPool.MILITIA).withWeight(5),
                new WildSpawnEventData(MoriaNpcClassPool.SCOUT).withWeight(4),
                new WildSpawnEventData(MoriaNpcClassPool.RIDER).withWeight(4),
                new WildSpawnEventData(MoriaNpcClassPool.VETERAN).withWeight(3).requireNight(),
                new WildSpawnEventData(MoriaNpcClassPool.CHIEF, new PartyMember(MoriaNpcClassPool.WARRIOR, 2, 3)).requireNight()
        ));

        EREGION = new BiomeEventData(false, List.of(
                new WildSpawnEventData(BrigandNpcClassPool.THIEF).withWeight(2),
                new WildSpawnEventData(BrigandNpcClassPool.THUG),
                new WildSpawnEventData(MoriaNpcClassPool.SCOUT).withWeight(3),
                new WildSpawnEventData(MoriaNpcClassPool.RIDER)
        )).withMoreWildSpawns(GenericHostilesBiomeEventPool.WILD_BRIGANDS_EASY);
    }
}
