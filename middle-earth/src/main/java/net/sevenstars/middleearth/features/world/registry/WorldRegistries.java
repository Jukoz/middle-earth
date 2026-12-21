package net.sevenstars.middleearth.features.world.registry;

import net.fabricmc.fabric.api.event.registry.DynamicRegistries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.world.economy.FactionTrade;
import net.sevenstars.middleearth.features.world.economy.ItemValueList;
import net.sevenstars.middleearth.features.world.names.NameFilterList;
import net.sevenstars.middleearth.features.world.settlement.JobOutput;
import net.sevenstars.middleearth.features.world.settlement.SettlementRules;
import net.sevenstars.middleearth.features.world.settlement.SettlementType;

/** World Update datapack registries. Only regions are synced to clients. */
public final class WorldRegistries {
    public static final RegistryKey<Registry<Region>> REGION = RegistryKey.ofRegistry(MiddleEarth.id("region"));
    public static final RegistryKey<Registry<RegionNeighbours>> NEIGHBOURS = RegistryKey.ofRegistry(MiddleEarth.id("region_neighbours"));
    public static final RegistryKey<Registry<SettlementType>> SETTLEMENT_TYPE = RegistryKey.ofRegistry(MiddleEarth.id("settlement_type"));
    public static final RegistryKey<Registry<SettlementRules>> SETTLEMENT_RULES = RegistryKey.ofRegistry(MiddleEarth.id("settlement_rules"));
    public static final RegistryKey<Registry<JobOutput>> JOB_OUTPUT = RegistryKey.ofRegistry(MiddleEarth.id("job_output"));
    public static final RegistryKey<Registry<ItemValueList>> ITEM_VALUE = RegistryKey.ofRegistry(MiddleEarth.id("item_value"));
    public static final RegistryKey<Registry<FactionTrade>> FACTION_TRADE = RegistryKey.ofRegistry(MiddleEarth.id("faction_trade"));
    public static final RegistryKey<Registry<NameFilterList>> NAME_FILTER = RegistryKey.ofRegistry(MiddleEarth.id("name_filter"));
    public static final RegistryKey<Registry<WorldData.Deed>> DEED = RegistryKey.ofRegistry(MiddleEarth.id("deed"));
    public static final RegistryKey<Registry<WorldData.Quest>> QUEST = RegistryKey.ofRegistry(MiddleEarth.id("quest"));
    public static final RegistryKey<Registry<WorldData.Dialogue>> DIALOGUE = RegistryKey.ofRegistry(MiddleEarth.id("dialogue"));
    public static final RegistryKey<Registry<WorldData.Encounter>> ENCOUNTER = RegistryKey.ofRegistry(MiddleEarth.id("encounter"));

    private WorldRegistries() {}

    public static void register() {
        DynamicRegistries.registerSynced(REGION, Region.CODEC);
        DynamicRegistries.register(NEIGHBOURS, RegionNeighbours.CODEC);
        DynamicRegistries.register(SETTLEMENT_TYPE, SettlementType.CODEC);
        DynamicRegistries.register(SETTLEMENT_RULES, SettlementRules.CODEC);
        DynamicRegistries.register(JOB_OUTPUT, JobOutput.CODEC);
        DynamicRegistries.register(ITEM_VALUE, ItemValueList.CODEC);
        DynamicRegistries.register(FACTION_TRADE, FactionTrade.CODEC);
        DynamicRegistries.register(NAME_FILTER, NameFilterList.CODEC);
        DynamicRegistries.register(DEED, WorldData.Deed.CODEC);
        DynamicRegistries.register(QUEST, WorldData.Quest.CODEC);
        DynamicRegistries.register(DIALOGUE, WorldData.Dialogue.CODEC);
        DynamicRegistries.register(ENCOUNTER, WorldData.Encounter.CODEC);
    }
}
