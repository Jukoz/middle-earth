package net.sevenstars.middleearth.features.deepcreatures;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.condition.InvertedLootCondition;
import net.minecraft.loot.condition.LocationCheckLootCondition;
import net.minecraft.loot.condition.LootCondition;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.function.SetCountLootFunction;
import net.minecraft.loot.function.SetDamageLootFunction;
import net.minecraft.loot.provider.number.ConstantLootNumberProvider;
import net.minecraft.loot.provider.number.UniformLootNumberProvider;
import net.minecraft.predicate.NumberRange;
import net.minecraft.predicate.entity.LocationPredicate;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

/**
 * Fishing below y -64 draws from the deep-lake pool instead of the usual one: blind cave fish 70%, the leavings of
 * the dead 25% (bones, coins, a candle, a chalice, a broken dwarven pick), and 5% treasure (raw gems; a mithril
 * nugget about one cast in two hundred).
 */
public class DeepFishing {
    private static final int DEEP = -64;

    static void register() {
        Identifier fishing = Identifier.ofVanilla("gameplay/fishing");
        LootTableEvents.MODIFY.register((key, tableBuilder, source, registries) -> {
            if (!fishing.equals(key.getValue()) || !source.isBuiltin()) return;
            LootCondition.Builder deep = LocationCheckLootCondition.builder(
                LocationPredicate.Builder.createY(NumberRange.DoubleRange.atMost(DEEP)));
            tableBuilder.modifyPools(pool -> pool.conditionally(InvertedLootCondition.builder(deep)));

            LootPool.Builder pool = LootPool.builder().rolls(ConstantLootNumberProvider.create(1)).conditionally(deep);
            pool.with(ItemEntry.builder(DeepCreatures.BLIND_CAVE_FISH_ITEM).weight(700));
            pool.with(ItemEntry.builder(Items.BONE).weight(80));
            pool.with(ItemEntry.builder(Items.BONE_MEAL).weight(50));
            pool.with(ItemEntry.builder(Items.CANDLE).weight(30));
            add(pool, "copper_coin", 40, 1, 3);
            add(pool, "silver_coin", 20, 1, 1);
            add(pool, "golden_chalice", 10, 1, 1);
            Item pick = item("khazad_steel_pickaxe");
            if (pick != Items.AIR) {
                pool.with(ItemEntry.builder(pick).weight(20)
                    .apply(SetDamageLootFunction.builder(UniformLootNumberProvider.create(0.05F, 0.3F))));
            }
            add(pool, "raw_opal", 15, 1, 1);
            add(pool, "raw_ruby", 15, 1, 1);
            add(pool, "raw_beryl", 15, 1, 1);
            add(pool, "mithril_nugget", 5, 1, 1);
            tableBuilder.pool(pool);
        });
    }

    private static Item item(String name) {
        return Registries.ITEM.get(MiddleEarth.id(name));
    }

    private static void add(LootPool.Builder pool, String name, int weight, int min, int max) {
        Item item = item(name);
        if (item == Items.AIR) return;
        var entry = ItemEntry.builder(item).weight(weight);
        if (max > min) entry.apply(SetCountLootFunction.builder(UniformLootNumberProvider.create(min, max)));
        pool.with(entry);
    }
}
