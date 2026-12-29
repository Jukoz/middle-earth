package net.sevenstars.middleearth.features.npcs.jobs;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.tag.TagKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.utils.BlockTagsME;

import java.util.Optional;

public class NpcJobs {
    // [TRADES]
    public static final RegistryKey<NpcJob> FARMER = key("farmer");
    public static final RegistryKey<NpcJob> BAKER = key("baker");
    public static final RegistryKey<NpcJob> SMITH = key("smith");
    public static final RegistryKey<NpcJob> COOK = key("cook");
    public static final RegistryKey<NpcJob> POTTER = key("potter");
    // Works a wood pile, not a stack of logs. With none near it goes for a tree
    public static final RegistryKey<NpcJob> WOODCUTTER = key("woodcutter");
    public static final RegistryKey<NpcJob> MINER = key("miner");
    public static final RegistryKey<NpcJob> BEEKEEPER = key("beekeeper");
    public static final RegistryKey<NpcJob> INNKEEPER = key("innkeeper");
    public static final RegistryKey<NpcJob> STABLES_MASTER = key("stables_master");

    // [WARRIORS]
    public static final RegistryKey<NpcJob> LORD = key("lord");
    // Nowhere to go but the bed, and nothing in its hands
    public static final RegistryKey<NpcJob> PRISONER = key("prisoner");

    public static void bootstrap(Registerable<NpcJob> context) {
        context.register(FARMER, trade(Items.IRON_HOE, BlockTagsME.FARMER_STATIONS));
        // A peel, for the loaves
        context.register(BAKER, trade(Items.WOODEN_SHOVEL, BlockTagsME.BAKER_STATIONS));
        context.register(SMITH, trade(SmithingItems.SMITHING_HAMMER, BlockTagsME.SMITH_STATIONS));
        context.register(COOK, trade(Items.BOWL, BlockTagsME.COOK_STATIONS));
        context.register(POTTER, trade(Items.FLOWER_POT, BlockTagsME.POTTER_STATIONS));
        context.register(WOODCUTTER, trade(Items.IRON_AXE, BlockTagsME.WOODCUTTER_STATIONS));
        context.register(MINER, trade(Items.IRON_PICKAXE, BlockTagsME.MINER_STATIONS));
        context.register(BEEKEEPER, trade(Items.SHEARS, BlockTagsME.BEEKEEPER_STATIONS));
        context.register(INNKEEPER, trade(FoodItemsME.MEAT_BOWL, BlockTagsME.INNKEEPER_STATIONS));
        context.register(STABLES_MASTER, NpcJob.trade(new NpcJob.Work(FoodItemsME.SACK_OF_HORSEFEED, BlockTagsME.STABLES_MASTER_STATIONS, true)));
        context.register(LORD, NpcJob.duty());
        context.register(PRISONER, new NpcJob(Optional.of(Routine.DAY), NpcJob.UNARMED, Optional.empty()));
    }

    private static RegistryKey<NpcJob> key(String name) {
        return RegistryKey.of(DynamicRegistriesME.NPC_JOB, MiddleEarth.id(name));
    }

    private static NpcJob trade(Item tool, TagKey<Block> station) {
        return NpcJob.trade(new NpcJob.Work(tool, station, false));
    }
}
