package net.sevenstars.middleearth.features.npcs.jobs;

import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.Optional;

public class NpcJobs {
    // [TRADES]
    public static final RegistryKey<NpcJob> FARMER = key("farmer");
    public static final RegistryKey<NpcJob> BAKER = key("baker");
    public static final RegistryKey<NpcJob> SMITH = key("smith");
    public static final RegistryKey<NpcJob> COOK = key("cook");
    public static final RegistryKey<NpcJob> POTTER = key("potter");
    // Doesn't fell trees or work a log pile. Logs it cuts go on the wood pile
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
        context.register(FARMER, trade(Items.IRON_HOE));
        // A peel, for the loaves
        context.register(BAKER, trade(Items.WOODEN_SHOVEL));
        context.register(SMITH, trade(SmithingItems.SMITHING_HAMMER));
        context.register(COOK, trade(Items.BOWL));
        context.register(POTTER, trade(Items.FLOWER_POT));
        context.register(WOODCUTTER, trade(Items.IRON_AXE));
        context.register(MINER, trade(Items.IRON_PICKAXE));
        context.register(BEEKEEPER, trade(Items.SHEARS));
        context.register(INNKEEPER, trade(FoodItemsME.MEAT_BOWL));
        context.register(STABLES_MASTER, NpcJob.trade(Routine.TIMID_DAY, new NpcJob.Work(FoodItemsME.SACK_OF_HORSEFEED, true)));
        context.register(LORD, NpcJob.duty());
        context.register(PRISONER, new NpcJob(NpcJob.Category.DUTY, Optional.of(Routine.DAY), NpcJob.UNARMED, Optional.empty()));
    }

    private static RegistryKey<NpcJob> key(String name) {
        return RegistryKey.of(DynamicRegistriesME.NPC_JOB, MiddleEarth.id(name));
    }

    private static NpcJob trade(Item tool) {
        return NpcJob.trade(Routine.TIMID_DAY, new NpcJob.Work(tool, false));
    }
}
