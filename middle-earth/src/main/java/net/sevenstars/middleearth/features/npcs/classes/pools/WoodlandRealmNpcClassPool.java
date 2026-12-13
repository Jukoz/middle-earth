package net.sevenstars.middleearth.features.npcs.classes.pools;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcRoutines;
import net.sevenstars.middleearth.resources.datas.attributes.AttributeRoll;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.GearPool;
import net.sevenstars.middleearth.features.npcs.classes.data.Mount;
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RacePools;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;

import java.util.List;

import static net.sevenstars.middleearth.features.npcs.classes.data.GearLook.*;

public class WoodlandRealmNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.WOODLAND_REALM);


    private static final GearPool DAGGER_OFFHAND = Gear.pool()
        .none(5)
        .add(WeaponItemsME.WOODLAND_REALM_NOBLE_DAGGER);

    private static final GearPool SENTINEL_FEET = Gear.pool()
        .add(EquipmentItemsME.ELVEN_BOOTS, 3)
        .add(EquipmentItemsME.TRAVELLING_BOOTS);

    private static final GearPool RANGER_FEET = Gear.pool()
        .add(EquipmentItemsME.ELVEN_BOOTS)
        .add(EquipmentItemsME.TRAVELLING_BOOTS);

    private static final GearPool NIGHTSHADE_HEAD = Gear.pool()
        .none()
        .add(EquipmentItemsME.WARRIOR_OF_THE_NIGHTSHADE_HELMET, 3);

    private static final GearPool COMMANDER_HEAD = Gear.pool()
        .none()
        .add(EquipmentItemsME.WOODLAND_REALM_COMMANDER_HELMET, 2);

    public static final RegistryKey<NpcClass> ARTISAN = POOL.define("artisan", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.WOODLAND_REALM_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .none()
                    .add(EquipmentItemsME.ELVEN_ARMING_COAT, colors(List.of(0x4a5110, 0x0b2d11, 0x315534)))
                    .add(EquipmentItemsME.WOODLAND_REALM_ARMING_COAT, colors(List.of(0x4a5110, 0x0b2d11, 0x315534))))
                .add(EquipmentSlot.FEET, EquipmentItemsME.ELVEN_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .none(7)
                    .add(WeaponItemsME.WOODLAND_REALM_AXE)))
            .experience(NpcClass.CIVILIAN_XP)
            .routine(NpcRoutines.TIMID_DAY));

    public static final RegistryKey<NpcClass> HUNTER = POOL.define("hunter", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.WOODLAND_REALM_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WOODLAND_REALM_LEATHER_ARMING_COAT, colors(List.of(0x0b2d11, 0x315534)), cape(BackAttachmentsME.CAPE, 0x3a261b))
                .add(EquipmentSlot.FEET, EquipmentItemsME.ELVEN_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.WOODLAND_REALM_LONGBOW)
                .add(EquipmentSlot.OFFHAND, DAGGER_OFFHAND))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> SENTINEL = POOL.define("sentinel", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.WOODLAND_REALM_SENTINEL)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.HOOD, color(0x20351a))
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WOODLAND_REALM_LEATHER_ARMING_COAT, color(0x0b2d11), cape(BackAttachmentsME.MIRK_LEAF_CAPE))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.ARMING_SKIRT, color(0x0b2d11))
                .add(EquipmentSlot.FEET, SENTINEL_FEET)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.WOODLAND_REALM_LONGBOW)
                .add(EquipmentSlot.OFFHAND, DAGGER_OFFHAND))
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.HOOD, color(0x45311d))
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WOODLAND_REALM_LEATHER_ARMING_COAT, colors(List.of(0x45311d)), cape(BackAttachmentsME.MIRK_BARK_CAPE))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.BRONZED_ELVEN_MAIL_SKIRT)
                .add(EquipmentSlot.FEET, SENTINEL_FEET)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.WOODLAND_REALM_LONGBOW)
                .add(EquipmentSlot.OFFHAND, DAGGER_OFFHAND))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> RANGER = POOL.define("ranger", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.WOODLAND_REALM_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none()
                    .add(EquipmentItemsME.BRONZED_ELVEN_MAIL_COIF, hood(HelmetAttachmentsME.HOOD, List.of(0x424733)))
                    .add(EquipmentItemsME.WOODLAND_REALM_BRONZE_TRIMMED_RANGER_HELMET, 3))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.WOODLAND_REALM_LEATHER_ARMING_COAT, color(0x424733), cape(BackAttachmentsME.CAPE, 0x3a261b))
                    .add(EquipmentItemsME.WOODLAND_REALM_LEATHER_BRONZED_ARMING_COAT, color(0x424733), cape(BackAttachmentsME.CAPE, 0x3a261b))
                    .add(EquipmentItemsME.BRONZED_ELVEN_GORGET_MAIL_HAUBERK, color(0x424733), cape(BackAttachmentsME.CAPE, 0x3a261b)))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.ELVEN_ARMING_SKIRT, color(0x424733))
                    .add(EquipmentItemsME.BRONZED_ELVEN_MAIL_SKIRT))
                .add(EquipmentSlot.FEET, RANGER_FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.WOODLAND_REALM_LONGBOW, 3)
                    .add(WeaponItemsME.WOODLAND_REALM_BOW)), 3)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none()
                    .add(EquipmentItemsME.WOODLAND_REALM_SILVER_TRIMMED_RANGER_HELMET, 2))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.WOODLAND_REALM_LEATHER_SILVER_ARMING_COAT, color(0x3a261b), cape(BackAttachmentsME.CAPE, 0x3a261b))
                    .add(EquipmentItemsME.ELVEN_SILVER_GORGET_MAIL_HAUBERK, color(0x424733), cape(BackAttachmentsME.CAPE, 0x3a261b)))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.ELVEN_ARMING_SKIRT, color(0x3a261b))
                    .add(EquipmentItemsME.BRONZED_ELVEN_MAIL_SKIRT))
                .add(EquipmentSlot.FEET, RANGER_FEET)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.WOODLAND_REALM_LONGBOW))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> WARRIOR = POOL.define("warrior", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.WOODLAND_REALM_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none()
                    .add(EquipmentItemsME.WOODLAND_REALM_SOLDIER_HELMET, 2))
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WOODLAND_REALM_SOLDIER_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.WOODLAND_REALM_SOLDIER_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.WOODLAND_REALM_SOLDIER_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.WOODLAND_REALM_SWORD)
                    .add(WeaponItemsME.WOODLAND_REALM_AXE))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none(2)
                    .add(WeaponItemsME.WOODLAND_REALM_HEAVY_SHIELD)
                    .add(WeaponItemsME.WOODLAND_REALM_HEAVY_BLUE_SHIELD)
                    .add(WeaponItemsME.WOODLAND_REALM_HEAVY_GREEN_SHIELD)))
            .experience(NpcClass.SOLDIER_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> LANCER = POOL.define("lancer", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.WOODLAND_REALM_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none()
                    .add(EquipmentItemsME.WOODLAND_REALM_CAVALRY_HELMET, 3))
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WOODLAND_REALM_GILDED_SCALE_HAUBERK, cape(BackAttachmentsME.WOODLAND_REALM_SOLDIER_CAPE))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.WOODLAND_REALM_GILDED_SCALE_SKIRT)
                .add(EquipmentSlot.FEET, EquipmentItemsME.WOODLAND_REALM_SOLDIER_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.WOODLAND_REALM_SPEAR)
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none()
                    .add(WeaponItemsME.WOODLAND_REALM_HEAVY_SHIELD)
                    .add(WeaponItemsME.WOODLAND_REALM_HEAVY_BLUE_SHIELD)
                    .add(WeaponItemsME.WOODLAND_REALM_HEAVY_GREEN_SHIELD)))
            .mount(Mount.of(EntitiesME.GREAT_HORN).armor(EquipmentItemsME.GREAT_HORN_PLATE_ARMOR))
            .experience(NpcClass.SOLDIER_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> NIGHTSHADE = POOL.define("nightshade", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.WOODLAND_REALM_NIGHTSHADE)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, NIGHTSHADE_HEAD)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WARRIOR_OF_THE_NIGHTSHADE_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.WARRIOR_OF_THE_NIGHTSHADE_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.WARRIOR_OF_THE_NIGHTSHADE_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.WOODLAND_REALM_NOBLE_LONGBOW))
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, NIGHTSHADE_HEAD)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WARRIOR_OF_THE_NIGHTSHADE_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.WARRIOR_OF_THE_NIGHTSHADE_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.WARRIOR_OF_THE_NIGHTSHADE_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.WOODLAND_REALM_NOBLE_SWORD)
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.WOODLAND_REALM_NOBLE_DAGGER)
                    .add(WeaponItemsME.WOODLAND_REALM_NIGHTSHADE_SHIELD)))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> ELVEN_KINGS_GUARD = POOL.define("elven_kings_guard", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.WOODLAND_REALM_ELF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.WOODLAND_REALM_ROYAL_GUARD_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WOODLAND_REALM_SCALE_HAUBERK, cape(BackAttachmentsME.WOODLAND_REALM_ROYAL_GUARD_CAPE))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.WOODLAND_REALM_SCALE_SKIRT)
                .add(EquipmentSlot.FEET, EquipmentItemsME.WOODLAND_REALM_SOLDIER_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.WOODLAND_REALM_SPEAR))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS));

    public static final RegistryKey<NpcClass> COMMANDER = POOL.define("commander", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.WOODLAND_REALM_COMMANDER)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, COMMANDER_HEAD)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WOODLAND_REALM_COMMANDER_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.WOODLAND_REALM_COMMANDER_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.WOODLAND_REALM_COMMANDER_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.WOODLAND_REALM_NOBLE_SPEAR)
                    .add(WeaponItemsME.WOODLAND_REALM_NOBLE_AXE))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none()
                    .add(WeaponItemsME.WOODLAND_REALM_HEAVY_ORNAMENTED_SHIELD)
                    .add(WeaponItemsME.WOODLAND_REALM_HEAVY_ORNAMENTED_GREEN_SHIELD)), 2)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, COMMANDER_HEAD)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WOODLAND_REALM_COMMANDER_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.WOODLAND_REALM_COMMANDER_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.WOODLAND_REALM_COMMANDER_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.WOODLAND_REALM_NOBLE_SWORD)
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none(2)
                    .add(WeaponItemsME.WOODLAND_REALM_NOBLE_DAGGER)))
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, COMMANDER_HEAD)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WOODLAND_REALM_COMMANDER_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.WOODLAND_REALM_COMMANDER_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.WOODLAND_REALM_COMMANDER_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.WOODLAND_REALM_NOBLE_LONGBOW))
            .experience(NpcClass.VETERAN_XP)
            .routine(NpcRoutines.DAY));

    public static final RegistryKey<NpcClass> WARDEN_OF_THE_GLADE = POOL.define("warden_of_the_glade", NpcClass.builder(RaceRegistry.ELF, TexturePresetsRegistry.WOODLAND_REALM_WARDEN_OF_THE_GLADE)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none()
                    .add(EquipmentItemsME.WARDEN_OF_THE_GLADE_HELMET, 3))
                .add(EquipmentSlot.CHEST, EquipmentItemsME.WARDEN_OF_THE_GLADE_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.WARDEN_OF_THE_GLADE_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.WARDEN_OF_THE_GLADE_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.WOODLAND_REALM_NOBLE_SWORD)
                    .add(WeaponItemsME.WOODLAND_REALM_NOBLE_SPEAR)
                    .add(WeaponItemsME.WOODLAND_REALM_NOBLE_AXE))
                .add(EquipmentSlot.OFFHAND, WeaponItemsME.WOODLAND_REALM_HEAVY_ORNAMENTED_GREEN_SHIELD))
            .attributes(
                    AttributeRoll.between(EntityAttributes.MOVEMENT_SPEED, 0.25, 0.30),
                    AttributeRoll.of(EntityAttributes.MAX_HEALTH, 28),
                    AttributeRoll.between(EntityAttributes.ARMOR, 10, 20),
                    // Does 1.5x damage, with 1 -> 2 base damage (strong)
                    AttributeRoll.between(EntityAttributes.ATTACK_DAMAGE, 1, 2)
                            .modifier(RacePools.RaceAttributes.TOTAL_DAMAGE_MODIFIER, 1.5, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            )
            .experience(NpcClass.LEADER_XP)
            .routine(NpcRoutines.SHIFTS));
}
