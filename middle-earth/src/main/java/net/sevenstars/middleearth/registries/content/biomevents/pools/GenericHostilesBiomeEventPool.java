package net.sevenstars.middleearth.registries.content.biomevents.pools;

import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.features.npcs.classes.pools.BrigandNpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.pools.GoblinTownNpcClassPool;
import net.sevenstars.middleearth.resources.datas.biome_events.BiomeEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData;
import net.sevenstars.middleearth.resources.datas.biome_events.data.WildSpawnEventData.PartyMember;

import java.util.List;

public class GenericHostilesBiomeEventPool {
    public final static List<WildSpawnEventData> WILD_BRIGANDS_EASY;

    public final static BiomeEventData CAVE;
    public final static BiomeEventData BRIGANDS;
    public final static BiomeEventData ANDUIN;
    public final static BiomeEventData EMPTY;

    static {
        WILD_BRIGANDS_EASY = List.of(
                new WildSpawnEventData(BrigandNpcClassPool.CHIEFTAIN, new PartyMember(BrigandNpcClassPool.THUG, 2, 3)).requireNight().lightShouldBeAtMost(7),
                new WildSpawnEventData(BrigandNpcClassPool.MERCENARY).withWeight(3).requireNight().lightShouldBeAtMost(7),
                new WildSpawnEventData(BrigandNpcClassPool.THIEF, new PartyMember(BrigandNpcClassPool.THUG, 1, 2)).withWeight(5).requireNight().lightShouldBeAtMost(7),
                new WildSpawnEventData(BrigandNpcClassPool.THUG).withWeight(5).requireNight().lightShouldBeAtMost(7)
        );

        BRIGANDS = new BiomeEventData(false, WILD_BRIGANDS_EASY);

        ANDUIN = new BiomeEventData(false, List.of(
                new WildSpawnEventData(BrigandNpcClassPool.CHIEFTAIN, new PartyMember(BrigandNpcClassPool.THUG, 2, 3)).lightShouldBeAtMost(7),
                new WildSpawnEventData(BrigandNpcClassPool.MERCENARY).withWeight(4).lightShouldBeAtMost(7),
                new WildSpawnEventData(BrigandNpcClassPool.THIEF, new PartyMember(BrigandNpcClassPool.THUG, 1, 2)).withWeight(7).requireNight().lightShouldBeAtMost(7),
                new WildSpawnEventData(BrigandNpcClassPool.THUG).withWeight(8).requireNight().lightShouldBeAtMost(7),
                new WildSpawnEventData(GoblinTownNpcClassPool.GOBLIN).withWeight(5).requireNight().lightShouldBeAtMost(7),
                new WildSpawnEventData(GoblinTownNpcClassPool.SCOUT).withWeight(4).lightShouldBeAtMost(7),
                new WildSpawnEventData(GoblinTownNpcClassPool.WARRIOR, new PartyMember(GoblinTownNpcClassPool.GOBLIN, 1, 2)).withWeight(3).requireNight().lightShouldBeAtMost(7),
                new WildSpawnEventData(GoblinTownNpcClassPool.RIDER).withWeight(2).lightShouldBeAtMost(7),
                new WildSpawnEventData(GoblinTownNpcClassPool.VETERAN).withWeight(2).requireNight().lightShouldBeAtMost(7)
        ));

        CAVE = new BiomeEventData(false, List.of(
            // Higher Levels
                //Creatures
                new WildSpawnEventData(EntitiesME.SHELOBITE_SCUTTLER)
                    .lightShouldBeBetween(0, 7)
                    .withDiscardChance(0.35)
                    .shouldSpawnAbove(0)
                    .withSameEntity(15, 128)
                    .withoutEntitySurfaceOnly(),
                // Lower Levels (Medium Difficulty)
                //Creatures
                new WildSpawnEventData(EntitiesME.CAVE_TROLL)
                    .shouldSpawnBetween(16, -32)
                    .lightShouldBeBetween(0, 7)
                    .withDiscardChance(0.16)
                    .withSameEntity(3, 128)
                    .requireUnderground()
                    .withoutEntitySurfaceOnly(),
                new WildSpawnEventData(EntitiesME.SHELOBITE_SCUTTLER)
                    .shouldSpawnBetween(0, -32)
                    .withDiscardChance(0.15)
                    .lightShouldBeBetween(0, 7)
                    .requireUnderground()
                    .withSameEntity(35, 128)
                    .withoutEntitySurfaceOnly(),
                // Very Low Levels (Higher Difficulty)
                //Creatures
                new WildSpawnEventData(EntitiesME.CAVE_TROLL)
                    .shouldSpawnBelow(-16)
                    .lightShouldBeBetween(0, 7)
                    .requireUnderground()
                    .withSameEntity(3, 128)
                    .withoutEntitySurfaceOnly(),
                new WildSpawnEventData(EntitiesME.SHELOBITE_SCUTTLER)
                    .shouldSpawnBelow(-32)
                    .withDiscardChance(0.25)
                    .lightShouldBeBetween(0, 7)
                    .requireUnderground()
                    .withSameEntity(50, 128)
                    .withoutEntitySurfaceOnly(),
                new WildSpawnEventData(EntitiesME.SPAWN_OF_SHELOB)
                    .shouldSpawnBelow(-32)
                    .withDiscardChance(0.35)
                    .withSameEntity(1, 64)
                    .lightShouldBeBetween(0, 7)
                    .requireUnderground()
                    .withoutEntitySurfaceOnly()
                ));

        EMPTY = new BiomeEventData(false, List.of());
    }
}
