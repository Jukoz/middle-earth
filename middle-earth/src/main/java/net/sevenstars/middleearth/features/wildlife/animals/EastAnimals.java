package net.sevenstars.middleearth.features.wildlife.animals;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.*;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.SpawnSettings;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import static net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.*;

/**
 * Animals of the East: brown bear, wild boar, the ravens of Erebor, grey heron and the thrush of Erebor.
 * Their spawns are added to the biomes at load, like the rest of the East wildlife.
 */
public class EastAnimals {
    public static final EntityType<BrownBearEntity> BROWN_BEAR = register("brown_bear",
        EntityType.Builder.create(BrownBearEntity::new, SpawnGroup.CREATURE).dimensions(1.4F, 1.4F).maxTrackingRange(10));
    public static final EntityType<WildBoarEntity> WILD_BOAR = register("wild_boar",
        EntityType.Builder.create(WildBoarEntity::new, SpawnGroup.CREATURE).dimensions(0.9F, 0.9F).maxTrackingRange(10));
    public static final EntityType<RavenEntity> RAVEN = register("raven",
        EntityType.Builder.create(RavenEntity::new, SpawnGroup.CREATURE).dimensions(0.5F, 0.6F).maxTrackingRange(8));
    public static final EntityType<ThrushEntity> THRUSH = register("thrush",
        EntityType.Builder.create(ThrushEntity::new, SpawnGroup.CREATURE).dimensions(0.3F, 0.35F).maxTrackingRange(8));
    public static final EntityType<HeronEntity> HERON = register("heron",
        EntityType.Builder.create(HeronEntity::new, SpawnGroup.CREATURE).dimensions(0.6F, 1.6F).maxTrackingRange(10));

    public static final Item BROWN_BEAR_SPAWN_EGG = egg("brown_bear_spawn_egg", BROWN_BEAR);
    public static final Item WILD_BOAR_SPAWN_EGG = egg("wild_boar_spawn_egg", WILD_BOAR);
    public static final Item RAVEN_SPAWN_EGG = egg("raven_spawn_egg", RAVEN);
    public static final Item THRUSH_SPAWN_EGG = egg("thrush_spawn_egg", THRUSH);
    public static final Item HERON_SPAWN_EGG = egg("heron_spawn_egg", HERON);

    private record Spawn(EntityType<?> type, int weight, int min, int max, RegistryKey<Biome>[] biomes) {}

    @SafeVarargs
    private static <T> T[] of(T... biomes) {
        return biomes;
    }

    private static final Spawn[] SPAWNS = {
        new Spawn(BROWN_BEAR, 2, 1, 2, of(ANDUIN_VALES_FOREST, NORTHERN_RHOVANION_FOREST, EAST_BIGHT)),
        new Spawn(WILD_BOAR, 4, 2, 4, of(EASTERN_RHOVANION_FOREST, NORTHERN_RHOVANION_FOREST, EAST_BIGHT, RHUN_FOREST, KHAND_GROVES)),
        new Spawn(RAVEN, 3, 1, 3, of(DALE, DALE_MEADOW, LONELY_MOUNTAIN_FOOTHILLS, LONELY_MOUNTAIN_BASE, BROWN_LANDS)),
        new Spawn(THRUSH, 2, 1, 1, of(DALE, DALE_FOREST, DALE_MEADOW, LONELY_MOUNTAIN_FOOTHILLS)),
        new Spawn(HERON, 3, 1, 1, of(LONG_LAKE_SHORES, LONG_MARSHES, DALE_RIVERSIDE, ANDUIN_VALES, RIVER_RUNNING))};

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, MiddleEarth.id(name));
        EntityType<T> type = Registry.register(Registries.ENTITY_TYPE, key, builder.build(key));
        TranslationEntries.entityEntries.add(type);
        return type;
    }

    private static Item egg(String name, EntityType<? extends MobEntity> type) {
        return ItemRegistrar.register(name, SpawnEggItem::new, new Item.Settings().spawnEgg(type), ItemGroupsME.SPAWN_EGGS_CONTENTS);
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(BROWN_BEAR, BrownBearEntity.createBrownBearAttributes());
        FabricDefaultAttributeRegistry.register(WILD_BOAR, WildBoarEntity.createWildBoarAttributes());
        FabricDefaultAttributeRegistry.register(RAVEN, RavenEntity.createRavenAttributes());
        FabricDefaultAttributeRegistry.register(THRUSH, ThrushEntity.createThrushAttributes());
        FabricDefaultAttributeRegistry.register(HERON, HeronEntity.createHeronAttributes());

        Heightmap.Type ground = Heightmap.Type.MOTION_BLOCKING_NO_LEAVES;
        SpawnRestriction.register(BROWN_BEAR, SpawnLocationTypes.ON_GROUND, ground, MobEntity::canMobSpawn);
        SpawnRestriction.register(WILD_BOAR, SpawnLocationTypes.ON_GROUND, ground, MobEntity::canMobSpawn);
        SpawnRestriction.register(RAVEN, SpawnLocationTypes.ON_GROUND, ground, RavenEntity::canSpawn);
        SpawnRestriction.register(THRUSH, SpawnLocationTypes.ON_GROUND, ground, RavenEntity::canSpawn);
        SpawnRestriction.register(HERON, SpawnLocationTypes.ON_GROUND, ground, RavenEntity::canSpawn);

        var east = BiomeModifications.create(MiddleEarth.id("east_animals"));
        for (Spawn spawn : SPAWNS)
            east.add(ModificationPhase.ADDITIONS, BiomeSelectors.includeByKey(spawn.biomes()), ctx -> ctx.getSpawnSettings()
                .addSpawn(SpawnGroup.CREATURE, new SpawnSettings.SpawnEntry(spawn.type(), spawn.min(), spawn.max()), spawn.weight()));
    }
}
