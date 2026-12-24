package net.sevenstars.middleearth.features.wildlife.animals;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.Heightmap;
import net.minecraft.world.biome.SpawnSettings;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import static net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.*;

/** Stoutsnout boars, the Dwarves' mount, found in small wild herds in the Iron Hills and about the Lonely Mountain. */
public class Stoutsnouts {
    public static final EntityType<StoutsnoutEntity> STOUTSNOUT_BOAR = register("stoutsnout_boar",
        EntityType.Builder.create(StoutsnoutEntity::new, SpawnGroup.CREATURE).dimensions(1.2F, 1.2F).eyeHeight(1.0F)
            .passengerAttachments(1.3F).maxTrackingRange(10));
    public static final Item STOUTSNOUT_BOAR_SPAWN_EGG = ItemRegistrar.register("stoutsnout_boar_spawn_egg", SpawnEggItem::new,
        new Item.Settings().spawnEgg(STOUTSNOUT_BOAR), ItemGroupsME.SPAWN_EGGS_CONTENTS);

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, MiddleEarth.id(name));
        EntityType<T> type = Registry.register(Registries.ENTITY_TYPE, key, builder.build(key));
        TranslationEntries.entityEntries.add(type);
        return type;
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(STOUTSNOUT_BOAR, StoutsnoutEntity.createStoutsnoutAttributes());
        SpawnRestriction.register(STOUTSNOUT_BOAR, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, MobEntity::canMobSpawn);
        BiomeModifications.create(MiddleEarth.id("stoutsnout_boars")).add(ModificationPhase.ADDITIONS,
            BiomeSelectors.includeByKey(IRON_HILLS_PLAINS, IRON_HILLS_BASE, IRON_HILLS,
                LONELY_MOUNTAIN_FOOTHILLS, LONELY_MOUNTAIN_BASE, LONELY_MOUNTAIN, LONELY_MOUNTAIN_TAIGA),
            ctx -> ctx.getSpawnSettings().addSpawn(SpawnGroup.CREATURE, new SpawnSettings.SpawnEntry(STOUTSNOUT_BOAR, 2, 4), 3));
    }
}
