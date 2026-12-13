package net.sevenstars.middleearth.features.npcs.classes.pools;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcRoutines;
import net.sevenstars.middleearth.features.npcs.classes.data.Gear;
import net.sevenstars.middleearth.features.npcs.classes.data.GearLook;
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

public class GundabadNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD);

    private static final int DARK_PURPLE = 0x3c3135;
    private static final List<Integer> ALL_COLORS = List.of( DARK_PURPLE, ORC_DARK_BROWN );

    private static final List<GearLook> CAPES = List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_SHOULDERS, ALL_COLORS));

    private static final GearPool ORC_LEGS = Gear.pool().addOrcLegs(ALL_COLORS);

    private static final GearPool GOBLIN_OFFHAND = Gear.pool()
        .add(WeaponItemsME.GUNDABAD_WOODEN_SHIELD)
        .none(3);

    private static final GearPool SCALE_CHEST = Gear.pool()
        .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, colors(ALL_COLORS))
        .addEach(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, CAPES, colors(ALL_COLORS))
        .add(EquipmentItemsME.GUNDABAD_MAIL_HAUBERK)
        .addEach(EquipmentItemsME.GUNDABAD_MAIL_HAUBERK, CAPES)
        .add(EquipmentItemsME.GUNDABAD_BONE_PAULDRON, colors(ALL_COLORS))
        .addEach(EquipmentItemsME.GUNDABAD_BONE_PAULDRON, CAPES, colors(ALL_COLORS));

    private static final GearPool LEGGINGS_LEGS = Gear.pool()
        .add(EquipmentItemsME.GUNDABAD_LEATHER_LEGGINGS, colors(ALL_COLORS))
        .addOrcLegs(ALL_COLORS);

    private static final GearPool FEET = Gear.pool()
        .add(EquipmentItemsME.ORCISH_SANDALS)
        .add(EquipmentItemsME.GUNDABAD_LACED_BOOTS, colors(ALL_COLORS));

    private static final GearPool WARRIOR_OFFHAND = Gear.pool()
        .add(WeaponItemsME.GUNDABAD_WOODEN_SHIELD)
        .add(WeaponItemsME.GUNDABAD_PAINTED_WOODEN_SHIELD)
        .add(WeaponItemsME.GUNDABAD_PEAKS_PAINTED_WOODEN_SHIELD)
        .add(WeaponItemsME.GUNDABAD_GREAT_EYE_PAINTED_WOODEN_SHIELD)
        .none(2);

    private static final GearPool WARRIOR_MAINHAND = Gear.pool()
        .add(WeaponItemsME.GUNDABAD_SPEAR, 4)
        .add(WeaponItemsME.GUNDABAD_FALCHION, 3)
        .add(WeaponItemsME.GUNDABAD_AXE, 3)
        .add(WeaponItemsME.GUNDABAD_ELITE_BATTLEAXE)
        .add(WeaponItemsME.GUNDABAD_ELITE_CLEAVER);

    public static final RegistryKey<NpcClass> GOBLIN = POOL.define("goblin", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.GUNDABAD_GOBLIN)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(3)
                    .add(EquipmentItemsME.HOOD, colors(ALL_COLORS))
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GUNDABAD_BONE_PAULDRON, 2)
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT)
                    .add(EquipmentItemsME.ORCISH_LEATHER_STRAP, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_STRAP, CAPES, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_CAPE, colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, ORC_LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.ORCISH_SANDALS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.CRUDE_SPEAR, 3)
                    .add(WeaponItemsME.CRUDE_DAGGER, 2)
                    .add(WeaponItemsME.ORC_KNIFE, 2)
                    .add(WeaponItemsME.CRUDE_FALCHION))
                .add(EquipmentSlot.OFFHAND, GOBLIN_OFFHAND))
            .experience(NpcClass.CIVILIAN_XP)
            .routine(NpcRoutines.OUTLAW)
            .shunningSun());

    public static final RegistryKey<NpcClass> MILITIA = POOL.define("militia", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.GUNDABAD_GOBLIN)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(3)
                    .add(EquipmentItemsME.GUNDABAD_SKULLCAP_HELMET, 4, colors(ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_SEEKER_HELMET, 3, colors(ALL_COLORS))
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF)
                    .add(EquipmentItemsME.GUNDABAD_MAIL_COIF))
                .add(EquipmentSlot.CHEST, SCALE_CHEST)
                .add(EquipmentSlot.LEGS, LEGGINGS_LEGS)
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GUNDABAD_SPEAR, 4)
                    .add(WeaponItemsME.GUNDABAD_FALCHION, 3)
                    .add(WeaponItemsME.GUNDABAD_SHANK, 2)
                    .add(WeaponItemsME.ORC_KNIFE, 2)
                    .add(WeaponItemsME.ORC_SPEAR)
                    .add(WeaponItemsME.CRUDE_FALCHION)
                    .add(ToolItemsME.CRUDE_AXE))
                .add(EquipmentSlot.OFFHAND, WARRIOR_OFFHAND))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> SCOUT = POOL.define("scout", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.GUNDABAD_GOBLIN)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(8)
                    .add(EquipmentItemsME.GUNDABAD_SKULLCAP_HELMET, 4, colors(ALL_COLORS))
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF)
                    .add(EquipmentItemsME.GUNDABAD_MAIL_COIF)
                    .add(EquipmentItemsME.HOOD, colors(ALL_COLORS)))
                .add(EquipmentSlot.CHEST, SCALE_CHEST)
                .add(EquipmentSlot.LEGS, LEGGINGS_LEGS)
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GUNDABAD_BOW, 2)
                    .add(WeaponItemsME.ORCISH_BOW)))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> RIDER = POOL.define("rider", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.GUNDABAD_GOBLIN)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(3)
                    .add(EquipmentItemsME.HOOD, colors(ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_SEEKER_HELMET, 3)
                    .add(EquipmentItemsME.GUNDABAD_SKULLCAP_HELMET)
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, 2)
                    .add(EquipmentItemsME.ORCISH_LEATHER_STRAP, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_STRAP, CAPES, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_LONG_CAPE), cape(BackAttachmentsME.CAPE, ALL_COLORS), cape(BackAttachmentsME.ORCISH_SHOULDERS, ALL_COLORS)), colors(ALL_COLORS))
                    .add(EquipmentItemsME.ORCISH_CAPE, colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, ORC_LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GUNDABAD_LACED_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.CRUDE_SPEAR, 4)
                    .add(WeaponItemsME.CRUDE_DAGGER, 2)
                    .add(WeaponItemsME.ORC_KNIFE, 2)
                    .add(WeaponItemsME.CRUDE_FALCHION))
                .add(EquipmentSlot.OFFHAND, GOBLIN_OFFHAND))
            .mount(Mount.of(EntitiesME.WARG).armor(EquipmentItemsME.WARG_GUNDABAD_PLATE_ARMOR))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> WARRIOR = POOL.define("warrior", NpcClass.builder(RaceRegistry.ORC, TexturePresetsRegistry.GUNDABAD_HOBGOBLIN)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.GUNDABAD_SOLDIER_HELMET, 4)
                    .add(EquipmentItemsME.GUNDABAD_SCREECHER_HELMET, 4)
                    .add(EquipmentItemsME.GUNDABAD_SKULLCAP_HELMET, 4, colors(ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_SEEKER_HELMET, 3, colors(ALL_COLORS)))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GUNDABAD_REINFORCED_LEATHER_SCALE_COAT, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.GUNDABAD_REINFORCED_LEATHER_SCALE_COAT, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_REINFORCED_LEATHER_VEST, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.GUNDABAD_REINFORCED_LEATHER_VEST, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, CAPES, colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, LEGGINGS_LEGS)
                .add(EquipmentSlot.FEET, FEET)
                .add(EquipmentSlot.MAINHAND, WARRIOR_MAINHAND)
                .add(EquipmentSlot.OFFHAND, WARRIOR_OFFHAND))
            .experience(NpcClass.SOLDIER_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> VETERAN = POOL.define("veteran", NpcClass.builder(RaceRegistry.URUK, TexturePresetsRegistry.GUNDABAD_HOBGOBLIN)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATE_LONG_HORN_HELMET, 4, colors(ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_SOLDIER_HELMET, 2)
                    .add(EquipmentItemsME.GUNDABAD_SCREECHER_HELMET, 2)
                    .add(EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATE_SMALL_HORN_HELMET, 2))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATE_CHESTPLATE)
                    .addEach(EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATE_CHESTPLATE, CAPES)
                    .add(EquipmentItemsME.GUNDABAD_REINFORCED_LEATHER_SCALE_COAT, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.GUNDABAD_REINFORCED_LEATHER_SCALE_COAT, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_REINFORCED_LEATHER_VEST, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.GUNDABAD_REINFORCED_LEATHER_VEST, CAPES, colors(ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, colors(ALL_COLORS))
                    .addEach(EquipmentItemsME.GUNDABAD_LEATHER_SCALE_COAT, CAPES, colors(ALL_COLORS)))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.GUNDABAD_HOBGOBLIN_MAIL_COAT)
                    .add(EquipmentItemsME.GUNDABAD_LEATHER_LEGGINGS, colors(ALL_COLORS))
                    .add(EquipmentItemsME.GUNDABAD_MAIL_COAT))
                .add(EquipmentSlot.FEET, Gear.pool()
                    .add(EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATED_BOOTS)
                    .add(EquipmentItemsME.GUNDABAD_LACED_BOOTS, colors(ALL_COLORS)))
                .add(EquipmentSlot.MAINHAND, WARRIOR_MAINHAND)
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.GUNDABAD_HEAVY_SHIELD)
                    .add(WeaponItemsME.GUNDABAD_REINFORCED_SHIELD)))
            .experience(NpcClass.VETERAN_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> LEADER = POOL.define("leader", NpcClass.builder(RaceRegistry.URUK, TexturePresetsRegistry.GUNDABAD_HOBGOBLIN)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .add(EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATE_LARGE_CREST_HELMET)
                    .add(EquipmentItemsME.GUNDABAD_CAPTAIN_HELMET)
                    .add(EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATE_CRESTED_HELMET))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATE_CHESTPLATE)
                    .add(EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATE_CHESTPLATE, cape(BackAttachmentsME.ORCISH_CAPE)))
                .add(EquipmentSlot.LEGS, EquipmentItemsME.GUNDABAD_HOBGOBLIN_MAIL_COAT)
                .add(EquipmentSlot.FEET, EquipmentItemsME.GUNDABAD_HOBGOBLIN_PLATED_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.GUNDABAD_ELITE_BATTLEAXE, 4)
                    .add(WeaponItemsME.GUNDABAD_ELITE_SCIMITAR, 3)
                    .add(WeaponItemsME.GUNDABAD_ELITE_SPEAR, 2)
                    .add(WeaponItemsME.GUNDABAD_ELITE_CLEAVER, 2)
                    .add(WeaponItemsME.GUNDABAD_FALCHION))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.GUNDABAD_HEAVY_SHIELD)
                    .add(WeaponItemsME.GUNDABAD_REINFORCED_SHIELD)
                    .none(2)))
            .experience(NpcClass.LEADER_XP)
            .routine(NpcRoutines.DAY)
            .shunningSun());
}
