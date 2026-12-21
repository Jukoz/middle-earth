package net.sevenstars.middleearth.features.npcs.classes.pools;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.GearPool;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.dale.DaleTexturePresetsPool;

import static net.sevenstars.middleearth.features.npcs.classes.data.GearLook.*;

public class DalishNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.DALE);

    private static final GearPool MAIL_LEGS = Gear.pool()
        .add(EquipmentItemsME.DALISH_MAIL_COAT)
        .add(EquipmentItemsME.ARMING_SKIRT);

    private static final GearPool HAUBERK_CHEST = Gear.pool()
        .add(EquipmentItemsME.DALISH_MAIL_HAUBERK)
        .add(EquipmentItemsME.DALISH_SCALE_HAUBERK, 2);

    public static final RegistryKey<NpcClass> PEASANT = POOL.define("peasant", NpcClass.builder(RaceRegistry.HUMAN, DaleTexturePresetsPool.PEASANT, NpcClass.CIVILIAN_XP, Routine.TIMID_DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.BAGGY_HAT, 2)
                    .add(EquipmentItemsME.STRAW_HAT)
                    .add(EquipmentItemsME.LEATHER_SKULLCAP)
                    .none(10))
                .add(EquipmentSlot.FEET, EquipmentItemsME.DALISH_BOOTS)
                .none(EquipmentSlot.MAINHAND), 10)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.TAN_FUR_HOOD, hoodDown(HelmetAttachmentsME.TAN_FUR_HOOD))
                    .add(EquipmentItemsME.GRAY_FUR_HOOD, hoodDown(HelmetAttachmentsME.GRAY_FUR_HOOD))
                    .add(EquipmentItemsME.BROWN_FUR_HOOD, hoodDown(HelmetAttachmentsME.BROWN_FUR_HOOD))
                    .none())
                .add(EquipmentSlot.CHEST, EquipmentItemsME.CLOAK, color(4536623))
                .add(EquipmentSlot.FEET, EquipmentItemsME.DALISH_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.DALISH_DAGGER, 2)
                    .none(3))));

    public static final RegistryKey<NpcClass> MILITIA = POOL.define("militia", NpcClass.builder(RaceRegistry.HUMAN, DaleTexturePresetsPool.PEASANT, NpcClass.MILITIA_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.DALISH_HELMET)
                    .add(EquipmentItemsME.LEATHER_SKULLCAP)
                    .none(2))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.DALISH_ARMING_COAT_BROWN_FUR)
                    .add(EquipmentItemsME.DALISH_ARMING_COAT_BLACK_FUR)
                    .add(EquipmentItemsME.DALISH_ARMING_COAT_TAN_FUR))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.ARMING_SKIRT)
                .add(EquipmentSlot.FEET, EquipmentItemsME.DALISH_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(Items.IRON_SWORD)
                    .add(Items.IRON_SPEAR))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.ROUND_SHIELD)
                    .add(Items.SHIELD))));

    public static final RegistryKey<NpcClass> SOLDIER = POOL.define("soldier", NpcClass.builder(RaceRegistry.HUMAN, DaleTexturePresetsPool.SOLDIER, NpcClass.SOLDIER_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.KETTLE_HAT)
                    .add(EquipmentItemsME.KETTLE_HAT_WITH_CLOSED_COIF)
                    .add(EquipmentItemsME.DALISH_HELMET)
                    .add(EquipmentItemsME.DALISH_HELMET_BROWN_FUR)
                    .add(EquipmentItemsME.DALISH_HELMET_BLACK_FUR)
                    .add(EquipmentItemsME.DALISH_HELMET_TAN_FUR)
                    .none(4))
                .add(EquipmentSlot.CHEST, EquipmentItemsME.DALISH_MAIL_HAUBERK)
                .add(EquipmentSlot.LEGS, MAIL_LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.DALISH_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.DALISH_SWORD)
                    .add(WeaponItemsME.DALISH_AXE)
                    .add(Items.IRON_SPEAR)
                    .add(WeaponItemsME.DALISH_SPEAR))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.DALISH_BLUE_OVAL_SHIELD)
                    .add(WeaponItemsME.DALISH_BLUE_BRACED_SHIELD))));

    public static final RegistryKey<NpcClass> ARCHER = POOL.define("archer", NpcClass.builder(RaceRegistry.HUMAN, DaleTexturePresetsPool.SOLDIER, NpcClass.SOLDIER_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.DALISH_HELMET)
                    .add(EquipmentItemsME.DALISH_HELMET_BROWN_FUR)
                    .add(EquipmentItemsME.DALISH_HELMET_BLACK_FUR)
                    .add(EquipmentItemsME.DALISH_HELMET_TAN_FUR)
                    .none(4))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.DALISH_ARMING_COAT_BROWN_FUR, cape(BackAttachmentsME.SURCOAT))
                    .add(EquipmentItemsME.DALISH_ARMING_COAT_BLACK_FUR, cape(BackAttachmentsME.SURCOAT))
                    .add(EquipmentItemsME.DALISH_ARMING_COAT_TAN_FUR, cape(BackAttachmentsME.SURCOAT)))
                .add(EquipmentSlot.LEGS, MAIL_LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.DALISH_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.DALISH_LONGBOW)
                    .add(Items.BOW))
                .none(EquipmentSlot.OFFHAND)
                .sidearm(Gear.pool()
                    .add(WeaponItemsME.DALISH_DAGGER, 2)
                    .add(WeaponItemsME.DALISH_SWORD))));

    public static final RegistryKey<NpcClass> KNIGHT = POOL.define("knight", NpcClass.builder(RaceRegistry.HUMAN, DaleTexturePresetsPool.SOLDIER, NpcClass.KNIGHT_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.KETTLE_HAT_WITH_CLOSED_COIF)
                    .add(EquipmentItemsME.DALISH_BURGONET)
                    .add(EquipmentItemsME.DALISH_HELMET_BROWN_FUR)
                    .add(EquipmentItemsME.DALISH_HELMET_BLACK_FUR)
                    .add(EquipmentItemsME.DALISH_HELMET_TAN_FUR)
                    .none(4))
                .add(EquipmentSlot.CHEST, HAUBERK_CHEST)
                .add(EquipmentSlot.LEGS, MAIL_LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.DALISH_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.DALISH_NOBLE_SWORD)
                    .add(WeaponItemsME.DALISH_NOBLE_AXE)
                    .add(WeaponItemsME.DALISH_LONGSWORD)
                    .add(WeaponItemsME.DALISH_NOBLE_LONGSWORD)
                    .add(WeaponItemsME.DALISH_SPEAR))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none(3)
                    .add(WeaponItemsME.DALISH_BARDING_OVAL_SHIELD, 3)
                    .add(WeaponItemsME.DALISH_BARDING_BRACED_SHIELD, 3)
                    .add(WeaponItemsME.DALISH_HEAVY_SHIELD))));

    public static final RegistryKey<NpcClass> ELITE_ARCHER = POOL.define("elite_archer", NpcClass.builder(RaceRegistry.HUMAN, DaleTexturePresetsPool.SOLDIER, NpcClass.KNIGHT_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.DALISH_HELMET_BROWN_FUR)
                    .add(EquipmentItemsME.DALISH_HELMET_BLACK_FUR)
                    .add(EquipmentItemsME.DALISH_HELMET_TAN_FUR)
                    .none(2))
                .add(EquipmentSlot.CHEST, HAUBERK_CHEST)
                .add(EquipmentSlot.LEGS, MAIL_LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.DALISH_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.DALISH_NOBLE_LONGBOW)
                .sidearm(Gear.pool()
                    .add(WeaponItemsME.DALISH_NOBLE_SWORD, 2)
                    .add(WeaponItemsME.DALISH_NOBLE_DAGGER))));

    public static final RegistryKey<NpcClass> VETERAN = POOL.define("veteran", NpcClass.builder(RaceRegistry.HUMAN, DaleTexturePresetsPool.LORD, NpcClass.VETERAN_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.BARDING_SOLDIER_HELMET)
                    .add(EquipmentItemsME.DALISH_BURGONET)
                    .none())
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.BARDING_SOLDIER_CHESTPLATE)
                    .add(EquipmentItemsME.DALISH_SCALE_HAUBERK)
                    .add(EquipmentItemsME.BARDING_SOLDIER_CHESTPLATE, cape(BackAttachmentsME.BARDING_SURCOAT))
                    .add(EquipmentItemsME.DALISH_SCALE_HAUBERK, cape(BackAttachmentsME.BARDING_SURCOAT)))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.DALISH_MAIL_COAT)
                    .add(EquipmentItemsME.BARDING_MAIL_SKIRT))
                .add(EquipmentSlot.FEET, EquipmentItemsME.BARDING_PLATED_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.DALISH_NOBLE_SWORD)
                    .add(WeaponItemsME.DALISH_NOBLE_AXE)
                    .add(WeaponItemsME.DALISH_LONGSWORD)
                    .add(WeaponItemsME.DALISH_NOBLE_LONGSWORD)
                    .add(WeaponItemsME.DALISH_NOBLE_SPEAR))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none()
                    .add(WeaponItemsME.DALISH_BARDING_BRACED_SHIELD)
                    .add(WeaponItemsME.DALISH_BARDING_OVAL_SHIELD)
                    .add(WeaponItemsME.DALISH_BARDING_HEAVY_SHIELD))));

    public static final RegistryKey<NpcClass> SERGEANT = POOL.define("sergeant", NpcClass.builder(RaceRegistry.HUMAN, DaleTexturePresetsPool.LORD, NpcClass.LEADER_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.BARDING_SOLDIER_HELMET)
                    .add(EquipmentItemsME.BARDING_SERGEANT_HELMET, 3)
                    .none(2))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.BARDING_SERGEANT_CHESTPLATE, 4)
                    .add(EquipmentItemsME.BARDING_SOLDIER_CHESTPLATE, cape(BackAttachmentsME.BARDING_SERGEANT_CAPE)))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.BARDING_MAIL_SKIRT)
                .add(EquipmentSlot.FEET, EquipmentItemsME.BARDING_PLATED_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.DALISH_NOBLE_SWORD)
                    .add(WeaponItemsME.DALISH_NOBLE_AXE)
                    .add(WeaponItemsME.DALISH_LONGSWORD))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none()
                    .add(WeaponItemsME.DALISH_ROYAL_HEAVY_SHIELD)
                    .add(WeaponItemsME.DALISH_ROYAL_ROUND_SHIELD)
                    .add(WeaponItemsME.DALISH_BARDING_HEAVY_SHIELD)
                    .add(WeaponItemsME.DALISH_NOBLE_DAGGER))));
}
