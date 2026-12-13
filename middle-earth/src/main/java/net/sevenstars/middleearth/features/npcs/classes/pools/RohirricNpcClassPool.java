package net.sevenstars.middleearth.features.npcs.classes.pools;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcRoutines;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.GearPool;
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;

import static net.sevenstars.middleearth.features.npcs.classes.data.GearLook.*;

public class RohirricNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.ROHAN);

    private static final int LIGHT_GREEN = 0x516c42;
    private static final int DARK_GREEN = 0x2d4122;
    private static final int LIGHT_RED = 0x7f4442;
    private static final int DARK_RED = 0x56302d;
    private static final int LIGHT_BEIGE = 0xa39269;
    private static final int DARK_BEIGE = 0x827052;
    private static final int LIGHT_BROWN = 0x69594d;
    private static final int DARK_BROWN = 0x44382f;

    private static final GearPool FEET = Gear.pool()
        .add(EquipmentItemsME.STURDY_BOOTS)
        .add(EquipmentItemsME.TRAVELLING_BOOTS)
        .add(EquipmentItemsME.HIGH_CUT_BOOTS);

    public static final RegistryKey<NpcClass> PEASANT = POOL.define("peasant", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.ROHAN_PEASANT)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.STRAW_HAT)
                    .add(EquipmentItemsME.BYCOCKET)
                    .none(5))
                .add(EquipmentSlot.FEET, EquipmentItemsME.WORK_SHOES)
                .none(EquipmentSlot.MAINHAND))
            .experience(NpcClass.CIVILIAN_XP)
            .routine(NpcRoutines.TIMID_DAY));

    public static final RegistryKey<NpcClass> MILITIA = POOL.define("militia", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.ROHAN_PEASANT)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_HELMET, 6)
                    .add(EquipmentItemsME.LEATHER_SKULLCAP, 4)
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_LEATHER_HELMET, 3)
                    .add(EquipmentItemsME.ROHIRRIC_ORNAMENTED_LEATHER_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ARMING_COAT, 4, cape(BackAttachmentsME.ROHIRRIC_CAPE), color(LIGHT_GREEN))
                    .add(EquipmentItemsME.ARMING_COAT, 4, cape(BackAttachmentsME.ROHIRRIC_CAPE), color(DARK_GREEN))
                    .add(EquipmentItemsME.ARMING_COAT, 4, cape(BackAttachmentsME.ROHIRRIC_CAPE), color(LIGHT_BROWN))
                    .add(EquipmentItemsME.ARMING_COAT, 4, cape(BackAttachmentsME.ROHIRRIC_CAPE), color(DARK_BROWN))
                    .add(EquipmentItemsME.ARMING_COAT, 2, cape(BackAttachmentsME.ROHIRRIC_CAPE), color(LIGHT_BEIGE))
                    .add(EquipmentItemsME.ARMING_COAT, 2, cape(BackAttachmentsME.ROHIRRIC_CAPE), color(DARK_BEIGE))
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_COAT, color(LIGHT_GREEN))
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_COAT, color(DARK_GREEN))
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_COAT, color(LIGHT_BEIGE))
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_COAT, color(DARK_BEIGE))
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_COAT, color(LIGHT_BROWN))
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_COAT, color(DARK_BROWN)))
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.BRONZE_SPEAR, 4)
                    .add(WeaponItemsME.BRONZE_SWORD, 3)
                    .add(ToolItemsME.BRONZE_AXE, 3)
                    .add(Items.IRON_SPEAR, 2)
                    .add(Items.IRON_SWORD)
                    .add(Items.IRON_AXE))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.KITE_SHIELD)
                    .add(WeaponItemsME.HEATER_SHIELD)
                    .add(WeaponItemsME.ROUND_SHIELD)
                    .none(5)))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> SOLDIER = POOL.define("soldier", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.ROHAN_SOLDIER)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.ROHIRRIC_MILITIA_HELMET, 6)
                    .add(EquipmentItemsME.LEATHER_SKULLCAP, 2)
                    .add(EquipmentItemsME.ROHIRRIC_BRACED_MILITIA_HELMET, 3)
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_MILITIA_HELMET, 3)
                    .add(EquipmentItemsME.ROHIRRIC_ORNAMENTED_MILITIA_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, color(LIGHT_GREEN))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, color(DARK_GREEN))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, color(LIGHT_BEIGE))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, color(DARK_BEIGE))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, color(LIGHT_BROWN))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, color(DARK_BROWN))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, color(LIGHT_GREEN))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, color(DARK_GREEN))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, color(LIGHT_BEIGE))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, color(DARK_BEIGE))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, color(LIGHT_BROWN))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, color(DARK_BROWN))
                    .add(EquipmentItemsME.ROHIRRIC_GAMBESON, color(LIGHT_GREEN))
                    .add(EquipmentItemsME.ROHIRRIC_GAMBESON, color(DARK_GREEN))
                    .add(EquipmentItemsME.ROHIRRIC_GAMBESON, color(LIGHT_BEIGE))
                    .add(EquipmentItemsME.ROHIRRIC_GAMBESON, color(DARK_BEIGE))
                    .add(EquipmentItemsME.ROHIRRIC_GAMBESON, color(LIGHT_BROWN))
                    .add(EquipmentItemsME.ROHIRRIC_GAMBESON, color(DARK_BROWN)))
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.ROHIRRIC_SPEAR, 3)
                    .add(WeaponItemsME.ROHIRRIC_SWORD)
                    .add(WeaponItemsME.ROHIRRIC_AXE))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.ROHIRRIC_SHIELD, 3)
                    .add(WeaponItemsME.ROHIRRIC_BUCKING_HORSE_SHIELD)
                    .add(WeaponItemsME.ROHIRRIC_GALLOPING_HORSE_SHIELD)
                    .add(WeaponItemsME.ROHIRRIC_HORSE_HEAD_SHIELD)
                    .add(WeaponItemsME.ROHIRRIC_PLAINSMAN_SHIELD)
                    .add(WeaponItemsME.ROHIRRIC_TWIN_HORSES_SHIELD)
                    .none(10)))
            .experience(NpcClass.SOLDIER_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> KNIGHT = POOL.define("knight", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.ROHAN_SOLDIER)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.ROHIRRIC_SOLDIER_HELMET, 6)
                    .add(EquipmentItemsME.ROHIRRIC_MILITIA_HELMET, 6)
                    .add(EquipmentItemsME.ROHIRRIC_BRACED_MILITIA_HELMET, 3)
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_MILITIA_HELMET, 3)
                    .add(EquipmentItemsME.ROHIRRIC_ORNAMENTED_MILITIA_HELMET)
                    .add(EquipmentItemsME.ROHIRRIC_ORNAMENTED_SOLDIER_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_LEATHER_VEST, color(LIGHT_RED))
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_LEATHER_VEST, color(DARK_RED))
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_LEATHER_SCALE_VEST, color(LIGHT_RED))
                    .add(EquipmentItemsME.ROHIRRIC_REINFORCED_LEATHER_SCALE_VEST, color(DARK_RED))
                    .add(EquipmentItemsME.ROHIRRIC_BRACED_MAIL_SHIRT, color(LIGHT_RED))
                    .add(EquipmentItemsME.ROHIRRIC_BRACED_MAIL_SHIRT, color(DARK_RED))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, color(LIGHT_RED))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, color(DARK_RED))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, color(LIGHT_RED))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, color(DARK_RED)))
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.ROHIRRIC_SWORD)
                    .add(WeaponItemsME.ROHIRRIC_AXE)
                    .add(WeaponItemsME.ROHIRRIC_SPEAR))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.ROHIRRIC_SHIELD, 3)
                    .add(WeaponItemsME.ROHIRRIC_BUCKING_HORSE_SHIELD)
                    .add(WeaponItemsME.ROHIRRIC_GALLOPING_HORSE_SHIELD)
                    .add(WeaponItemsME.ROHIRRIC_HORSE_HEAD_SHIELD)
                    .add(WeaponItemsME.ROHIRRIC_PLAINSMAN_SHIELD)
                    .add(WeaponItemsME.ROHIRRIC_TWIN_HORSES_SHIELD)))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> ROYAL_GUARD = POOL.define("royal_guard", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.ROHAN_SOLDIER)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.ROHIRRIC_ROYAL_GUARD_HELMET)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ROHIRRIC_SCALE_HAUBERK, 6)
                    .add(EquipmentItemsME.ROHIRRIC_ORNAMENTED_SCALE_HAUBERK))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.ROHIRRIC_SCALE_JACKET)
                .add(EquipmentSlot.FEET, EquipmentItemsME.HIGH_CUT_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.ROHIRRIC_NOBLE_SPEAR, 6)
                    .add(WeaponItemsME.ROHIRRIC_NOBLE_SWORD))
                .add(EquipmentSlot.OFFHAND, WeaponItemsME.ROHIRRIC_ROYAL_GUARD_SHIELD))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> EORLING_MARSHAL = POOL.define("eorling_marshal", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.ROHAN_LORD)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.EORLING_MARSHAL_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.EORLING_MARSHAL_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.EORLING_MARSHAL_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.EORLING_MARSHAL_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.ROHIRRIC_NOBLE_SWORD, 3)
                    .add(WeaponItemsME.ROHIRRIC_NOBLE_SPEAR))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.ROHIRRIC_EORLING_SHIELD)
                    .none(3)))
            .experience(NpcClass.VETERAN_XP)
            .routine(NpcRoutines.DAY));

    public static final RegistryKey<NpcClass> HORSE_LORD = POOL.define("horse_lord", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.ROHAN_LORD)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.HORSE_LORD_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.HORSE_LORD_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.HORSE_LORD_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.HORSE_LORD_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.ROHIRRIC_NOBLE_SWORD)
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.ROHIRRIC_ORNAMENTED_SHIELD)
                    .none(3)))
            .experience(NpcClass.LEADER_XP)
            .routine(NpcRoutines.DAY));
}
