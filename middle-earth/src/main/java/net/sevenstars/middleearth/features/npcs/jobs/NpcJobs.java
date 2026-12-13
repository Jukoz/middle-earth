package net.sevenstars.middleearth.features.npcs.jobs;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registerable;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.npcs.classes.NpcRoutines;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.StationKind;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;


public class NpcJobs {
    // [HERDERS]
    public static final RegistryKey<NpcJob> SWINEHERD = key("swineherd");
    public static final RegistryKey<NpcJob> HERDSMAN = key("herdsman");
    public static final RegistryKey<NpcJob> DROVER = key("drover");

    // [TRADES]
    public static final RegistryKey<NpcJob> FARMER = key("farmer");
    public static final RegistryKey<NpcJob> BAKER = key("baker");
    public static final RegistryKey<NpcJob> SMITH = key("smith");
    public static final RegistryKey<NpcJob> COOK = key("cook");
    public static final RegistryKey<NpcJob> POTTER = key("potter");
    // Doesn't fell trees or work a log pile. Logs it cuts go on the wood pile
    public static final RegistryKey<NpcJob> WOODCUTTER = key("woodcutter");
    public static final RegistryKey<NpcJob> FISHER = key("fisher");
    // Doesn't run from a fight
    public static final RegistryKey<NpcJob> HUNTER = key("hunter");
    public static final RegistryKey<NpcJob> MINER = key("miner");
    // Orcs and goblins in a place with no trade for them. They work shifts, like the guard
    public static final RegistryKey<NpcJob> LABOURER = key("labourer");
    // Only gives the name. Its party does the travelling
    public static final RegistryKey<NpcJob> TRAVELLER = key("traveller");
    public static final RegistryKey<NpcJob> BEEKEEPER = key("beekeeper");
    public static final RegistryKey<NpcJob> INNKEEPER = key("innkeeper");
    public static final RegistryKey<NpcJob> STABLES_MASTER = key("stables_master");

    // [WARRIORS]
    public static final RegistryKey<NpcJob> LORD = key("lord");
    public static final RegistryKey<NpcJob> GATE_GUARD = key("gate_guard");
    public static final RegistryKey<NpcJob> PATROL = key("patrol");
    // Nowhere to go but the bed, and nothing in its hands
    public static final RegistryKey<NpcJob> PRISONER = key("prisoner");

    public static void bootstrap(Registerable<NpcJob> context) {
        context.register(SWINEHERD, NpcJob.trade(NpcRoutines.TIMID_DAY));
        context.register(HERDSMAN, NpcJob.trade(NpcRoutines.TIMID_DAY));
        context.register(DROVER, NpcJob.trade(NpcRoutines.TIMID_DAY));
        context.register(FARMER, tradeAt(StationKind.FIELD)
                .gear(holding(Items.IRON_HOE)));
        context.register(BAKER, tradeAt(StationKind.OVEN));
        context.register(SMITH, tradeAt(StationKind.FORGE, StationKind.GRINDSTONE)
                .gear(holding(SmithingItems.SMITHING_HAMMER)));
        context.register(COOK, tradeAt(StationKind.HEARTH, StationKind.OVEN));
        context.register(POTTER, tradeAt(StationKind.HEARTH));
        context.register(WOODCUTTER, tradeAt(StationKind.WOOD_PILE)
                .gear(holding(Items.IRON_AXE)));
        context.register(FISHER, NpcJob.trade(NpcRoutines.TIMID_DAY)
                .gear(holding(Items.FISHING_ROD)));
        context.register(HUNTER, NpcJob.trade(NpcRoutines.DAY)
                .gear(Gear.builder()
                    .add(EquipmentSlot.MAINHAND, Gear.pool().add(Items.BOW).add(Items.CROSSBOW))
                    .add(EquipmentSlot.OFFHAND, WeaponItemsME.IRON_DAGGER)
                    .none(EquipmentSlot.HEAD)
                    .none(EquipmentSlot.CHEST)
                    .none(EquipmentSlot.LEGS)
                    .none(EquipmentSlot.FEET)));
        context.register(MINER, NpcJob.trade(NpcRoutines.TIMID_DAY)
                .gear(holding(Items.IRON_PICKAXE)));
        context.register(LABOURER, NpcJob.trade(NpcRoutines.SHIFTS, StationKind.FORGE, StationKind.HEARTH, StationKind.WOOD_PILE)
                .gear(holding(Items.STONE_PICKAXE)));
        context.register(TRAVELLER, NpcJob.trade());
        context.register(BEEKEEPER, tradeAt(StationKind.HIVE));
        context.register(INNKEEPER, tradeAt(StationKind.HEARTH, StationKind.OVEN));
        context.register(STABLES_MASTER, tradeAt(StationKind.STALL));
        context.register(LORD, NpcJob.duty());
        context.register(GATE_GUARD, NpcJob.duty(NpcRoutines.SHIFTS));
        context.register(PATROL, NpcJob.duty(NpcRoutines.SHIFTS));
        context.register(PRISONER, NpcJob.duty(NpcRoutines.CONFINED)
                .gear(Gear.builder().none(EquipmentSlot.MAINHAND).none(EquipmentSlot.OFFHAND)));
    }

    private static RegistryKey<NpcJob> key(String name) {
        return RegistryKey.of(DynamicRegistriesME.NPC_JOB, MiddleEarth.id(name));
    }

    private static NpcJob tradeAt(StationKind... stations) {
        return NpcJob.trade(NpcRoutines.TIMID_DAY, stations);
    }

    private static Gear.Builder holding(Item tool) {
        return Gear.builder().add(EquipmentSlot.MAINHAND, tool);
    }
}
