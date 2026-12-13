package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;

import java.util.List;

public class MordorBiomeEventPool {
    public final static BiomeEventData DEFAULT;
    public final static BiomeEventData NURN;
    public final static BiomeEventData SCOUTS;
    public final static BiomeEventData ITHILIEN;
    public final static BiomeEventData DOL_GULDUR;

    static {
        DEFAULT = new BiomeEventData(false, List.of(
            new WildSpawnEventData(EntitiesME.CAVE_TROLL).withSameEntity(1, 256).withEntitySurfaceOnly()
        ));

        NURN = new BiomeEventData(false, List.of());

        SCOUTS = new BiomeEventData(false, List.of());

        ITHILIEN = new BiomeEventData(false, List.of());

        DOL_GULDUR = new BiomeEventData(false, List.of());
    }
}
