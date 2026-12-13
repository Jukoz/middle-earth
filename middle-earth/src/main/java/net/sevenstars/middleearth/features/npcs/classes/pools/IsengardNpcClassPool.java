package net.sevenstars.middleearth.features.npcs.classes.pools;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcRoutines;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.GearLook;
import net.sevenstars.middleearth.features.npcs.classes.data.GearPool;
import net.sevenstars.middleearth.item.DecorativeItemsME;
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;

import java.util.List;

import static net.sevenstars.middleearth.features.npcs.classes.data.GearLook.*;

public class IsengardNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.ISENGARD);

    private static final int DARK = 0x302b28;
    private static final int DARK_BROWN = 0x655147;
    private static final List<Integer> ALL_COLORS = List.of(DARK, DARK_BROWN);

    private static final List<GearLook> CAPES = List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_SHOULDERS, ALL_COLORS));

    private static final GearPool URUK_CHEST = Gear.pool()
        .add(EquipmentItemsME.URUK_HAI_LEATHER_CHESTPLATE)
        .addEach(EquipmentItemsME.URUK_HAI_LEATHER_CHESTPLATE, CAPES)
        .addEach(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, CAPES, colors(ALL_COLORS));

    private static final GearPool LEGS = Gear.pool()
        .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COAT, colors(ALL_COLORS))
        .add(EquipmentItemsME.RUSTED_ORCISH_REINFORCED_LEATHER_SKIRT, colors(ALL_COLORS))
        .add(EquipmentItemsME.RUSTED_ORCISH_REINFORCED_STRIP_LEATHER_SKIRT, colors(ALL_COLORS));

    private static final GearPool VETERAN_MAINHAND = Gear.pool()
        .add(WeaponItemsME.URUK_HAI_AXE, 3)
        .add(WeaponItemsME.URUK_HAI_FALCHION, 3)
        .add(WeaponItemsME.URUK_HAI_WARBLADE)
        .add(WeaponItemsME.URUK_HAI_SPEAR);

    public static final RegistryKey<NpcClass> SNAGA = POOL.define("snaga", NpcClass.builder(RaceRegistry.SNAGA, TexturePresetsRegistry.ISENGARD_ORC)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(4)
                    .add(EquipmentItemsME.URUK_HAI_LEATHER_SCOUT_CAP, 3, colors(ALL_COLORS))
                    .add(EquipmentItemsME.LEATHER_SKULLCAP, colors(ALL_COLORS))
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF, 2))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_LEATHER_STRAP, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_STRAP, CAPES, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_CAPE))
                .add(EquipmentSlot.LEGS, Gear.pool().addOrcLegs(ALL_COLORS))
                .add(EquipmentSlot.FEET, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_SANDALS, colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_BRACED_SANDALS, colors(ALL_COLORS)))
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(Items.WOODEN_SPEAR, 6)
                    .add(WeaponItemsME.CRUDE_SPEAR, 2)
                    .add(WeaponItemsME.CRUDE_DAGGER, 2)
                    .add(WeaponItemsME.ORC_KNIFE, 2)
                    .add(WeaponItemsME.CRUDE_FALCHION))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.MORDOR_WOODEN_SHIELD)
                    .none(3)))
            .experience(NpcClass.CIVILIAN_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> WARRIOR = POOL.define("warrior", NpcClass.builder(RaceRegistry.ORC, TexturePresetsRegistry.ISENGARD_ORC)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.URUK_HAI_LEATHER_SCOUT_CAP, 4, colors(ALL_COLORS))
                    .add(EquipmentItemsME.URUK_HAI_LIGHT_HELMET, 2)
                    .add(EquipmentItemsME.RUSTED_MORDOR_KETTLE_HAT, 2)
                    .add(EquipmentItemsME.ORCISH_BRACED_HELMET)
                    .add(EquipmentItemsME.ORCISH_HELMET)
                    .add(EquipmentItemsME.ORCISH_SALLET))
                .add(EquipmentSlot.CHEST, URUK_CHEST)
                .add(EquipmentSlot.LEGS, LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.URUK_HAI_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.ISENGARD_ORC_CLEAVER, 2)
                    .add(WeaponItemsME.ISENGARD_ORC_AXE, 2)
                    .add(WeaponItemsME.ISENGARD_ORC_SPEAR, 4)
                    .add(WeaponItemsME.CRUDE_SPEAR, 6)
                    .add(ToolItemsME.CRUDE_AXE, 3)
                    .add(WeaponItemsME.CRUDE_DAGGER, 2)
                    .add(WeaponItemsME.ORC_KNIFE, 2)
                    .add(ToolItemsME.CRUDE_PICKAXE)
                    .add(ToolItemsME.CRUDE_HOE)
                    .add(ToolItemsME.CRUDE_SHOVEL)
                    .add(WeaponItemsME.CRUDE_FALCHION))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.MORDOR_WOODEN_SHIELD)
                    .add(WeaponItemsME.GUNDABAD_WOODEN_SHIELD)
                    .add(WeaponItemsME.ROUND_SHIELD)
                    .none(3)))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> URUK_HAI_SOLDIER = POOL.define("soldier", NpcClass.builder(RaceRegistry.URUK, TexturePresetsRegistry.ISENGARD_URUK_HAI)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.URUK_HAI_PLATE_HELMET, 5)
                    .add(EquipmentItemsME.URUK_HAI_LEATHER_SCOUT_CAP, 4, colors(ALL_COLORS))
                    .add(EquipmentItemsME.URUK_HAI_LIGHT_HELMET, 2)
                    .add(EquipmentItemsME.URUK_HAI_REINFORCED_HELMET)
                    .add(EquipmentItemsME.URUK_HAI_SAPPER_HELMET)
                    .add(EquipmentItemsME.URUK_HAI_SOLDIER_HELMET))
                .add(EquipmentSlot.CHEST, URUK_CHEST)
                .add(EquipmentSlot.LEGS, LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.URUK_HAI_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.ISENGARD_ORC_WARBLADE)
                    .add(WeaponItemsME.ISENGARD_ORC_CLEAVER)
                    .add(WeaponItemsME.ISENGARD_ORC_AXE)
                    .add(WeaponItemsME.ISENGARD_ORC_SPEAR))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.URUK_HAI_SHIELD)
                    .add(WeaponItemsME.URUK_HAI_S_RUNE_SHIELD)
                    .add(WeaponItemsME.URUK_HAI_WHITE_HAND_SHIELD)
                    .add(WeaponItemsME.URUK_HAI_WHITE_PALMPRINT_SHIELD)
                    .none(3)))
            .experience(NpcClass.SOLDIER_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> URUK_HAI_SCOUT = POOL.define("scout", NpcClass.builder(RaceRegistry.URUK, TexturePresetsRegistry.ISENGARD_URUK_HAI)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.URUK_HAI_LEATHER_SCOUT_CAP, 4, colors(ALL_COLORS))
                    .add(EquipmentItemsME.URUK_HAI_REINFORCED_HELMET)
                    .add(EquipmentItemsME.URUK_HAI_SOLDIER_HELMET)
                    .add(EquipmentItemsME.URUK_HAI_LIGHT_HELMET)
                    .add(EquipmentItemsME.URUK_HAI_PAINTED_REINFORCED_HELMET)
                    .add(EquipmentItemsME.URUK_HAI_PAINTED_LIGHT_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.URUK_HAI_LEATHER_HAUBERK)
                    .add(EquipmentItemsME.URUK_HAI_LEATHER_CHESTPLATE))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.URUK_HAI_MAIL_SKIRT)
                    .add(EquipmentItemsME.URUK_HAI_MAIL_COAT))
                .add(EquipmentSlot.FEET, EquipmentItemsME.URUK_HAI_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.URUK_HAI_CROSSBOW, 3)
                    .add(WeaponItemsME.URUK_HAI_BOW, 2)
                    .add(WeaponItemsME.URUK_HAI_FALCHION)
                    .add(WeaponItemsME.URUK_HAI_SPEAR, 2)))
            .experience(NpcClass.SOLDIER_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> URUK_HAI_VETERAN = POOL.define("veteran", NpcClass.builder(RaceRegistry.URUK, TexturePresetsRegistry.ISENGARD_URUK_HAI)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.URUK_HAI_PAINTED_PLATE_HELMET, 5)
                    .add(EquipmentItemsME.URUK_HAI_PAINTED_SAPPER_HELMET)
                    .add(EquipmentItemsME.URUK_HAI_PAINTED_SOLDIER_HELMET)
                    .add(EquipmentItemsME.URUK_HAI_COMMANDER_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.URUK_HAI_PLATE_CHESTPLATE)
                    .add(EquipmentItemsME.URUK_HAI_CUIRASS))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.URUK_HAI_MAIL_SKIRT)
                    .add(EquipmentItemsME.MAIL_SKIRT))
                .add(EquipmentSlot.FEET, EquipmentItemsME.URUK_HAI_PLATE_BOOTS)
                .add(EquipmentSlot.MAINHAND, VETERAN_MAINHAND)
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.URUK_HAI_HEATER_SHIELD, 3)
                    .add(WeaponItemsME.URUK_HAI_S_RUNE_SHIELD)
                    .add(WeaponItemsME.URUK_HAI_WHITE_HAND_SHIELD)
                    .add(WeaponItemsME.URUK_HAI_WHITE_PALMPRINT_SHIELD)))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> URUK_HAI_BERSERKER = POOL.define("berserker", NpcClass.builder(RaceRegistry.URUK, TexturePresetsRegistry.ISENGARD_URUK_HAI)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.URUK_HAI_PAINTED_BERSERKER_HELMET)
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_STRIP_LEATHER_SKIRT, colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_LEATHER_SKIRT, colors(ALL_COLORS)))
                .add(EquipmentSlot.FEET, EquipmentItemsME.URUK_HAI_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.URUK_HAI_FALCHION, 3)
                    .add(WeaponItemsME.URUK_HAI_SPEAR, 2)
                    .add(WeaponItemsME.URUK_HAI_WARBLADE)
                    .add(WeaponItemsME.URUK_HAI_AXE))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(DecorativeItemsME.TORCH_OF_ORTHANC)
                    .none()))
            .experience(NpcClass.VETERAN_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> URUK_HAI_LEADER = POOL.define("leader", NpcClass.builder(RaceRegistry.URUK, TexturePresetsRegistry.ISENGARD_URUK_HAI)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.URUK_HAI_PAINTED_COMMANDER_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.URUK_HAI_PLATE_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.URUK_HAI_MAIL_SKIRT)
                .add(EquipmentSlot.FEET, EquipmentItemsME.URUK_HAI_PLATE_BOOTS)
                .add(EquipmentSlot.MAINHAND, VETERAN_MAINHAND)
                .add(EquipmentSlot.OFFHAND, WeaponItemsME.URUK_HAI_HEATER_SHIELD))
            .experience(NpcClass.LEADER_XP)
            .routine(NpcRoutines.DAY));

    public static final RegistryKey<NpcClass> ORTHANC_GUARD = POOL.define("orthanc_guard", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.ISENGARD_HUMAN)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.ORTHANC_GUARD_HELMET)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ORTHANC_GUARD_CHESTPLATE, 2))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.ORTHANC_GUARD_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.ORTHANC_GUARD_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.URUK_HAI_SPEAR))
            .experience(NpcClass.VETERAN_XP)
            .routine(NpcRoutines.SHIFTS));
}
