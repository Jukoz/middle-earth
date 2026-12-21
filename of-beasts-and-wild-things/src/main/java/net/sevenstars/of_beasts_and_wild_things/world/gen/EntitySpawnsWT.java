package net.sevenstars.of_beasts_and_wild_things.world.gen;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.entity.SpawnLocationTypes;
import net.minecraft.entity.SpawnRestriction;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.world.Heightmap;
import net.sevenstars.of_beasts_and_wild_things.entity.EntitiesWT;
import net.sevenstars.of_beasts_and_wild_things.entity.waterfowl.WaterfowlEntity;
import net.sevenstars.of_beasts_and_wild_things.utils.BiomeTagsWT;

public class EntitySpawnsWT {
    public static void addSpawns() {
        // Snail
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTagsWT.SNAIL_SPAWNS),
                SpawnGroup.CREATURE,
                EntitiesWT.SNAIL,
                40, 2, 5);
        SpawnRestriction.register(EntitiesWT.SNAIL, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, AnimalEntity::isValidNaturalSpawn);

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

        // Ducks and geese: wild on rivers, lakes and marshes, white farm birds where farm_fowl_spawns says
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTagsWT.DUCK_SPAWNS), SpawnGroup.CREATURE, EntitiesWT.DUCK, 8, 2, 4);
        BiomeModifications.addSpawn(BiomeSelectors.tag(BiomeTagsWT.GOOSE_SPAWNS), SpawnGroup.CREATURE, EntitiesWT.GOOSE, 5, 2, 4);
        SpawnRestriction.register(EntitiesWT.DUCK, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, WaterfowlEntity::canSpawn);
        SpawnRestriction.register(EntitiesWT.GOOSE, SpawnLocationTypes.ON_GROUND,
                Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, WaterfowlEntity::canSpawn);
    }
}
