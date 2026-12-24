package net.sevenstars.middleearth.features.wildlife.animals;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.biome.v1.ModificationPhase;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.*;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Item;
import net.minecraft.item.SpawnEggItem;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.Heightmap;
import net.minecraft.world.ServerWorldAccess;
import net.minecraft.world.biome.SpawnSettings;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import static net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.*;

/**
 * Shire ponies, found grazing in the Shire, Buckland and Bree-land and nowhere else.
 * There are no Bree or Buckland biomes, so in the Eriador biomes around them a spawn needs to fall inside
 * a circle drawn on the map around each.
 */
public class ShirePonies {
    public static final EntityType<ShirePonyEntity> SHIRE_PONY = register("shire_pony",
        EntityType.Builder.create(ShirePonyEntity::new, SpawnGroup.CREATURE).dimensions(1.1F, 1.1F).eyeHeight(1.05F)
            .passengerAttachments(1.13F).maxTrackingRange(10));
    public static final Item SHIRE_PONY_SPAWN_EGG = ItemRegistrar.register("shire_pony_spawn_egg", SpawnEggItem::new,
        new Item.Settings().spawnEgg(SHIRE_PONY), ItemGroupsME.SPAWN_EGGS_CONTENTS);

    private static final int HERD_CAP = 8, HERD_RANGE = 48;
    private static final int BLOCKS_PER_PIXEL = MiddleEarthMapConfigs.PIXEL_WEIGHT << MiddleEarthMapConfigs.MAP_ITERATION;
    // map pixel centre and radius: Bree, Staddle and Archet under Bree-hill; Buckland north of the Shire's own biome
    private static final int[][] LANDS = {{1078, 900, 20}, {1000, 905, 12}};

    private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
        RegistryKey<EntityType<?>> key = RegistryKey.of(RegistryKeys.ENTITY_TYPE, MiddleEarth.id(name));
        EntityType<T> type = Registry.register(Registries.ENTITY_TYPE, key, builder.build(key));
        TranslationEntries.entityEntries.add(type);
        return type;
    }

    public static void register() {
        FabricDefaultAttributeRegistry.register(SHIRE_PONY, ShirePonyEntity.createPonyAttributes());
        SpawnRestriction.register(SHIRE_PONY, SpawnLocationTypes.ON_GROUND, Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, ShirePonies::canSpawn);
        BiomeModifications.create(MiddleEarth.id("shire_ponies")).add(ModificationPhase.ADDITIONS,
            BiomeSelectors.includeByKey(SHIRE, SHIRE_EDGE, SHIRE_HILLS, OLD_ARTHEDAIN, OLD_CARDOLAN),
            ctx -> ctx.getSpawnSettings().addSpawn(SpawnGroup.CREATURE, new SpawnSettings.SpawnEntry(SHIRE_PONY, 2, 4), 4));
    }

    private static boolean canSpawn(EntityType<ShirePonyEntity> type, ServerWorldAccess world, SpawnReason reason, BlockPos pos, Random random) {
        if (!AnimalEntity.isValidNaturalSpawn(type, world, reason, pos, random)) return false;
        var biome = world.getBiome(pos);
        if (!biome.matchesKey(SHIRE) && !biome.matchesKey(SHIRE_EDGE) && !biome.matchesKey(SHIRE_HILLS) && !inPonyLands(pos)) return false;
        int herd = world instanceof ChunkRegion region ? RavenEntity.countGenerated(type, region, pos, HERD_RANGE)
            : world.getEntitiesByType(type, new Box(pos).expand(HERD_RANGE), e -> true).size();
        return herd < HERD_CAP;
    }

    static boolean inPonyLands(BlockPos pos) {
        for (int[] land : LANDS) {
            double dx = pos.getX() - (land[0] + 0.5) * BLOCKS_PER_PIXEL, dz = pos.getZ() - (land[1] + 0.5) * BLOCKS_PER_PIXEL;
            double radius = land[2] * BLOCKS_PER_PIXEL;
            if (dx * dx + dz * dz < radius * radius) return true;
        }
        return false;
    }
}
