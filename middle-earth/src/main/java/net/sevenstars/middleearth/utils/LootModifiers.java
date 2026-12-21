package net.sevenstars.middleearth.utils;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.CookingItems;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.LootTable;
import net.minecraft.loot.condition.RandomChanceLootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public class LootModifiers {

    private static final Identifier HORSE_LOOT_TABLE_IDENTIFIER = Identifier.of("minecraft", "entities/horse");
    private static final Identifier GOAT_LOOT_TABLE_IDENTIFIER = Identifier.of("minecraft", "entities/goat");

    public static final Identifier FISHING_LOOT_TABLE_IDENTIFIER = Identifier.of(MiddleEarth.MOD_ID, "gameplay/fishing");
    public static final RegistryKey<LootTable> FISHING_LOOT_TABLE =
            RegistryKey.of(RegistryKeys.LOOT_TABLE, FISHING_LOOT_TABLE_IDENTIFIER);

    // spit-sized roasts: a chance at one beside the animal's usual meat
    private static final java.util.Map<Identifier, java.util.function.Supplier<net.minecraft.item.Item>> ROASTS = java.util.Map.of(
            Identifier.ofVanilla("entities/pig"), () -> CookingItems.WHOLE_PIG,
            Identifier.ofVanilla("entities/cow"), () -> CookingItems.BEEF_HAUNCH,
            Identifier.ofVanilla("entities/mooshroom"), () -> CookingItems.BEEF_HAUNCH,
            Identifier.ofVanilla("entities/sheep"), () -> CookingItems.MUTTON_LEG,
            HORSE_LOOT_TABLE_IDENTIFIER, () -> CookingItems.HORSE_HAUNCH,
            Identifier.of("wild-things", "entities/deer"), () -> CookingItems.VENISON_HAUNCH);
    private static final float ROAST_CHANCE = 0.25F;

    public static void modifyLootTables(){
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            var roast = ROASTS.get(key.getValue());
            if (roast != null && source.isBuiltin()) {
                tableBuilder.pool(LootPool.builder()
                        .rolls(ConstantLootNumberProvider.create(1))
                        .conditionally(RandomChanceLootCondition.builder(ROAST_CHANCE))
                        .with(ItemEntry.builder(roast.get())));
            }
            if(HORSE_LOOT_TABLE_IDENTIFIER.equals(key.getValue()) && source.isBuiltin()) {
                LootPool.Builder pool = LootPool.builder()
                        .rolls(ConstantLootNumberProvider.create(1))
                        .conditionally(RandomChanceLootCondition.builder(1f))
                        .with(ItemEntry.builder(FoodItemsME.RAW_HORSE))
                        .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 2.0f)).build());
                tableBuilder.pool(pool);
            }

            if(GOAT_LOOT_TABLE_IDENTIFIER.equals(key.getValue()) && source.isBuiltin()) {
                LootPool.Builder pool = LootPool.builder()
                        .rolls(ConstantLootNumberProvider.create(1))
                        .conditionally(RandomChanceLootCondition.builder(1f))
                        .with(ItemEntry.builder(ResourceItemsME.FUR))
                        .apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(1.0f, 2.0f)).build());
                tableBuilder.pool(pool);
            }
        });
    }
}
