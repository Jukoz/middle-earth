package net.sevenstars.middleearth.features.npcs.classes.pools;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcRoutines;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.GearPool;
import net.sevenstars.middleearth.features.npcs.classes.data.Mount;
import net.sevenstars.middleearth.item.EquipmentItemsME;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.WeaponItemsME;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.registries.content.races.RaceRegistry;
import net.sevenstars.middleearth.features.npcs.texturepresets.TexturePresetsRegistry;

import java.util.List;

import static net.sevenstars.middleearth.features.npcs.classes.data.GearLook.*;

public class GoblinTownNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.GOBLIN_TOWN);

    private static final int BROWN = 0x61554e;
    private static final int BROWN_GOBLIN = 7628899;
    private static final List<Integer> ALL_COLORS = List.of( BROWN, ORC_DARK_BROWN );

    private static final GearPool LEGS = Gear.pool()
        .add(EquipmentItemsME.GOBLIN_TOWN_LEATHER_SKIRT, colors(ALL_COLORS))
        .add(EquipmentItemsME.GOBLIN_TOWN_LOINCLOTH, colors(ALL_COLORS))
        .add(EquipmentItemsME.ORCISH_LEATHER_SKIRT, colors(ALL_COLORS));

    private static final GearPool FEET = Gear.pool()
        .add(EquipmentItemsME.GOBLIN_TOWN_SANDALS, 4)
        .add(EquipmentItemsME.ORCISH_SANDALS, 3)
        .add(EquipmentItemsME.ORCISH_BROWN_FUR_BOOTS)
        .add(EquipmentItemsME.ORCISH_TAN_FUR_BOOTS)
        .add(EquipmentItemsME.ORCISH_BLACK_FUR_BOOTS);

    private static final GearPool CHEST = Gear.pool()
        .add(EquipmentItemsME.GOBLIN_TOWN_REINFORCED_CARAPACE, 4)
        .add(EquipmentItemsME.GOBLIN_TOWN_BONE_STRAP, 2)
        .add(EquipmentItemsME.GOBLIN_TOWN_RIBCAGE, 2)
        .add(EquipmentItemsME.GOBLIN_TOWN_BONE_SCALE_COAT, 2)
        .add(EquipmentItemsME.GOBLIN_TOWN_CARAPACE_HARNESS, 2)
        .add(EquipmentItemsME.ORCISH_LEATHER_STRAP, colors(ALL_COLORS))
        .add(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, colors(ALL_COLORS));

    private static final GearPool OFFHAND = Gear.pool()
        .add(WeaponItemsME.GOBLIN_TOWN_WOODEN_SHIELD)
        .add(WeaponItemsME.GOBLIN_TOWN_BONE_SHIELD)
        .add(WeaponItemsME.GOBLIN_TOWN_BONE_WOODEN_SHIELD)
        .add(WeaponItemsME.GOBLIN_TOWN_LEATHER_WOODEN_SHIELD)
        .none();

    public static final RegistryKey<NpcClass> GOBLIN = POOL.define("goblin", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.GOBLIN_TOWN_GOBLIN)
            .gear(Gear.builder()
                .none(EquipmentSlot.HEAD)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .none(12)
                    .add(EquipmentItemsME.GOBLIN_TOWN_BONE_STRAP, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.GOBLIN_TOWN_BONE_STRAP, List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_SHOULDERS, BROWN_GOBLIN)), colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.GOBLIN_TOWN_LOINCLOTH, colors(ALL_COLORS))
                    .add(EquipmentItemsME.GOBLIN_TOWN_LEATHER_SKIRT, colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_STRIP_LEATHER_SKIRT, colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_LEATHER_SKIRT, colors(ALL_COLORS)))
                .add(EquipmentSlot.FEET, Gear.pool()
                    .none(9)
                    .add(EquipmentItemsME.GOBLIN_TOWN_SANDALS, 4)
                    .add(EquipmentItemsME.ORCISH_SANDALS, 3)
                    .add(EquipmentItemsME.ORCISH_BROWN_FUR_BOOTS)
                    .add(EquipmentItemsME.ORCISH_TAN_FUR_BOOTS)
                    .add(EquipmentItemsME.ORCISH_BLACK_FUR_BOOTS))
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.BONE_SPEAR, 2)
                    .add(Items.WOODEN_SPEAR, 2)
                    .add(Items.STONE_SPEAR, 2)
                    .add(WeaponItemsME.BONE_CLEAVER, 2)
                    .add(WeaponItemsME.BONE_SHANK, 2)
                    .add(WeaponItemsME.BONE_AXE, 2))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .none(4)
                    .add(WeaponItemsME.GOBLIN_TOWN_BONE_SHIELD)))
            .experience(NpcClass.CIVILIAN_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> SCOUT = POOL.define("scout", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.GOBLIN_TOWN_GOBLIN)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(2)
                    .add(EquipmentItemsME.COOKING_POT_HELMET)
                    .add(EquipmentItemsME.GOBLIN_TOWN_CAP)
                    .add(EquipmentItemsME.GOBLIN_TOWN_SKULL_CAP)
                    .add(EquipmentItemsME.GOBLIN_TOWN_BONE_MANDIBLE_CAP)
                    .add(EquipmentItemsME.GOBLIN_TOWN_CROSSBONES_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GOBLIN_TOWN_BONE_STRAP, 2)
                    .add(EquipmentItemsME.GOBLIN_TOWN_RIBCAGE, 2)
                    .add(EquipmentItemsME.GOBLIN_TOWN_BONE_SCALE_COAT, 2)
                    .add(EquipmentItemsME.GOBLIN_TOWN_CARAPACE_HARNESS, 2)
                    .add(EquipmentItemsME.ORCISH_LEATHER_STRAP, colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, LEGS)
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GOBLIN_TOWN_BOW, 6)
                    .add(WeaponItemsME.GOBLIN_CROSSBOW, 3)
                    .add(WeaponItemsME.ORCISH_BOW)))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> WARRIOR = POOL.define("warrior", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.GOBLIN_TOWN_WARRIOR)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(2)
                    .add(EquipmentItemsME.GOBLIN_TOWN_TUNNELER_HELMET, 2)
                    .add(EquipmentItemsME.GOBLIN_TOWN_NASAL_HELMET, 2)
                    .add(EquipmentItemsME.COOKING_POT_HELMET)
                    .add(EquipmentItemsME.GOBLIN_TOWN_CAP)
                    .add(EquipmentItemsME.GOBLIN_TOWN_SKULL_CAP)
                    .add(EquipmentItemsME.GOBLIN_TOWN_BONE_MANDIBLE_CAP)
                    .add(EquipmentItemsME.GOBLIN_TOWN_CROSSBONES_HELMET))
                .add(EquipmentSlot.CHEST, CHEST)
                .add(EquipmentSlot.LEGS, LEGS)
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GOBLIN_TOWN_SPEAR, 3)
                    .add(WeaponItemsME.GOBLIN_TOWN_FALCHION, 3)
                    .add(WeaponItemsME.GOBLIN_TOWN_SHANK)
                    .add(WeaponItemsME.GOBLIN_TOWN_AXE, 4)
                    .add(WeaponItemsME.CRUDE_SPEAR, 3)
                    .add(WeaponItemsME.CRUDE_FALCHION, 3)
                    .add(WeaponItemsME.CRUDE_LONGBLADE, 2)
                    .add(WeaponItemsME.CRUDE_DAGGER)
                    .add(ToolItemsME.CRUDE_AXE)
                    .add(WeaponItemsME.BONE_SPEAR)
                    .add(WeaponItemsME.BONE_CLEAVER)
                    .add(WeaponItemsME.BONE_SHANK)
                    .add(WeaponItemsME.BONE_AXE))
                .add(EquipmentSlot.OFFHAND, OFFHAND))
            .experience(NpcClass.SOLDIER_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> RIDER = POOL.define("rider", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.GOBLIN_TOWN_WARRIOR)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.GOBLIN_TOWN_SKULL_CAP)
                    .add(EquipmentItemsME.GOBLIN_TOWN_BONE_MANDIBLE_CAP)
                    .add(EquipmentItemsME.GOBLIN_TOWN_MANDIBLE_HELMET))
                .add(EquipmentSlot.CHEST, CHEST)
                .add(EquipmentSlot.LEGS, LEGS)
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GOBLIN_TOWN_SPEAR, 5)
                    .add(WeaponItemsME.GOBLIN_TOWN_FALCHION, 3)
                    .add(WeaponItemsME.GOBLIN_TOWN_AXE, 2)
                    .add(WeaponItemsME.CRUDE_SPEAR, 3)
                    .add(WeaponItemsME.CRUDE_FALCHION, 3)
                    .add(WeaponItemsME.CRUDE_LONGBLADE, 2)
                    .add(WeaponItemsME.BONE_SPEAR)
                    .add(WeaponItemsME.BONE_CLEAVER)
                    .add(WeaponItemsME.BONE_AXE))
                .add(EquipmentSlot.OFFHAND, OFFHAND))
            .mount(Mount.of(EntitiesME.WARG).armor(EquipmentItemsME.WARG_REINFORCED_LEATHER_ARMOR))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> VETERAN = POOL.define("veteran", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.GOBLIN_TOWN_BRUTE)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.GOBLIN_TOWN_SKULKER_GUARD_HELMET)
                    .add(EquipmentItemsME.GOBLIN_TOWN_HEAVY_NASAL_HELMET)
                    .add(EquipmentItemsME.GOBLIN_TOWN_MANDIBLE_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GOBLIN_TOWN_CRUDE_SCALE_CHESTPLATE)
                    .add(EquipmentItemsME.GOBLIN_TOWN_BELLY_PLATE))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_MAIL_COAT)
                    .add(EquipmentItemsME.GOBLIN_TOWN_LOINCLOTH, colors(ALL_COLORS)))
                .add(EquipmentSlot.FEET, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_BROWN_FUR_BOOTS)
                    .add(EquipmentItemsME.ORCISH_TAN_FUR_BOOTS)
                    .add(EquipmentItemsME.ORCISH_BLACK_FUR_BOOTS))
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GOBLIN_TOWN_SCIMITAR, 5)
                    .add(WeaponItemsME.GOBLIN_TOWN_SPEAR, 4)
                    .add(WeaponItemsME.GOBLIN_TOWN_FALCHION, 3)
                    .add(WeaponItemsME.GOBLIN_TOWN_AXE, 2))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.GOBLIN_TOWN_HEAVY_SHIELD, 4)
                    .add(WeaponItemsME.GOBLIN_TOWN_BONE_WOODEN_SHIELD)))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());
}
