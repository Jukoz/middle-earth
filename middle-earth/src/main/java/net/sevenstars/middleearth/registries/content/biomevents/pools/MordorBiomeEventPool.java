package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.features.npcs.classes.pools.GondorianNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.MordorNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class MordorBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData NURN;
    public final static BiomeEventData SCOUTS;
    public final static BiomeEventData ITHILIEN;
    public final static BiomeEventData DOL_GULDUR;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
                new WildSpawnEventData(MordorNpcClassPool.SNAGA).withWeight(5),
                new WildSpawnEventData(MordorNpcClassPool.SCOUT).withWeight(5),
                new WildSpawnEventData(MordorNpcClassPool.MILITIA).withWeight(5),
                new WildSpawnEventData(MordorNpcClassPool.WARRIOR, new PartyMember(MordorNpcClassPool.SNAGA, 2, 3)).withWeight(5),
                new WildSpawnEventData(MordorNpcClassPool.VETERAN).withWeight(2),
                new WildSpawnEventData(MordorNpcClassPool.CAPTAIN, new PartyMember(MordorNpcClassPool.WARRIOR, 2, 3)),
                new WildSpawnEventData(EntitiesME.CAVE_TROLL).withSameEntity(1, 256).withEntitySurfaceOnly()
        ));

        NURN = new BiomeEventData(false, List.of(
                new WildSpawnEventData(MordorNpcClassPool.SNAGA).withWeight(5),
                new WildSpawnEventData(MordorNpcClassPool.SCOUT).withWeight(5),
                new WildSpawnEventData(MordorNpcClassPool.MILITIA).withWeight(5),
                new WildSpawnEventData(MordorNpcClassPool.WARRIOR).withWeight(5)
        ));

        SCOUTS = new BiomeEventData(false, List.of(
                new WildSpawnEventData(MordorNpcClassPool.SCOUT, new PartyMember(MordorNpcClassPool.SCOUT, 1, 2)).withWeight(4),
                new WildSpawnEventData(MordorNpcClassPool.MILITIA).withWeight(3),
                new WildSpawnEventData(MordorNpcClassPool.WARRIOR).withWeight(2)
        ));

        ITHILIEN = new BiomeEventData(false, List.of(
                new WildSpawnEventData(MordorNpcClassPool.SCOUT).withWeight(4),
                new WildSpawnEventData(MordorNpcClassPool.MILITIA).withWeight(3),
                new WildSpawnEventData(MordorNpcClassPool.WARRIOR).withWeight(2),
                new WildSpawnEventData(GondorianNpcClassPool.SOLDIER).withWeight(4),
                new WildSpawnEventData(GondorianNpcClassPool.KNIGHT)
        ));

        DOL_GULDUR = new BiomeEventData(false, List.of(
                new WildSpawnEventData(MordorNpcClassPool.SCOUT).withWeight(4),
                new WildSpawnEventData(MordorNpcClassPool.SNAGA).withWeight(4),
                new WildSpawnEventData(MordorNpcClassPool.DOL_GULDUR_SCOUT).withWeight(5),
                new WildSpawnEventData(MordorNpcClassPool.DOL_GULDUR_WARRIOR, new PartyMember(MordorNpcClassPool.DOL_GULDUR_SCOUT, 1, 2)).withWeight(2)
        ));
    }
}
