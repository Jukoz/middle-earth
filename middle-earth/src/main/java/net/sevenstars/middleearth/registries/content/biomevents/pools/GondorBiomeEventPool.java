package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.features.npcs.classes.pools.GondorianNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.MordorNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class GondorBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData PEASANT_FIEF;
    public final static BiomeEventData OSGILIATH;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(GondorianNpcClassPool.MILITIA, new PartyMember(GondorianNpcClassPool.MILITIA, 0, 2)).withWeight(5),
                new WildSpawnEventData(GondorianNpcClassPool.SOLDIER, new PartyMember(GondorianNpcClassPool.MILITIA, 1, 2)).withWeight(4),
                new WildSpawnEventData(GondorianNpcClassPool.KNIGHT, new PartyMember(GondorianNpcClassPool.SOLDIER, 2, 3)).withWeight(2),
                new WildSpawnEventData(GondorianNpcClassPool.VETERAN).withWeight(2),
                new WildSpawnEventData(GondorianNpcClassPool.LEADER, new PartyMember(GondorianNpcClassPool.SOLDIER, 2, 3))
        ));

        PEASANT_FIEF = new BiomeEventData(false, List.of(
                new WildSpawnEventData(GondorianNpcClassPool.MILITIA, new PartyMember(GondorianNpcClassPool.MILITIA, 0, 2)).withWeight(6),
                new WildSpawnEventData(GondorianNpcClassPool.SOLDIER, new PartyMember(GondorianNpcClassPool.MILITIA, 1, 2)).withWeight(3),
                new WildSpawnEventData(GondorianNpcClassPool.KNIGHT)
        ));

        OSGILIATH = new BiomeEventData(false, List.of(
                new WildSpawnEventData(MordorNpcClassPool.SCOUT).withWeight(4),
                new WildSpawnEventData(MordorNpcClassPool.MILITIA).withWeight(3),
                new WildSpawnEventData(MordorNpcClassPool.WARRIOR, new PartyMember(MordorNpcClassPool.MILITIA, 1, 2)).withWeight(2),
                new WildSpawnEventData(GondorianNpcClassPool.SOLDIER).withWeight(7),
                new WildSpawnEventData(GondorianNpcClassPool.KNIGHT, new PartyMember(GondorianNpcClassPool.SOLDIER, 1, 2)).withWeight(2),
                new WildSpawnEventData(GondorianNpcClassPool.VETERAN).withWeight(2)
        )).withMoreWildSpawns(GenericHostilesBiomeEventPool.WILD_BRIGANDS_EASY);
    }
}
