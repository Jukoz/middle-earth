package net.sevenstars.middleearth.features.npcs.jobs;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.features.npcs.classes.data.StationKind;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;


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
        context.register(FARMER, tradeAt(StationKind.FIELD)
                .tool(Items.IRON_HOE));
        context.register(BAKER, tradeAt(StationKind.OVEN)
                // A peel, for the loaves
                .tool(Items.WOODEN_SHOVEL));
        context.register(SMITH, tradeAt(StationKind.FORGE, StationKind.GRINDSTONE)
                .tool(SmithingItems.SMITHING_HAMMER));
        context.register(COOK, tradeAt(StationKind.HEARTH, StationKind.OVEN)
                .tool(Items.BOWL));
        context.register(POTTER, tradeAt(StationKind.HEARTH)
                .tool(Items.FLOWER_POT));
        context.register(WOODCUTTER, tradeAt(StationKind.WOOD_PILE)
                .tool(Items.IRON_AXE));
        context.register(MINER, tradeAt(StationKind.ROCK)
                .tool(Items.IRON_PICKAXE));
        context.register(BEEKEEPER, tradeAt(StationKind.HIVE)
                .tool(Items.SHEARS));
        context.register(INNKEEPER, tradeAt(StationKind.HEARTH, StationKind.OVEN)
                .tool(FoodItemsME.MEAT_BOWL));
        context.register(STABLES_MASTER, tradeAt(StationKind.STALL)
                .tool(FoodItemsME.SACK_OF_HORSEFEED));
        context.register(LORD, NpcJob.duty());
        context.register(PRISONER, NpcJob.duty(Routine.DAY)
                .gear(Gear.builder().none(EquipmentSlot.MAINHAND).none(EquipmentSlot.OFFHAND)));
    }

    private static RegistryKey<NpcJob> key(String name) {
        return RegistryKey.of(DynamicRegistriesME.NPC_JOB, MiddleEarth.id(name));
    }

    private static NpcJob tradeAt(StationKind... stations) {
        return NpcJob.trade(Routine.TIMID_DAY, stations);
    }
}
