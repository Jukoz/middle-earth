package net.sevenstars.middleearth.features.wildlife;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.loot.condition.LocationCheckLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.entry.LootPoolEntry;
import net.minecraft.predicate.entity.LocationPredicate;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntryList;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

import java.util.List;

import static net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME.*;

/**
 * Fishing-only river and lake fish. Pike and perch take temperate rivers, lakes and marshes; carp take warm, slow water
 * as well as the northern lakes; sturgeon, always rare, keep to the great rivers, their estuaries and the inland seas.
 * None live in cursed water or the open ocean. They join the vanilla fish pool (cod 60, salmon 25, pufferfish 13,
 * tropical 2) only where the bobber lands in those biomes.
 */
public class EastFish {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);

    public static final Item PIKE = fish("pike", 2, 0.4F);
    public static final Item COOKED_PIKE = fish("cooked_pike", 5, 6.0F);
    public static final Item PERCH = fish("perch", 2, 0.4F);
    public static final Item COOKED_PERCH = fish("cooked_perch", 5, 6.0F);
    public static final Item CARP = fish("carp", 2, 0.4F);
    public static final Item COOKED_CARP = fish("cooked_carp", 5, 6.0F);
    public static final Item STURGEON = fish("sturgeon", 3, 0.6F);
    public static final Item COOKED_STURGEON = fish("cooked_sturgeon", 8, 12.8F);

    private static final List<RegistryKey<Biome>> TEMPERATE = List.of(LONG_LAKE, LONG_LAKE_SHORES, RIVER_RUNNING, GREAT_RIVER,
            ANDUIN_VALES, ANDUIN_VALES_FOREST, DARK_ANDUIN_VALES, DALE_RIVERSIDE, ANORIEN_RIVERSIDE, RIVER, COLD_RIVER, WOODLAND_RIVER,
            MARSH_RIVER, MIRKWOOD_RIVER, LAKE_EVENDIM, NEN_HITHOEL, NEN_HITHOEL_SHORES, LONG_MARSHES);
    private static final List<RegistryKey<Biome>> WARM = List.of(SOUTHERN_RIVER, MARSH_RIVER, LONG_MARSHES, ANORIEN_RIVERSIDE,
            ETHIR_ANDUIN, ETHIR_ANDUIN_RIVER_DELTA, NURN_RIVER, NURN_SEA, LONG_LAKE, LONG_LAKE_SHORES, RIVER_RUNNING, GREAT_RIVER,
            NEN_HITHOEL, SEA_OF_RHUN);
    private static final List<RegistryKey<Biome>> GREAT_WATERS = List.of(GREAT_RIVER, RIVER_RUNNING, ANDUIN_VALES, NEN_HITHOEL,
            ETHIR_ANDUIN, ETHIR_ANDUIN_RIVER_DELTA, NURN_SEA, SEA_OF_RHUN);
    private static final List<RegistryKey<Biome>> SEA = List.of(SEA_OF_RHUN, NURN_SEA);

    private static Item fish(String name, int nutrition, float saturation) {
        return FOOD.register(name, Item::new, new Item.Settings().food(new FoodComponent(nutrition, saturation, false)));
    }

    static void register() {
        Identifier fish = Identifier.ofVanilla("gameplay/fishing/fish");
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (!fish.equals(key.getValue()) || !source.isBuiltin()) return;
            RegistryEntryLookup<Biome> biomes = registries.getOrThrow(RegistryKeys.BIOME);
            RegistryEntryList<Biome> temperate = list(biomes, TEMPERATE), warm = list(biomes, WARM);
            RegistryEntryList<Biome> great = list(biomes, GREAT_WATERS), sea = list(biomes, SEA);
            tableBuilder.modifyPools(pool -> {
                pool.with(in(temperate, PIKE, 25)).with(in(temperate, PERCH, 30)).with(in(warm, CARP, 20));
                pool.with(in(great, STURGEON, 6)).with(in(sea, PIKE, 15));
            });
        });
    }

    private static RegistryEntryList<Biome> list(RegistryEntryLookup<Biome> biomes, List<RegistryKey<Biome>> keys) {
        return RegistryEntryList.of(keys.stream().map(biomes::getOrThrow).toList());
    }

    private static LootPoolEntry.Builder<?> in(RegistryEntryList<Biome> biomes, Item item, int weight) {
        return ItemEntry.builder(item).weight(weight)
                .conditionally(LocationCheckLootCondition.builder(LocationPredicate.Builder.create().biome(biomes)));
    }
}
