package net.sevenstars.middleearth.features.npcs.classes.pools;

import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.entity.EntitiesME;
import net.sevenstars.middleearth.features.npcs.classes.NpcClass;
import net.sevenstars.middleearth.features.npcs.classes.NpcClassPool;
import net.sevenstars.middleearth.features.npcs.classes.NpcRoutines;
import net.sevenstars.middleearth.resources.datas.attributes.AttributeRoll;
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


public class WildGoblinNpcClassPool {
    public static final NpcClassPool POOL = new NpcClassPool(FactionRegistry.WILD_GOBLINS);


    private static final List<GearLook> CAPES = List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_SHOULDERS, ORC_DARK_BROWN));

    private static final GearPool HEAD = Gear.pool()
        .none(3)
        .add(EquipmentItemsME.ORCISH_HELMET, 6)
        .add(EquipmentItemsME.ORCISH_BRACED_HELMET, 3)
        .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF, 3)
        .add(EquipmentItemsME.ORCISH_MAIL_COIF, 2)
        .add(EquipmentItemsME.RUSTED_MORDOR_KETTLE_HAT)
        .add(EquipmentItemsME.RUSTED_MORDOR_KETTLE_HAT_WITH_COIF)
        .add(EquipmentItemsME.RUSTED_MORDOR_HELMET);

    private static final GearPool LEGS = Gear.pool()
        .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COAT, color(ORC_DARK_BROWN))
        .add(EquipmentItemsME.RUSTED_ORCISH_REINFORCED_LEATHER_SKIRT, color(ORC_DARK_BROWN))
        .add(EquipmentItemsME.ORCISH_LEATHER_SKIRT, color(ORC_DARK_BROWN));

    public static final RegistryKey<NpcClass> GATHERER = POOL.define("gatherer", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.WILD_GOBLIN_WEAK)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(3)
                    .add(EquipmentItemsME.LEATHER_SKULLCAP, 3, color(ORC_DARK_BROWN))
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF, 2))
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_LEATHER_STRAP, color(ORC_DARK_BROWN))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_STRAP, CAPES, color(ORC_DARK_BROWN))
                    .addEach(EquipmentItemsME.GUNDABAD_BONE_PAULDRON, List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_LONG_CAPE), cape(BackAttachmentsME.CAPE, ORC_DARK_BROWN)), color(ORC_DARK_BROWN))
                    .add(EquipmentItemsME.ORCISH_CAPE, color(ORC_DARK_BROWN)))
                .add(EquipmentSlot.LEGS, Gear.pool().addOrcLegs(List.of(ORC_DARK_BROWN)))
                .add(EquipmentSlot.FEET, EquipmentItemsME.ORCISH_SANDALS, color(ORC_DARK_BROWN))
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.CRUDE_DAGGER, 2)
                    .add(WeaponItemsME.ORC_KNIFE, 2)))
            .experience(NpcClass.CIVILIAN_XP)
            .routine(NpcRoutines.OUTLAW)
            .shunningSun());

    public static final RegistryKey<NpcClass> SCOUT = POOL.define("scout", NpcClass.builder(RaceRegistry.GOBLIN, TexturePresetsRegistry.WILD_GOBLIN_WEAK)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, HEAD)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, color(ORC_DARK_BROWN))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, CAPES, color(ORC_DARK_BROWN))
                    .add(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, color(ORC_DARK_BROWN))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, CAPES, color(ORC_DARK_BROWN)))
                .add(EquipmentSlot.LEGS, LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.ORCISH_BROWN_FUR_BOOTS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.ORCISH_BOW, 4)
                    .add(WeaponItemsME.GUNDABAD_BOW)))
            .experience(NpcClass.MILITIA_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> RIDER = POOL.define("rider", NpcClass.builder(RaceRegistry.ORC, TexturePresetsRegistry.WILD_GOBLIN_WARRIOR)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, EquipmentItemsME.DOL_GULDUR_JAILER_COLLAR)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_HAUBERK)
                    .add(EquipmentItemsME.RUSTED_ORCISH_MAIL_SHIRT)
                    .add(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, color(ORC_DARK_BROWN)))
                .add(EquipmentSlot.LEGS, LEGS)
                .add(EquipmentSlot.FEET, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_BLACK_FUR_BOOTS)
                    .add(EquipmentItemsME.ORCISH_BROWN_FUR_BOOTS)
                    .add(EquipmentItemsME.ORCISH_TAN_FUR_BOOTS))
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(DecorativeBlockRegistryME.CRUDE_CHAIN, 4)
                    .add(WeaponItemsME.CRUDE_SPEAR))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(Items.STICK, 2)
                    .add(Items.BONE, 3)
                    .none(2)))
            .attributes(
                    AttributeRoll.between(EntityAttributes.MOVEMENT_SPEED, 0.25, 0.30),
                    AttributeRoll.of(EntityAttributes.MAX_HEALTH, 22),
                    AttributeRoll.between(EntityAttributes.ARMOR, 5, 10)
            )
            .mount(Mount.of(EntitiesME.CAVE_TROLL)
                    .passenger(SCOUT, 0.75f)
                    .passenger(SCOUT, 0.75f))
            .experience(NpcClass.KNIGHT_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> WARRIOR = POOL.define("warrior", NpcClass.builder(RaceRegistry.ORC, TexturePresetsRegistry.WILD_GOBLIN_WARRIOR)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, HEAD)
                .add(EquipmentSlot.CHEST, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, color(ORC_DARK_BROWN))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_CHESTPLATE, CAPES, color(ORC_DARK_BROWN))
                    .add(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, color(ORC_DARK_BROWN))
                    .addEach(EquipmentItemsME.ORCISH_LEATHER_SCALE_VEST, CAPES, color(ORC_DARK_BROWN))
                    .add(EquipmentItemsME.GUNDABAD_BONE_PAULDRON, color(ORC_DARK_BROWN))
                    .addEach(EquipmentItemsME.GUNDABAD_BONE_PAULDRON, List.of(cape(BackAttachmentsME.ORCISH_CAPE), cape(BackAttachmentsME.ORCISH_LONG_CAPE)), color(ORC_DARK_BROWN)))
                .add(EquipmentSlot.LEGS, LEGS)
                .add(EquipmentSlot.FEET, EquipmentItemsME.ORCISH_BRACED_SANDALS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.CRUDE_SPEAR, 4)
                    .add(ToolItemsME.CRUDE_AXE, 3)
                    .add(WeaponItemsME.CRUDE_DAGGER, 2)
                    .add(WeaponItemsME.ORC_KNIFE, 2)
                    .add(WeaponItemsME.CRUDE_FALCHION))
                .add(EquipmentSlot.OFFHAND, Gear.pool()
                    .add(WeaponItemsME.MORDOR_WOODEN_SHIELD, 2)
                    .add(WeaponItemsME.ORC_KNIFE)
                    .none(3)))
            .experience(NpcClass.SOLDIER_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());

    public static final RegistryKey<NpcClass> BRUTE = POOL.define("brute", NpcClass.builder(RaceRegistry.URUK, TexturePresetsRegistry.WILD_GOBLIN_BRUTE)
            .gear(Gear.builder()
                .add(EquipmentSlot.HEAD, Gear.pool()
                    .none(3)
                    .add(EquipmentItemsME.ORCISH_HELMET, 3)
                    .add(EquipmentItemsME.ORCISH_BRACED_HELMET, 2)
                    .add(EquipmentItemsME.COOKING_POT_HELMET))
                .add(EquipmentSlot.LEGS, Gear.pool()
                    .add(EquipmentItemsME.ORCISH_LEATHER_SKIRT, color(ORC_DARK_BROWN))
                    .add(EquipmentItemsME.ORCISH_STRIP_LEATHER_SKIRT, color(ORC_DARK_BROWN)))
                .add(EquipmentSlot.FEET, EquipmentItemsME.ORCISH_SANDALS)
                .add(EquipmentSlot.MAINHAND, Gear.pool()
                    .add(WeaponItemsME.BONE_AXE, 2)
                    .add(WeaponItemsME.BONE_SCIMITAR)
                    .add(WeaponItemsME.BONE_CLEAVER)))
            .attributes(
                    AttributeRoll.between(EntityAttributes.SCALE, 0.85, 0.91),
                    AttributeRoll.between(EntityAttributes.MOVEMENT_SPEED, 0.25, 0.30),
                    AttributeRoll.of(EntityAttributes.MAX_HEALTH, 28),
                    AttributeRoll.of(EntityAttributes.ATTACK_DAMAGE, 2).modifier(MiddleEarth.id("brute_attack_damage_buff"), 1.35, EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            )
            .experience(NpcClass.VETERAN_XP)
            .routine(NpcRoutines.SHIFTS)
            .shunningSun());
}
