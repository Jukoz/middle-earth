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
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.pools.mordor.MordorTexturePresetsPool;

import java.util.List;

import static net.sevenstars.middleearth.features.npcs.classes.data.GearLook.*;

public class MordorNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.MORDOR);

    private static final int DARK_RED = 0x4f251d;
    private static final int DARK = 0x1d1f1e;
    private static final List<Integer> ALL_COLORS = List.of(DARK_RED, ORC_DARK_BROWN, DARK);

    private static final List<GearLook> CAPE_SHOULDERS = List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_SHOULDERS, ALL_COLORS));
    private static final List<GearLook> CAPES_SHOULDERS = List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_LONG_CAPE), cape(BackAttachmentsME.CAPE, ALL_COLORS), cape(BackAttachmentsME.ORCISH_SHOULDERS, ALL_COLORS));
    private static final List<GearLook> CAPES = List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_LONG_CAPE), cape(BackAttachmentsME.CAPE, ALL_COLORS));
    private static final List<GearLook> CAPES_SURCOAT = List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_LONG_CAPE), cape(BackAttachmentsME.SURCOAT, ALL_COLORS));
    private static final List<GearLook> ORC_CAPES = List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_LONG_CAPE));

    private static final GearPool ORC_LEGS = Gear.pool().addOrcLegs(ALL_COLORS);

    private static final GearPool FEET = Gear.pool()
        .add(EquipmentItemsME.ORCISH_SANDALS)
        .add(EquipmentItemsME.ORCISH_BLACK_FUR_BOOTS)
        .add(EquipmentItemsME.ORCISH_BROWN_FUR_BOOTS);

    private static final GearPool ELITE_MAINHAND = Gear.pool()
        .add(WeaponItemsME.MORDOR_ELITE_CLEAVER, 4)
        .add(WeaponItemsME.MORDOR_ELITE_WARBLADE, 4)
        .add(WeaponItemsME.MORDOR_ELITE_AXE)
        .add(WeaponItemsME.MORDOR_ELITE_SPEAR)
        .add(WeaponItemsME.MORDOR_ELITE_DAGGER)
        .add(WeaponItemsME.MORDOR_ELITE_LONGBOW);

    private static final GearPool ELITE_OFFHAND = Gear.pool()
        .add(WeaponItemsME.MORDOR_PAINTED_HEAVY_SHIELD, 3)
        .add(WeaponItemsME.MORDOR_HEAVY_SHIELD, 2)
        .add(WeaponItemsME.MORDOR_BLACK_ROUND_SHIELD);

    private static final GearPool DOL_GULDUR_MAINHAND = Gear.pool()
        .add(WeaponItemsME.DOL_GULDUR_MACHETE, 3)
        .add(WeaponItemsME.DOL_GULDUR_AXE, 2);

    private static final GearPool DOL_GULDUR_OFFHAND = Gear.pool()
        .add(WeaponItemsME.DOL_GULDUR_PAVISE, 2)
        .add(WeaponItemsME.DOL_GULDUR_SHIELD, 2)
        .add(WeaponItemsME.DOL_GULDUR_ARMRUST_SHIELD, 2)
        .add(WeaponItemsME.DOL_GULDUR_HEAVY_SHIELD, 2)
        .add(WeaponItemsME.DOL_GULDUR_HEAVY_SKULL_SHIELD)
        .add(WeaponItemsME.DOL_GULDUR_ANCIENT_FLANGED_SHIELD)
        .add(WeaponItemsME.RUSTED_DOL_GULDUR_ANCIENT_FLANGED_SHIELD)
        .none(2);

    public static final RegistryKey<NpcClass> SNAGA = POOL.define("snaga", NpcClass.builder(RaceRegistry.SNAGA, MordorTexturePresetsPool.ORC, NpcClass.CIVILIAN_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(4)
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF)
                    .add(EquipmentItemsME.RUSTED_MORDOR_HELMET)
                    .add(EquipmentItemsME.RUSTED_MORDOR_SNOUT_HELMET)
                    .add(EquipmentItemsME.HOOD, hood(HelmetAttachmentsME.HOOD, ALL_COLORS)))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_LEATHER_STRAP, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_STRAP, CAPE_SHOULDERS, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, CAPES_SHOULDERS, colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_CAPE, colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, ORC_LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.ORCISH_SANDALS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.CRUDE_SPEAR, 2)
                    .add(WeaponItemsME.CRUDE_DAGGER)
                    .add(WeaponItemsME.ORC_AXE)
                    .add(WeaponItemsME.ORC_KNIFE)
                    .add(WeaponItemsME.CRUDE_FALCHION))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none(3)
                    .add(WeaponItemsME.MORDOR_WOODEN_SHIELD, 2)
                    .add(WeaponItemsME.MORDOR_PAINTED_WOODEN_SHIELD)))
            .shunningSun());

    public static final RegistryKey<NpcClass> SCOUT = POOL.define("scout", NpcClass.builder(RaceRegistry.ORC, MordorTexturePresetsPool.ORC, NpcClass.MILITIA_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(3)
                    .add(EquipmentItemsME.RUSTED_MORDOR_HELMET, 2)
                    .add(EquipmentItemsME.RUSTED_MORDOR_NASAL_HELMET, 2)
                    .add(EquipmentItemsME.ORCISH_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_SHIRT, 2)
                    .addEach(EquipmentItemsME.RUSTED_ORCISH_MAIL_SHIRT, CAPES_SURCOAT)
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_HAUBERK, 2)
                    .addEach(EquipmentItemsME.RUSTED_ORCISH_MAIL_HAUBERK, CAPES_SURCOAT)
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, CAPES_SHOULDERS, colors(ALL_COLORS))
                    .add(EquipmentItemsME.SURCOAT, colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, ORC_LEGS)
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.MORDOR_BOW, 3)
                    .add(WeaponItemsME.ORCISH_BOW, 3)
                    .add(Items.BOW))
                .none(EquipmentSlot.OFFHAND)
                .sidearm(Gear.pool()
                    .add(WeaponItemsME.ORC_KNIFE, 2)
                    .add(WeaponItemsME.MORDOR_DAGGER)))
            .shunningSun());

    public static final RegistryKey<NpcClass> MILITIA = POOL.define("militia", NpcClass.builder(RaceRegistry.ORC, MordorTexturePresetsPool.ORC, NpcClass.MILITIA_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(3)
                    .add(EquipmentItemsME.RUSTED_MORDOR_HELMET, 2)
                    .add(EquipmentItemsME.RUSTED_MORDOR_NASAL_HELMET, 2)
                    .add(EquipmentItemsME.RUSTED_MORDOR_KETTLE_HAT)
                    .add(EquipmentItemsME.ORCISH_BRACED_HELMET)
                    .add(EquipmentItemsME.ORCISH_HELMET)
                    .add(EquipmentItemsME.RUSTED_MORDOR_KETTLE_HAT_WITH_COIF))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_SHIRT, 2)
                    .addEach(EquipmentItemsME.RUSTED_ORCISH_MAIL_SHIRT, ORC_CAPES)
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_HAUBERK, 2)
                    .addEach(EquipmentItemsME.RUSTED_ORCISH_MAIL_HAUBERK, ORC_CAPES)
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, CAPES_SHOULDERS, colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, ORC_LEGS)
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.CRUDE_SPEAR, 3)
                    .add(WeaponItemsME.ORC_SPEAR, 2)
                    .add(WeaponItemsME.ORC_AXE, 2)
                    .add(WeaponItemsME.CRUDE_FALCHION, 3)
                    .add(WeaponItemsME.ORC_SWORD, 2)
                    .add(WeaponItemsME.ORC_BROADBLADE))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.MORDOR_ROUND_SHIELD, 3)
                    .add(WeaponItemsME.MORDOR_PAINTED_ROUND_SHIELD, 2)
                    .add(WeaponItemsME.MORDOR_BLACK_ROUND_SHIELD, 2)
                    .none()))
            .shunningSun());

    public static final RegistryKey<NpcClass> WARRIOR = POOL.define("warrior", NpcClass.builder(RaceRegistry.ORC, MordorTexturePresetsPool.ORC, NpcClass.SOLDIER_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(3)
                    .add(EquipmentItemsME.MORDOR_HELMET, 3)
                    .add(EquipmentItemsME.MORDOR_NASAL_HELMET, 3)
                    .add(EquipmentItemsME.MORDOR_KETTLE_HAT, 2)
                    .add(EquipmentItemsME.MORDOR_KETTLE_HAT_WITH_COIF, 2)
                    .add(EquipmentItemsME.MORDOR_MANDIBLE_HELMET)
                    .add(EquipmentItemsME.MORDOR_SALLET)
                    .add(EquipmentItemsME.MORDOR_CREST_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.MORDOR_CUIRASS, 3, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.MORDOR_CUIRASS, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.MORDOR_PAINTED_CUIRASS, 3, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.MORDOR_PAINTED_CUIRASS, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.MORDOR_CHESTPLATE, 3, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.MORDOR_CHESTPLATE, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.MORDOR_GORGET_HAUBERK, 3, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.MORDOR_GORGET_HAUBERK, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.MORDOR_REINFORCED_COAT, 3, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.MORDOR_REINFORCED_COAT, CAPES, colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, ORC_LEGS)
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.MORDOR_SPEAR, 3)
                    .add(WeaponItemsME.MORDOR_AXE, 2)
                    .add(WeaponItemsME.MORDOR_FALCHION, 2)
                    .add(WeaponItemsME.ORC_SWORD, 2)
                    .add(WeaponItemsME.ORC_AXE, 2)
                    .add(WeaponItemsME.ORC_SPEAR, 2)
                    .add(WeaponItemsME.MORDOR_SCIMITAR)
                    .add(WeaponItemsME.MORDOR_DAGGER))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.MORDOR_BRACED_SHIELD, 3)
                    .add(WeaponItemsME.MORDOR_BLACK_BRACED_SHIELD, 2)
                    .add(WeaponItemsME.MORDOR_PAINTED_BRACED_SHIELD, 2)
                    .add(WeaponItemsME.MORDOR_LARGE_SHIELD, 3)
                    .add(WeaponItemsME.MORDOR_BLACK_LARGE_SHIELD, 2)
                    .add(WeaponItemsME.MORDOR_PAINTED_LARGE_SHIELD, 2)
                    .add(WeaponItemsME.GONDORIAN_CONVERTED_SHIELD)
                    .none()))
            .shunningSun());

    public static final RegistryKey<NpcClass> VETERAN = POOL.define("veteran", NpcClass.builder(RaceRegistry.URUK, MordorTexturePresetsPool.BLACK_URUK, NpcClass.KNIGHT_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.BLACK_URUK_PLATE_HELMET)
                .add(EquipmentSlot.CHEST, EquipmentItemsME.BLACK_URUK_PLATE_CHESTPLATE)
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.BLACK_URUK_PLATE_LEGGINGS, 3)
                    .add(EquipmentItemsME.ORCISH_REINFORCED_LEATHER_SKIRT))
                .add(EquipmentSlot.FEET, EquipmentItemsME.BLACK_URUK_PLATE_BOOTS)
                .add(EquipmentSlot.MAINHAND, ELITE_MAINHAND)
                .add(EquipmentSlot.OFFHAND, ELITE_OFFHAND)
                .sidearm(WeaponItemsME.MORDOR_ELITE_DAGGER))
            .shunningSun());

    public static final RegistryKey<NpcClass> CAPTAIN = POOL.define("captain", NpcClass.builder(RaceRegistry.URUK, MordorTexturePresetsPool.BLACK_URUK, NpcClass.KNIGHT_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.BLACK_URUK_COMMANDER_HELMET)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.BLACK_URUK_COMMANDER_CHESTPLATE)
                    .addEach(EquipmentItemsME.BLACK_URUK_COMMANDER_CHESTPLATE, List.of(cape(BackAttachmentsME.CAPE, ALL_COLORS), cape(BackAttachmentsME.SHOULDER_CAPE_LEFT, ALL_COLORS), cape(BackAttachmentsME.SHOULDER_CAPE_RIGHT, ALL_COLORS))))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.BLACK_URUK_PLATE_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.BLACK_URUK_PLATE_BOOTS)
                .add(EquipmentSlot.MAINHAND, ELITE_MAINHAND)
                .add(EquipmentSlot.OFFHAND, ELITE_OFFHAND)
                .sidearm(WeaponItemsME.MORDOR_ELITE_DAGGER))
            .shunningSun());

    public static final RegistryKey<NpcClass> BLACK_NUMENOREAN = POOL.define("black_numenorean", NpcClass.builder(RaceRegistry.HUMAN, MordorTexturePresetsPool.BLACK_NUMENOREAN, NpcClass.VETERAN_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.MORDOR_BLACK_NUMENOREAN_PLATE_HELMET)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.MORDOR_BLACK_NUMENOREAN_PLATE_CHESTPLATE, 2))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.MORDOR_BLACK_NUMENOREAN_PLATE_LEGGINGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.MORDOR_BLACK_NUMENOREAN_PLATE_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.BLACK_NUMENOREAN_SPEAR, 3)
                    .add(WeaponItemsME.BLACK_NUMENOREAN_SWORD, 3)
                    .add(WeaponItemsME.BLACK_NUMENOREAN_AXE, 3)
                    .add(WeaponItemsME.BLACK_NUMENOREAN_LONGSWORD)
                    .add(WeaponItemsME.BLACK_NUMENOREAN_DAGGER))
                .add(EquipmentSlot.OFFHAND, WeaponItemsME.BLACK_NUMENOREAN_TOWER_SHIELD))
            .shunningSun());

    public static final RegistryKey<NpcClass> DOL_GULDUR_SCOUT = POOL.define("dol_guldur_scout", NpcClass.builder(RaceRegistry.ORC, MordorTexturePresetsPool.ORC, NpcClass.MILITIA_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(3)
                    .add(EquipmentItemsME.DOL_GULDUR_HUNTER_HELMET, 2)
                    .add(EquipmentItemsME.DOL_GULDUR_RAIDER_HELMET)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_RAIDER_HELMET)
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF)
                    .add(EquipmentItemsME.ORCISH_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_PADDED_CHESTPLATE, 5)
                    .add(EquipmentItemsME.DOL_GULDUR_RAIDER_CHESTPLATE, 2)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_RAIDER_CHESTPLATE, 2)
                    .add(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, colors(ALL_COLORS), cape(BackAttachmentsME.ORCISH_CAPE))
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_SHIRT, 2)
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_SHIRT, cape(BackAttachmentsME.ORCISH_CAPE))
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_HAUBERK, 2)
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_HAUBERK, cape(BackAttachmentsME.ORCISH_CAPE))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, CAPE_SHOULDERS, colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_RAIDER_COAT, 2)
                    .addOrcLegs(ALL_COLORS))
                .add(EquipmentSlot.FEET, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_BOOTS)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_BOOTS)
                    .add(EquipmentItemsME.ORCISH_SANDALS)
                    .add(EquipmentItemsME.ORCISH_BLACK_FUR_BOOTS)
                    .add(EquipmentItemsME.ORCISH_BROWN_FUR_BOOTS))
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.ORC_AXE)
                    .add(WeaponItemsME.ORC_SPEAR)
                    .add(WeaponItemsME.ORC_SWORD)
                    .add(WeaponItemsME.DOL_GULDUR_AXE, 2)
                    .add(WeaponItemsME.ORCISH_BOW, 3)
                    .add(Items.BOW))
                .none(EquipmentSlot.OFFHAND)
                .sidearm(WeaponItemsME.ORC_KNIFE))
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.DOL_GULDUR_EXECUTIONER_HOOD)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_EXECUTIONER_CHESTPLATE)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_EXECUTIONER_CHESTPLATE))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_STRIP_LEATHER_SKIRT, colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_LEATHER_SKIRT, colors(ALL_COLORS)))
                .add(EquipmentSlot.FEET, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_BOOTS)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_BOOTS)
                    .add(EquipmentItemsME.ORCISH_SANDALS))
                .add(EquipmentSlot.MAINHAND, WeaponItemsME.DOL_GULDUR_AXE)
                .none(EquipmentSlot.OFFHAND))
            .shunningSun());

    public static final RegistryKey<NpcClass> DOL_GULDUR_WARRIOR = POOL.define("dol_guldur_warrior", NpcClass.builder(RaceRegistry.ORC, MordorTexturePresetsPool.ORC, NpcClass.SOLDIER_XP, Routine.DAY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_MARAUDER_HELMET)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_MARAUDER_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_MARAUDER_CHESTPLATE)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_MARAUDER_CHESTPLATE))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_MARAUDER_LEGGINGS)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_MARAUDER_LEGGINGS))
                .add(EquipmentSlot.FEET, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_MARAUDER_BOOTS)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_MARAUDER_BOOTS))
                .add(EquipmentSlot.MAINHAND, DOL_GULDUR_MAINHAND)
                .add(EquipmentSlot.OFFHAND, DOL_GULDUR_OFFHAND))
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_STALKER_HELMET)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_STALKER_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_STALKER_CHESTPLATE)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_STALKER_CHESTPLATE))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_STALKER_LEGGINGS)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_STALKER_LEGGINGS))
                .add(EquipmentSlot.FEET, Gear.pool()
                    .add(EquipmentItemsME.DOL_GULDUR_STALKER_BOOTS)
                    .add(EquipmentItemsME.WEATHERED_DOL_GULDUR_STALKER_BOOTS))
                .add(EquipmentSlot.MAINHAND, DOL_GULDUR_MAINHAND)
                .add(EquipmentSlot.OFFHAND, DOL_GULDUR_OFFHAND))
            .shunningSun());
}
