package net.sevenstars.middleearth.features.npcs.classes.pools;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcRoutines;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.GearPool;
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;

import java.util.List;

import static net.sevenstars.middleearth.features.npcs.classes.data.GearLook.*;

public class LorienNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.LOTHLORIEN);

    private static final GearPool WARRIOR_MAINHAND = Gear.pool()
        .add(WeaponItemsME.LORIEN_GLAIVE)
        .add(WeaponItemsME.LORIEN_SPEAR)
        .add(WeaponItemsME.LORIEN_SWORD);

    private static final GearPool WARRIOR_OFFHAND = Gear.pool()
        .add(WeaponItemsME.LORIEN_SHIELD)
        .add(WeaponItemsME.LORIEN_LAURELS_SHIELD)
        .add(WeaponItemsME.LORIEN_MALLORN_SHIELD);

    public static final RegistryKey<NpcClass> CIVILIAN = POOL.define("civilian", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.LOTHLORIEN_ELF)
            .gear(Gear.builder()
                .none(EquipmentSlot.HEAD)
                .none(EquipmentSlot.CHEST)
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.ELVEN_ARMING_SKIRT)
                    .none(3))
                .add(EquipmentSlot.FEET, EquipmentItemsME.ELVEN_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(FoodItemsME.LEMBAS)
                    .add(WeaponItemsME.LORIEN_DAGGER)
                    .add(WeaponItemsME.BRONZE_DAGGER)
                    .none(3)))
            .experience(NpcClass.CIVILIAN_XP)
            .routine(NpcRoutines.TIMID_DAY));

    public static final RegistryKey<NpcClass> SENTINEL = POOL.define("sentinel", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.LOTHLORIEN_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.LORIEN_DIADEM)
                    .add(EquipmentItemsME.LORIEN_DIADEM, hood(HelmetAttachmentsME.LORIEN_MARCHWARDEN_HOOD)))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ELVEN_ARMING_COAT, cape(BackAttachmentsME.LORIEN_MARCHWARDEN_CAPE))
                    .add(EquipmentItemsME.LORIEN_MARCHWARDEN_CAPE))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.ELVEN_ARMING_SKIRT)
                .add(EquipmentSlot.FEET, EquipmentItemsME.ELVEN_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.LORIEN_SWORD)
                .add(EquipmentSlot.OFFHAND, WeaponItemsME.LORIEN_SHIELD))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> RANGER = POOL.define("ranger", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.LOTHLORIEN_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.LORIEN_MARCHWARDEN_HOOD)
                    .add(EquipmentItemsME.LORIEN_LEATHER_HELMET)
                    .add(EquipmentItemsME.LORIEN_DIADEM)
                    .add(EquipmentItemsME.LORIEN_DIADEM, hoodUp(HelmetAttachmentsME.LORIEN_MARCHWARDEN_HOOD)))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.LORIEN_ARMING_COAT, 3)
                    .add(EquipmentItemsME.LORIEN_ARMING_COAT, cape(BackAttachmentsME.LORIEN_MARCHWARDEN_CAPE)))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.LORIEN_ARMING_SKIRT)
                .add(EquipmentSlot.FEET, EquipmentItemsME.ELVEN_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.LORIEN_BOW)
                    .add(WeaponItemsME.LORIEN_LONGBOW))
                .none(EquipmentSlot.OFFHAND))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> WARRIOR = POOL.define("warrior", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.LOTHLORIEN_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.LORIEN_LEATHER_HELMET)
                    .add(EquipmentItemsME.LORIEN_DIADEM)
                    .add(EquipmentItemsME.LORIEN_DIADEM, hood(HelmetAttachmentsME.LORIEN_MARCHWARDEN_HOOD))
                    .add(EquipmentItemsME.LORIEN_SHORT_MAIL_COIF_DIADEM))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.LORIEN_MAIL_HAUBERK, 3)
                    .addEach(EquipmentItemsME.LORIEN_MARCHWARDEN_MAIL_HAUBERK, List.of(cape(BackAttachmentsME.GALADHRIM_CAPE), cape(BackAttachmentsME.LORIEN_MARCHWARDEN_CAPE))))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.LORIEN_ARMING_SKIRT)
                .add(EquipmentSlot.FEET, EquipmentItemsME.ELVEN_BOOTS)
                .add(EquipmentSlot.MAINHAND, WARRIOR_MAINHAND)
                .add(EquipmentSlot.OFFHAND, WARRIOR_OFFHAND))
            .experience(NpcClass.SOLDIER_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> KNIGHT = POOL.define("knight", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.LOTHLORIEN_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.LORIEN_SOLDIER_HELMET)
                    .add(EquipmentItemsME.GALADHRIM_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.LORIEN_SOLDIER_SCALE_HAUBERK, 4)
                    .add(EquipmentItemsME.LORIEN_SOLDIER_SCALE_HAUBERK, 2, cape(BackAttachmentsME.GALADHRIM_CAPE))
                    .add(EquipmentItemsME.LORIEN_MARCHWARDEN_MAIL_HAUBERK, cape(BackAttachmentsME.GALADHRIM_CAPE)))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.LORIEN_SCALE_COAT)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GALADHRIM_BOOTS)
                .add(EquipmentSlot.MAINHAND, WARRIOR_MAINHAND)
                .add(EquipmentSlot.OFFHAND, WARRIOR_OFFHAND))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> EGLADIL_SENTINEL = POOL.define("egladil_sentinel", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.LOTHLORIEN_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.EGLADIL_SENTINEL_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.EGLADIL_SENTINEL_CHESTPLATE, cape(BackAttachmentsME.SHOULDER_CAPE_RIGHT, 0x564469))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.EGLADIL_SENTINEL_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.EGLADIL_SENTINEL_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.LORIEN_NOBLE_SPEAR)
                .add(EquipmentSlot.OFFHAND, WeaponItemsME.GALADHRIM_LORD_SHIELD))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> EGLADIL_COMMANDER = POOL.define("egladil_commander", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.LOTHLORIEN_LORD)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.EGLADIL_COMMANDER_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.EGLADIL_SENTINEL_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.EGLADIL_SENTINEL_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.EGLADIL_SENTINEL_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.LORIEN_NOBLE_SWORD)
                    .add(WeaponItemsME.LORIEN_NOBLE_LONGBOW)))
            .experience(NpcClass.VETERAN_XP)
            .routine(NpcRoutines.DAY));

    public static final RegistryKey<NpcClass> GUARD = POOL.define("guard", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.LOTHLORIEN_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.GALADHRIM_HELMET, 3)
                    .add(EquipmentItemsME.LORIEN_SOLDIER_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GALADHRIM_CHESTPLATE, 6)
                    .add(EquipmentItemsME.LORIEN_SOLDIER_SCALE_HAUBERK, 2)
                    .add(EquipmentItemsME.LORIEN_SOLDIER_SCALE_HAUBERK, cape(BackAttachmentsME.GALADHRIM_CAPE)))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.GALADHRIM_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GALADHRIM_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.LORIEN_NOBLE_AXE, 3)
                    .add(WeaponItemsME.LORIEN_NOBLE_SWORD, 3)
                    .add(WeaponItemsME.LORIEN_NOBLE_SPEAR, 3)
                    .add(WeaponItemsME.LORIEN_NOBLE_GLAIVE))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.GALADHRIM_SHIELD, 3)
                    .add(WeaponItemsME.LORIEN_SHIELD)
                    .add(WeaponItemsME.LORIEN_LAURELS_SHIELD)
                    .add(WeaponItemsME.LORIEN_MALLORN_SHIELD)))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> LORD = POOL.define("lord", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.LOTHLORIEN_LORD)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.GALADHRIM_LORD_HELMET)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GALADHRIM_LORD_CHESTPLATE, 4)
                    .add(EquipmentItemsME.GALADHRIM_LORD_CHESTPLATE, cape(BackAttachmentsME.GALADHRIM_CAPE)))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.GALADHRIM_LORD_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GALADHRIM_LORD_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.LORIEN_NOBLE_AXE)
                    .add(WeaponItemsME.LORIEN_NOBLE_SWORD)
                    .add(WeaponItemsME.LORIEN_NOBLE_SPEAR))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.GALADHRIM_LORD_SHIELD, 3)
                    .add(WeaponItemsME.GALADHRIM_SHIELD)))
            .experience(NpcClass.LEADER_XP)
            .routine(NpcRoutines.DAY));
}
