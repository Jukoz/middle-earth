package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.features.npcs.classes.pools.GundabadNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class GundabadBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData SCOUTS;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(GundabadNpcClassPool.GOBLIN).withWeight(6),
                new WildSpawnEventData(GundabadNpcClassPool.SCOUT).withWeight(7),
                new WildSpawnEventData(GundabadNpcClassPool.MILITIA).withWeight(6),
                new WildSpawnEventData(GundabadNpcClassPool.WARRIOR, new PartyMember(GundabadNpcClassPool.GOBLIN, 2, 3)).withWeight(5),
                new WildSpawnEventData(GundabadNpcClassPool.RIDER).withWeight(2),
                new WildSpawnEventData(GundabadNpcClassPool.VETERAN).withWeight(2),
                new WildSpawnEventData(GundabadNpcClassPool.LEADER, new PartyMember(GundabadNpcClassPool.WARRIOR, 2, 3))
        ));

        SCOUTS = new BiomeEventData(false, List.of(
                new WildSpawnEventData(GundabadNpcClassPool.SCOUT).withWeight(4),
                new WildSpawnEventData(GundabadNpcClassPool.MILITIA).withWeight(3),
                new WildSpawnEventData(GundabadNpcClassPool.WARRIOR).withWeight(2),
                new WildSpawnEventData(GundabadNpcClassPool.RIDER)
        ));
    }
}
