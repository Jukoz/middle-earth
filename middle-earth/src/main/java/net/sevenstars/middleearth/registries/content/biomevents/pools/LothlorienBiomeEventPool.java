package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.features.npcs.classes.pools.LorienNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class LothlorienBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData SCOUTS;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(LorienNpcClassPool.CIVILIAN).withWeight(10).shouldSpawnAbove(64),
                new WildSpawnEventData(LorienNpcClassPool.RANGER, new PartyMember(LorienNpcClassPool.RANGER, 0, 2)).withWeight(9).shouldSpawnAbove(64),
                new WildSpawnEventData(LorienNpcClassPool.WARRIOR, new PartyMember(LorienNpcClassPool.WARRIOR, 0, 2)).withWeight(7).shouldSpawnAbove(64),
                new WildSpawnEventData(LorienNpcClassPool.KNIGHT, new PartyMember(LorienNpcClassPool.WARRIOR, 1, 2)).withWeight(4).shouldSpawnAbove(64),
                new WildSpawnEventData(LorienNpcClassPool.EGLADIL_SENTINEL).shouldSpawnAbove(64),
                new WildSpawnEventData(LorienNpcClassPool.EGLADIL_COMMANDER).shouldSpawnAbove(64)
        ));

        SCOUTS = new BiomeEventData(false, List.of(
                new WildSpawnEventData(LorienNpcClassPool.RANGER, new PartyMember(LorienNpcClassPool.RANGER, 1, 2)).withWeight(4).shouldSpawnAbove(64),
                new WildSpawnEventData(LorienNpcClassPool.SENTINEL).shouldSpawnAbove(64)
        ));
    }
}
