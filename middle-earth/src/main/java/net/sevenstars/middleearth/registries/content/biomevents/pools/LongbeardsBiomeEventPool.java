package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.features.npcs.classes.pools.EreborNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.GundabadNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class LongbeardsBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData GREY_PLAINS;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(EreborNpcClassPool.MILITIA, new PartyMember(EreborNpcClassPool.MILITIA, 0, 2)).withWeight(6),
                new WildSpawnEventData(EreborNpcClassPool.SOLDIER, new PartyMember(EreborNpcClassPool.MILITIA, 1, 2)).withWeight(5),
                new WildSpawnEventData(EreborNpcClassPool.VETERAN).withWeight(2),
                new WildSpawnEventData(EreborNpcClassPool.ELITE)
        ));

        GREY_PLAINS = new BiomeEventData(false, List.of(
                new WildSpawnEventData(EreborNpcClassPool.MILITIA).withWeight(4).lightShouldBeAtLeast(5),
                new WildSpawnEventData(EreborNpcClassPool.SOLDIER, new PartyMember(EreborNpcClassPool.MILITIA, 1, 2)).withWeight(3).lightShouldBeAtLeast(5),
                new WildSpawnEventData(EreborNpcClassPool.VETERAN).lightShouldBeAtLeast(5),
                new WildSpawnEventData(GundabadNpcClassPool.SCOUT).withWeight(5).requireNight().lightShouldBeAtMost(7),
                new WildSpawnEventData(GundabadNpcClassPool.MILITIA).withWeight(4).requireNight().lightShouldBeAtMost(7),
                new WildSpawnEventData(GundabadNpcClassPool.WARRIOR, new PartyMember(GundabadNpcClassPool.GOBLIN, 2, 3)).withWeight(3).requireNight().lightShouldBeAtMost(7),
                new WildSpawnEventData(GundabadNpcClassPool.RIDER).withWeight(2)
        ));
    }
}
