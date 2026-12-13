package net.sevenstars.middleearth.datageneration.providers;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.SimpleFabricLootTableProvider;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.condition.LocationCheckLootCondition;
import net.minecraft.loot.context.LootContextTypes;
import net.minecraft.loot.entry.AlternativeEntry;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.entry.LootTableEntry;
import net.minecraft.predicate.entity.LocationPredicate;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.datageneration.content.loot_tables.ForageDrops;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

public class ForageLootTableProvider extends SimpleFabricLootTableProvider {
    // Picks by the biome foraged in
    public static final RegistryKey<LootTable> FORAGE = RegistryKey.of(RegistryKeys.LOOT_TABLE, MiddleEarth.id("forage"));

    private final CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup;

    public ForageLootTableProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup) {
        // Gift: the forager and where it stands
        super(output, registryLookup, LootContextTypes.GIFT);
        this.registryLookup = registryLookup;
    }

    @Override
    public void accept(BiConsumer<RegistryKey<LootTable>, LootTable.Builder> exporter) {
        RegistryWrapper.Impl<Biome> biomes = registryLookup.join().getOrThrow(RegistryKeys.BIOME);
        AlternativeEntry.Builder byBiome = AlternativeEntry.builder();
        for(ForageDrops.Row row : ForageDrops.ROWS) {
            RegistryKey<LootTable> table = RegistryKey.of(RegistryKeys.LOOT_TABLE, MiddleEarth.id("forage/" + row.name()));
            exporter.accept(table, LootTable.builder().pool(items(row)));
            byBiome.alternatively(LootTableEntry.builder(table)
                    .conditionally(LocationCheckLootCondition.builder(LocationPredicate.Builder.create().biome(biomes.getOrThrow(row.tag())))));
        }
        exporter.accept(FORAGE, LootTable.builder().pool(LootPool.builder().with(byBiome)));
    }

    private static LootPool.Builder items(ForageDrops.Row row) {
        Map<Item, Integer> weights = new LinkedHashMap<>();
        for(ItemConvertible item : row.items()) {
            // A block with no item form
            if(item.asItem() == Items.AIR)
                throw new IllegalStateException("Nothing to carry home from " + item + " in forage row " + row.name());
            weights.merge(item.asItem(), 1, Integer::sum);
        }
        LootPool.Builder pool = LootPool.builder();
        weights.forEach((item, weight) -> pool.with(ItemEntry.builder(item).weight(weight)));
        return pool;
    }
}
