package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.features.npcs.classes.pools.WoodlandRealmNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class WoodlandRealmBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData SCOUTS;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(WoodlandRealmNpcClassPool.HUNTER, new PartyMember(WoodlandRealmNpcClassPool.HUNTER, 0, 2)).withWeight(7),
                new WildSpawnEventData(WoodlandRealmNpcClassPool.RANGER, new PartyMember(WoodlandRealmNpcClassPool.RANGER, 0, 2)).withWeight(5),
                new WildSpawnEventData(WoodlandRealmNpcClassPool.LANCER).withWeight(3),
                new WildSpawnEventData(WoodlandRealmNpcClassPool.WARRIOR, new PartyMember(WoodlandRealmNpcClassPool.WARRIOR, 1, 2)).withWeight(2),
                new WildSpawnEventData(WoodlandRealmNpcClassPool.WARDEN_OF_THE_GLADE)
        ));

        SCOUTS = new BiomeEventData(false, List.of(
                new WildSpawnEventData(WoodlandRealmNpcClassPool.RANGER, new PartyMember(WoodlandRealmNpcClassPool.RANGER, 1, 2)).withWeight(4),
                new WildSpawnEventData(WoodlandRealmNpcClassPool.SENTINEL).withWeight(3),
                new WildSpawnEventData(WoodlandRealmNpcClassPool.NIGHTSHADE).requireNight().lightShouldBeAtMost(7)
        ));
    }
}
