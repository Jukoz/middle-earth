package net.sevenstars.middleearth.features.npcs.classes.pools;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.GearLook;
import net.sevenstars.middleearth.features.npcs.classes.data.GearPool;
import net.sevenstars.middleearth.features.npcs.classes.data.Routine;
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.gondor.GondorTexturePresetsPool;

import java.util.List;

import static net.sevenstars.middleearth.features.npcs.classes.data.GearLook.*;

public class GondorianNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.GONDOR);

    private static final int LIGHT_BLUE = 0x2b3965;
    private static final int DARK_BLUE = 0x182038;
    private static final int LIGHT_ORANGE = 0xc67640;
    private static final int DARK_ORANGE = 0x82492c;
    private static final int LIGHT_BEIGE = 0xe8cb9b;
    private static final int DARK_BEIGE = 0xa89371;
    private static final int LIGHT_GRAY = 0x68697d;
    private static final int DARK_GRAY = 0x555666;
    private static final int LIGHT_GREEN = 0x435353;
    private static final int DARK_GREEN = 0x262f2f;
    private static final int RANGER_GREEN = 0x2f4026;
    private static final int RANGER_BROWN = 0x4a3a28;

    private static final List<GearLook> GAMBESON_COLORS = List.of(color(LIGHT_GRAY), color(DARK_GRAY), color(LIGHT_GREEN), color(DARK_GREEN));

    private static final GearPool MILITIA_FEET = Gear.pool()
        .add(EquipmentItemsME.GONDORIAN_BOOTS)
        .none(2);

    private static final GearPool MILITIA_OFFHAND = Gear.pool()
        .add(WeaponItemsME.KITE_SHIELD)
        .add(WeaponItemsME.HEATER_SHIELD)
        .add(WeaponItemsME.ROUND_SHIELD)
        .none(5);

    private static final GearPool NOBLE_MAINHAND = Gear.pool()
        .add(WeaponItemsME.GONDORIAN_NOBLE_SWORD)
        .add(WeaponItemsME.GONDORIAN_NOBLE_AXE);

    public static final RegistryKey<NpcClass> PEASANT = POOL.define("peasant", NpcClass.builder(RaceRegistry.HUMAN, GondorTexturePresetsPool.PEASANT, NpcClass.CIVILIAN_XP, Routine.TIMID_DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.STRAW_HAT)
                    .add(EquipmentItemsME.LEATHER_SKULLCAP)
                    .add(EquipmentItemsME.BYCOCKET)
                    .none(7))
                .add(EquipmentSlot.FEET, EquipmentItemsME.GONDORIAN_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_DAGGER)
                    .none(3))));

    public static final RegistryKey<NpcClass> MILITIA = POOL.define("militia", NpcClass.builder(RaceRegistry.HUMAN, GondorTexturePresetsPool.PEASANT, NpcClass.MILITIA_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.LEATHER_SKULLCAP)
                    .add(EquipmentItemsME.GAMBESON_CAP)
                    .add(EquipmentItemsME.LEATHER_SKULLCAP, color(DARK_BEIGE))
                    .add(EquipmentItemsME.GAMBESON_CAP, color(DARK_BEIGE)))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ARMING_COAT, 3)
                    .add(EquipmentItemsME.ARMING_COAT, 2, color(LIGHT_BLUE))
                    .add(EquipmentItemsME.ARMING_COAT, color(DARK_BLUE))
                    .add(EquipmentItemsME.ARMING_COAT, color(LIGHT_ORANGE))
                    .add(EquipmentItemsME.ARMING_COAT, color(DARK_ORANGE))
                    .add(EquipmentItemsME.ARMING_COAT, color(DARK_BEIGE)))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.ARMING_SKIRT)
                    .add(EquipmentItemsME.ARMING_SKIRT, color(DARK_BLUE))
                    .add(EquipmentItemsME.ARMING_SKIRT, color(DARK_ORANGE))
                    .add(EquipmentItemsME.ARMING_SKIRT, color(DARK_BEIGE))
                    .none(2))
                .add(EquipmentSlot.FEET, MILITIA_FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.BRONZE_SPEAR, 4)
                    .add(WeaponItemsME.BRONZE_SWORD, 3)
                    .add(ToolItemsME.BRONZE_AXE, 3)
                    .add(Items.IRON_SPEAR, 2)
                    .add(Items.IRON_SWORD)
                    .add(Items.IRON_AXE))
                .add(EquipmentSlot.OFFHAND, MILITIA_OFFHAND))
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.KETTLE_HAT, 2)
                    .add(EquipmentItemsME.GAMBESON_COWL)
                    .addEach(EquipmentItemsME.GAMBESON_COWL, GAMBESON_COLORS)
                    .add(EquipmentItemsME.GAMBESON_CAP)
                    .addEach(EquipmentItemsME.GAMBESON_CAP, GAMBESON_COLORS)
                    .add(EquipmentItemsME.OPEN_FACE_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .addEach(EquipmentItemsME.GAMBESON, GAMBESON_COLORS))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.GONDORIAN_MAIL_COAT)
                    .add(EquipmentItemsME.ARMING_SKIRT, 4, color(DARK_GRAY))
                    .add(EquipmentItemsME.ARMING_SKIRT, 4, color(DARK_GREEN))
                    .none(7))
                .add(EquipmentSlot.FEET, MILITIA_FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.BRONZE_SPEAR, 2)
                    .add(WeaponItemsME.BRONZE_SWORD)
                    .add(ToolItemsME.BRONZE_AXE)
                    .add(Items.IRON_SPEAR, 2)
                    .add(Items.IRON_SWORD)
                    .add(Items.IRON_AXE))
                .add(EquipmentSlot.OFFHAND, MILITIA_OFFHAND)));

    public static final RegistryKey<NpcClass> SOLDIER = POOL.define("soldier", NpcClass.builder(RaceRegistry.HUMAN, GondorTexturePresetsPool.SOLDIER, NpcClass.SOLDIER_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.GONDORIAN_CABASSET_HELMET)
                    .add(EquipmentItemsME.GONDORIAN_SOLDIER_HELMET, 2)
                    .add(EquipmentItemsME.KETTLE_HAT))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GONDORIAN_TABBARD)
                    .add(EquipmentItemsME.GONDORIAN_LEATHER_CUIRASS)
                    .add(EquipmentItemsME.GONDORIAN_LEATHER_CHESTPLATE)
                    .add(EquipmentItemsME.GONDORIAN_SOLDIER_CHESTPLATE))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.GONDORIAN_MAIL_COAT)
                    .add(EquipmentItemsME.ARMING_SKIRT, 2, color(DARK_GRAY))
                    .add(EquipmentItemsME.ARMING_SKIRT, 2, color(DARK_GREEN)))
                .add(EquipmentSlot.FEET, EquipmentItemsME.GONDORIAN_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_SWORD)
                    .add(WeaponItemsME.GONDORIAN_AXE))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none()
                    .add(WeaponItemsME.GONDORIAN_SHIELD))));

    public static final RegistryKey<NpcClass> ITHILIEN_RANGER = POOL.define("ithilien_ranger", NpcClass.builder(RaceRegistry.HUMAN, GondorTexturePresetsPool.SOLDIER, NpcClass.SOLDIER_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.HOOD, color(RANGER_GREEN))
                    .add(EquipmentItemsME.HOOD, color(RANGER_BROWN)))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GAMBESON, color(RANGER_GREEN), cape(BackAttachmentsME.CLOAK, RANGER_BROWN))
                    .add(EquipmentItemsME.GAMBESON, color(RANGER_BROWN), cape(BackAttachmentsME.CLOAK, RANGER_GREEN))
                    .add(EquipmentItemsME.ARMING_COAT, color(RANGER_GREEN), cape(BackAttachmentsME.CLOAK, RANGER_GREEN))
                    .add(EquipmentItemsME.ARMING_COAT, color(RANGER_BROWN), cape(BackAttachmentsME.CLOAK, RANGER_BROWN)))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.ARMING_SKIRT, color(RANGER_GREEN))
                    .add(EquipmentItemsME.ARMING_SKIRT, color(RANGER_BROWN))
                    .none(2))
                .add(EquipmentSlot.FEET, EquipmentItemsME.TRAVELLING_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_LONGBOW, 6)
                    .add(WeaponItemsME.GONDORIAN_BOW, 4)
                    .add(Items.IRON_SWORD, 2)
                    .add(WeaponItemsME.GONDORIAN_NOBLE_LONGBOW))
                .none(EquipmentSlot.OFFHAND)
                .sidearm(Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_SWORD, 2)
                    .add(WeaponItemsME.GONDORIAN_DAGGER))));

    public static final RegistryKey<NpcClass> KNIGHT = POOL.define("knight", NpcClass.builder(RaceRegistry.HUMAN, GondorTexturePresetsPool.SOLDIER, NpcClass.SOLDIER_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.GONDORIAN_PLATE_HELMET)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GONDORIAN_SOLDIER_CHESTPLATE)
                    .add(EquipmentItemsME.GONDORIAN_PLATE_CHESTPLATE))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.GONDORIAN_MAIL_COAT, 2)
                    .add(EquipmentItemsME.GONDORIAN_PLATE_LEGGINGS))
                .add(EquipmentSlot.FEET, EquipmentItemsME.GONDORIAN_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_SWORD)
                    .add(WeaponItemsME.GONDORIAN_AXE)
                    .add(WeaponItemsME.GONDORIAN_LONGSWORD))
                .add(EquipmentSlot.OFFHAND, WeaponItemsME.GONDORIAN_SHIELD))
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.GONDORIAN_PLATE_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.GONDORIAN_PLATE_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.GONDORIAN_PLATE_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GONDORIAN_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.GONDORIAN_SPEAR)
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_SHIELD)
                    .add(WeaponItemsME.GONDORIAN_TOWER_SHIELD)
                    .none(3))));

    public static final RegistryKey<NpcClass> VETERAN = POOL.define("veteran", NpcClass.builder(RaceRegistry.HUMAN, GondorTexturePresetsPool.SOLDIER, NpcClass.KNIGHT_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.GONDORIAN_PLATE_HELMET, 10)
                    .add(EquipmentItemsME.GONDORIAN_CAPTAIN_HELMET))
                .add(EquipmentSlot.CHEST, EquipmentItemsME.GONDORIAN_PLATE_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.GONDORIAN_PLATE_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GONDORIAN_PLATE_BOOTS)
                .add(EquipmentSlot.MAINHAND, NOBLE_MAINHAND)
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_HERO_SHIELD)
                    .none(2))));

    public static final RegistryKey<NpcClass> FOUNTAIN_GUARD = POOL.define("fountain_guard", NpcClass.builder(RaceRegistry.HUMAN, GondorTexturePresetsPool.SOLDIER, NpcClass.VETERAN_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.GONDORIAN_FOUNTAIN_GUARD_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.GONDORIAN_FOUNTAIN_GUARD_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.GONDORIAN_FOUNTAIN_GUARD_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GONDORIAN_FOUNTAIN_GUARD_BOOTS)
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.GONDORIAN_FOUNTAIN_GUARD_SPEAR)));

    public static final RegistryKey<NpcClass> CITADEL_GUARD = POOL.define("citadel_guard", NpcClass.builder(RaceRegistry.HUMAN, GondorTexturePresetsPool.SOLDIER, NpcClass.VETERAN_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.GONDORIAN_CITADEL_GUARD_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.GONDORIAN_CITADEL_GUARD_CHESTPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.GONDORIAN_CITADEL_GUARD_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GONDORIAN_CITADEL_GUARD_BOOTS)
                .add(EquipmentSlot.MAINHAND, NOBLE_MAINHAND)
                .add(EquipmentSlot.OFFHAND, WeaponItemsME.GONDORIAN_KNIGHT_SHIELD)));

    public static final RegistryKey<NpcClass> KING_GUARD = POOL.define("king_guard", NpcClass.builder(RaceRegistry.HUMAN, GondorTexturePresetsPool.SOLDIER, NpcClass.VETERAN_XP, Routine.SHIFTS)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.GONDORIAN_KINGS_GUARD_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.GONDORIAN_KINGS_GUARD_CHESTKPLATE)
                .add(EquipmentSlot.LEGS, EquipmentItemsME.GONDORIAN_KINGS_GUARD_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GONDORIAN_KINGS_GUARD_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_NOBLE_SPEAR, 3)
                    .add(WeaponItemsME.GONDORIAN_NOBLE_LONGSWORD))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_KINGS_GUARD_TOWER_SHIELD, 8)
                    .add(WeaponItemsME.GONDORIAN_TOWER_SHIELD))));

    public static final RegistryKey<NpcClass> LEADER = POOL.define("leader", NpcClass.builder(RaceRegistry.HUMAN, GondorTexturePresetsPool.LORD, NpcClass.LEADER_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.GONDORIAN_CAPTAIN_HELMET)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GONDORIAN_PLATE_CHESTPLATE, 3, cape(BackAttachmentsME.GONDORIAN_HERO_CAPE))
                    .add(EquipmentItemsME.GONDORIAN_KINGS_GUARD_CHESTKPLATE, cape(BackAttachmentsME.GONDORIAN_HERO_CAPE))
                    .add(EquipmentItemsME.GONDORIAN_CITADEL_GUARD_CHESTPLATE, cape(BackAttachmentsME.GONDORIAN_HERO_CAPE)))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.GONDORIAN_KINGS_GUARD_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GONDORIAN_KINGS_GUARD_BOOTS)
                .add(EquipmentSlot.MAINHAND, NOBLE_MAINHAND)
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_HERO_SHIELD, 2)
                    .add(WeaponItemsME.GONDORIAN_ORNAMENTED_KNIGHT_SHIELD, 2)
                    .add(WeaponItemsME.GONDORIAN_NOBLE_DAGGER))));
}
