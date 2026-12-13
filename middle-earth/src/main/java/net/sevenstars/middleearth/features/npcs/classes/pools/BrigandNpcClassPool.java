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
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;

import java.util.List;

import static net.sevenstars.middleearth.features.npcs.classes.data.GearLook.*;

public class BrigandNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.BRIGAND);

    private static final int DEFAULT = 0x43403a;
    private static final int DARK_BROWN = 0x2b1c17;
    private static final int LIGHT_BROWN = 0x412f26;
    private static final int DESATURATED_BROWN = 0x5e503f;
    private static final int DESATURATED_GREEN = 0x515546;
    private static final int DESATURATED_RED = 0x554c46;
    private static final List<Integer> ALL_COLORS = List.of(DEFAULT, DARK_BROWN, LIGHT_BROWN, DESATURATED_BROWN, DESATURATED_GREEN, DESATURATED_RED);

    private static final List<GearLook> THUG_CAPES = List.of(cape(BackAttachmentsME.CAPE, DARK_BROWN), cape(BackAttachmentsME.SHOULDER_CAPE_LEFT, ALL_COLORS), cape(BackAttachmentsME.SHOULDER_CAPE_RIGHT, ALL_COLORS));

    private static final GearPool BOOTS = Gear.pool()
        .add(EquipmentItemsME.STURDY_BOOTS)
        .add(EquipmentItemsME.TRAVELLING_BOOTS);

    private static final GearPool MERCENARY_MAINHAND = Gear.pool()
        .add(WeaponItemsME.STEEL_SWORD)
        .add(WeaponItemsME.STEEL_SPEAR)
        .add(ToolItemsME.STEEL_AXE)
        .add(WeaponItemsME.GONDORIAN_SWORD)
        .add(WeaponItemsME.EREBOR_SWORD)
        .add(WeaponItemsME.DALISH_SWORD);

    private static final GearPool MERCENARY_OFFHAND = Gear.pool()
        .none(4)
        .add(WeaponItemsME.ROUND_SHIELD, 3)
        .add(WeaponItemsME.HEATER_SHIELD, 3)
        .add(WeaponItemsME.MORDOR_WOODEN_SHIELD)
        .add(WeaponItemsME.MORDOR_ROUND_SHIELD)
        .add(WeaponItemsME.MORDOR_BRACED_SHIELD)
        .add(WeaponItemsME.GUNDABAD_WOODEN_SHIELD);

    public static final RegistryKey<NpcClass> THUG = POOL.define("thug", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.BRIGAND_THUG)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(4)
                    .add(EquipmentItemsME.BYCOCKET)
                    .add(EquipmentItemsME.WOVEN_HAT, 2)
                    .add(EquipmentItemsME.OPEN_FACE_HELMET)
                    .add(EquipmentItemsME.LEATHER_SKULLCAP, color(DARK_BROWN))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.CAPE, colors(ALL_COLORS))
                    .add(EquipmentItemsME.SHOULDER_CAPE_LEFT, colors(ALL_COLORS))
                    .add(EquipmentItemsME.SHOULDER_CAPE_RIGHT, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.LEATHER_VEST, THUG_CAPES)
                    .addEach(EquipmentItemsME.ARMING_COAT, THUG_CAPES)
                    .add(EquipmentItemsME.MAIL_HAUBERK)
                    .add(EquipmentItemsME.MAIL_SHIRT)
                    .add(EquipmentItemsME.MAIL_HAUBERK, cape(BackAttachmentsME.SURCOAT, ALL_COLORS))
                    .add(EquipmentItemsME.MAIL_SHIRT, cape(BackAttachmentsME.SURCOAT, ALL_COLORS)))
                .add(EquipmentSlot.FEET, BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GONDORIAN_SWORD)
                    .add(WeaponItemsME.ROHIRRIC_AXE)
                    .add(Items.IRON_SWORD)
                    .add(Items.STONE_AXE)
                    .add(WeaponItemsME.IRON_DAGGER)))
            .experience(NpcClass.CIVILIAN_XP)
            .routine(NpcRoutines.OUTLAW));

    public static final RegistryKey<NpcClass> THIEF = POOL.define("thief", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.BRIGAND_THUG)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(4)
                    .add(EquipmentItemsME.HOOD)
                    .add(EquipmentItemsME.TALL_HOOD))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.CAPE, colors(ALL_COLORS))
                    .add(EquipmentItemsME.SHOULDER_CAPE_LEFT, colors(ALL_COLORS))
                    .add(EquipmentItemsME.SHOULDER_CAPE_RIGHT, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ARMING_COAT, List.of(cape(BackAttachmentsME.CAPE, DARK_BROWN), cape(BackAttachmentsME.CLOAK, ALL_COLORS))))
                .add(EquipmentSlot.FEET, BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.IRON_DAGGER)
                    .add(WeaponItemsME.BRONZE_DAGGER))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.IRON_DAGGER)
                    .add(WeaponItemsME.BRONZE_DAGGER)))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.OUTLAW));

    public static final RegistryKey<NpcClass> MERCENARY = POOL.define("mercenary", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.BRIGAND_MERCENARY)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF)
                    .add(EquipmentItemsME.KETTLE_HAT)
                    .add(EquipmentItemsME.OPEN_FACE_HELMET)
                    .add(EquipmentItemsME.KETTLE_HAT_WITH_COIF))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, 3, color(DARK_BROWN), cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, 2, color(LIGHT_BROWN), cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_VEST, cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, 3, color(DARK_BROWN), cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, 2, color(LIGHT_BROWN), cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.ROHIRRIC_LEATHER_SCALE_VEST, cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, 3, color(DARK_BROWN), cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, 2, color(LIGHT_BROWN), cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, 3, color(DARK_BROWN), cape(BackAttachmentsME.TAN_FUR, ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, 2, color(LIGHT_BROWN), cape(BackAttachmentsME.TAN_FUR, ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, cape(BackAttachmentsME.BLACK_FUR, ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, 3, color(DARK_BROWN), cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, 2, color(LIGHT_BROWN), cape(BackAttachmentsME.CAPE, ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, cape(BackAttachmentsME.CAPE, ALL_COLORS)))
                .add(EquipmentSlot.FEET, Gear.pool()
                    .add(EquipmentItemsME.SHOES)
                    .add(EquipmentItemsME.STURDY_BOOTS))
                .add(EquipmentSlot.MAINHAND, MERCENARY_MAINHAND)
                .add(EquipmentSlot.OFFHAND, MERCENARY_OFFHAND))
            .experience(NpcClass.SOLDIER_XP)
            .routine(NpcRoutines.OUTLAW));

    public static final RegistryKey<NpcClass> CHIEFTAIN = POOL.define("chieftain", NpcClass.builder(RaceRegistry.HUMAN, TexturePresetsRegistry.BRIGAND_CHIEF)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.EREBOR_LEATHER_HELMET, 3, color(DEFAULT))
                    .add(EquipmentItemsME.EREBOR_BRACED_LEATHER_HELMET, 3, color(DEFAULT))
                    .add(EquipmentItemsME.SALLET, 3)
                    .add(EquipmentItemsME.ORCISH_BRACED_HELMET, 3)
                    .add(EquipmentItemsME.KETTLE_HAT_WITH_CLOSED_COIF, 4)
                    .add(EquipmentItemsME.GUNDABAD_SEEKER_HELMET, 2, color(DARK_BROWN))
                    .add(EquipmentItemsME.GUNDABAD_SEEKER_HELMET, 2, color(LIGHT_BROWN))
                    .add(EquipmentItemsME.GUNDABAD_SEEKER_HELMET, colors(ALL_COLORS))
                    .add(EquipmentItemsME.EREBOR_NASAL_LEATHER_HELMET, color(DEFAULT)))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, 3, color(DARK_BROWN), cape(BackAttachmentsME.ORCISH_TAN_FUR_SURCOAT_WITH_BONE, DEFAULT))
                    .add(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, 2, color(LIGHT_BROWN), cape(BackAttachmentsME.ORCISH_TAN_FUR_SURCOAT_WITH_BONE, DEFAULT))
                    .add(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, cape(BackAttachmentsME.ORCISH_BLACK_FUR_SURCOAT_WITH_BONE, DEFAULT))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, 3, color(DARK_BROWN), cape(BackAttachmentsME.ORCISH_TAN_FUR_SURCOAT_WITH_BONE, ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, 2, color(LIGHT_BROWN), cape(BackAttachmentsME.ORCISH_TAN_FUR_SURCOAT_WITH_BONE, ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, cape(BackAttachmentsME.ORCISH_BLACK_FUR_SURCOAT_WITH_BONE, ALL_COLORS)))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.MAIL_SKIRT)
                    .add(EquipmentItemsME.DWARVEN_MAIL_COAT)
                    .add(EquipmentItemsME.ARMING_SKIRT, 3, color(DARK_BROWN), cape(BackAttachmentsME.CAPE, DEFAULT))
                    .add(EquipmentItemsME.ARMING_SKIRT, 2, color(LIGHT_BROWN), cape(BackAttachmentsME.CAPE, DEFAULT))
                    .add(EquipmentItemsME.ARMING_SKIRT, cape(BackAttachmentsME.CLOAK, DEFAULT))
                    .add(EquipmentItemsME.ORCISH_REINFORCED_LEATHER_SKIRT, 3, color(DARK_BROWN), cape(BackAttachmentsME.CAPE, DEFAULT))
                    .add(EquipmentItemsME.ORCISH_REINFORCED_LEATHER_SKIRT, 2, color(LIGHT_BROWN), cape(BackAttachmentsME.CAPE, DEFAULT))
                    .add(EquipmentItemsME.ORCISH_REINFORCED_LEATHER_SKIRT, cape(BackAttachmentsME.CLOAK, DEFAULT))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_LEGGINGS, 3, color(DARK_BROWN), cape(BackAttachmentsME.CAPE, DEFAULT))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_LEGGINGS, 2, color(LIGHT_BROWN), cape(BackAttachmentsME.CAPE, DEFAULT))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_LEGGINGS, cape(BackAttachmentsME.CLOAK, DEFAULT)))
                .add(EquipmentSlot.FEET, Gear.pool()
                    .add(EquipmentItemsME.DWARVEN_REINFORCED_BOOTS)
                    .add(EquipmentItemsME.GONDORIAN_PLATE_BOOTS)
                    .add(EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATED_BOOTS))
                .add(EquipmentSlot.MAINHAND, MERCENARY_MAINHAND)
                .add(EquipmentSlot.OFFHAND, MERCENARY_OFFHAND))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.DAY));
}
