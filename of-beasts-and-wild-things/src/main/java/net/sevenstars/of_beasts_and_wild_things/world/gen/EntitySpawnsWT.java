package net.sevenstars.of_beasts_and_wild_things.world.gen;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.Block;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.WorldAccess;
import net.sevenstars.of_beasts_and_wild_things.OfBeastsAndWildThings;
import net.sevenstars.of_beasts_and_wild_things.entity.EntitiesWT;
import net.sevenstars.of_beasts_and_wild_things.entity.swan.SwanEntity;
import net.sevenstars.of_beasts_and_wild_things.utils.BiomeTagsWT;

public class EntitySpawnsWT {
    private static final TagKey<Block> CAVE_ANIMALS_SPAWNABLE_ON = TagKey.of(RegistryKeys.BLOCK, OfBeastsAndWildThings.id("cave_animals_spawnable_on"));

    public static void addSpawns() {
        // Snail
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTagsWT.SNAIL_SPAWNS),
                SpawnGroup.CREATURE,
                EntitiesWT.SNAIL,
                40, 2, 5);
        SpawnRestriction.register(EntitiesWT.SNAIL, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, (type, world, reason, pos, random) ->
                        AnimalEntity.isValidNaturalSpawn(type, world, reason, pos, random) || canSpawnInDarkCave(world, pos, random));

        // Pheasant
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTagsWT.PHEASANT_SPAWNS),
                SpawnGroup.CREATURE,
                EntitiesWT.PHEASANT,
                50, 1, 3);
        SpawnRestriction.register(EntitiesWT.PHEASANT, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, AnimalEntity::isValidNaturalSpawn);

        // DEER
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTagsWT.DEER_SPAWNS),
                SpawnGroup.CREATURE,
                EntitiesWT.DEER,
                50, 2, 6);
        SpawnRestriction.register(EntitiesWT.DEER, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, AnimalEntity::isValidNaturalSpawn);

        // Swan
        SpawnRestriction.register(EntitiesWT.SWAN, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, SwanEntity::canSpawn);
    }

    // Snails and frogs need light everywhere else
    public static boolean isDarkCaveFloor(WorldAccess world, BlockPos pos) {
        return world.getBlockState(pos.down()).isIn(CAVE_ANIMALS_SPAWNABLE_ON) && world.getBiome(pos).isIn(BiomeTagsWT.DARK_CAVE_ANIMAL_SPAWNS);
    }

    // 1 in 10, or they fill the animal limit and few animals spawn on the surface
    public static boolean canSpawnInDarkCave(WorldAccess world, BlockPos pos, Random random) {
        return isDarkCaveFloor(world, pos) && random.nextInt(10) == 0;
    }
}
