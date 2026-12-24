package net.sevenstars.middleearth.utils;

import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

public class ItemTagsME {
    //TODO actually gen the tags
    public static TagKey<Item> REPAIRS_STRAW_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_straw_armor"));
    public static TagKey<Item> REPAIRS_WOOL_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_wool_armor"));
    public static TagKey<Item> REPAIRS_BONE_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_bone_armor"));
    public static TagKey<Item> REPAIRS_FUR_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_fur_armor"));
    public static TagKey<Item> REPAIRS_FABRIC_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_fabric_armor"));
    public static TagKey<Item> REPAIRS_BRONZE_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_bronze_armor"));
    public static TagKey<Item> REPAIRS_CRUDE_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_crude_armor"));
    public static TagKey<Item> REPAIRS_STEEL_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_steel_armor"));
    public static TagKey<Item> REPAIRS_KHAZAD_STEEL_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_khazad_steel_armor"));
    public static TagKey<Item> REPAIRS_EDHEL_STEEL_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_edhel_steel_armor"));
    // left empty: broken relic armour is only mended by reforging it at the artisan table
    public static TagKey<Item> REPAIRS_BROKEN_RELIC_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_broken_relic_armor"));
    // broken relic arms carry no weapon or shield components, so remains tell them apart by these
    public static TagKey<Item> BROKEN_RELIC_WEAPONS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("broken_relic_weapons"));
    public static TagKey<Item> BROKEN_RELIC_SHIELDS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("broken_relic_shields"));
    public static TagKey<Item> REPAIRS_BURZUM_STEEL_ARMOR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("repairs_burzum_steel_armor"));

    public static TagKey<Item> BONE_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("bone_tool_materials"));
    public static TagKey<Item> COPPER_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("copper_tool_materials"));
    public static TagKey<Item> BRONZE_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("bronze_tool_materials"));
    public static TagKey<Item> BRASS_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("brass_tool_materials"));
    public static TagKey<Item> CRUDE_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("crude_tool_materials"));
    public static TagKey<Item> STEEL_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("steel_tool_materials"));
    public static TagKey<Item> KHAZAD_STEEL_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("khazad_steel_tool_materials"));
    public static TagKey<Item> EDHEL_STEEL_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("edhel_steel_tool_materials"));
    public static TagKey<Item> BURZUM_STEEL_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("burzum_steel_tool_materials"));
    public static TagKey<Item> MITHRIL_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("mithril_tool_materials"));

    public static TagKey<Item> SPIDER_TOOL_MATERIALS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("spider_tool_materials"));

    public static TagKey<Item> EARLY_CHISELS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("early_chisels"));
    public static TagKey<Item> MID_CHISELS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("mid_chisels"));
    public static TagKey<Item> LATE_CHISELS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("late_chisels"));
    public static TagKey<Item> INSCRIPTION_CATALYSTS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("inscription_catalysts"));

    public static TagKey<Item> BOW = TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/bow"));
    public static TagKey<Item> CROSSBOW = TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/crossbow"));
    // What npcs shoot with. Anything else in hand is for melee
    public static TagKey<Item> NPC_RANGED_WEAPONS = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "npc_ranged_weapons"));

    public static TagKey<Item> ELK_FOOD = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("elk_food"));
    public static TagKey<Item> MUSHROOMS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("mushrooms"));
    public static TagKey<Item> BONES = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("bones"));
    public static TagKey<Item> DIRT = TagKey.of(RegistryKeys.ITEM, Identifier.of("dirt"));
    public static TagKey<Item> SACKS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("sacks"));

    public static TagKey<Item> HORSE_ARMORS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("horse_armor"));
    public static TagKey<Item> WARG_ARMORS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("warg_armor"));

    public static TagKey<Item> CHARACTER_HELMET_SHOW_EARS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("character_helmet_should_show_ears"));
    public static TagKey<Item> CHARACTER_HELMET_HIDE_HAIR = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("character_helmet_should_hide_hair"));
    public static TagKey<Item> CHARACTER_HELMET_HIDE_BEARD = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("character_helmet_should_hide_beard"));
}
