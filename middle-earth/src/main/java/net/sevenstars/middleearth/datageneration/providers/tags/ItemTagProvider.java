package net.sevenstars.middleearth.datageneration.providers.tags;

import net.sevenstars.middleearth.features.farming.FarmingItems;
import net.sevenstars.middleearth.features.smithing.SmithingItems;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagProvider;
import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ShieldItem;
import net.minecraft.item.RangedWeaponItem;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.minecraft.registry.Registries;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.sevenstars.middleearth.block.registration.OreStoneSetRegistryME;
import net.sevenstars.middleearth.features.building.StoneBlockSetRegistryME;
import net.sevenstars.middleearth.features.smithing.datagen.HotMetalsModel;
import net.sevenstars.middleearth.datageneration.content.models.SimpleDyeableItemModel;
import net.sevenstars.middleearth.datageneration.content.tags.*;
import net.sevenstars.middleearth.item.*;
import net.sevenstars.middleearth.utils.ItemTagsME;
import net.sevenstars.middleearth.datageneration.content.loot_tables.CropDrops;
import net.sevenstars.of_beasts_and_wild_things.item.ItemsWT;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class ItemTagProvider extends FabricTagProvider.ItemTagProvider {

    public ItemTagProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void configure(RegistryWrapper.WrapperLookup arg) {
        var bones = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "bones")));
        var feathers = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "feathers")));
        var cloaks = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "cloaks")));
        var warg_food = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "warg_food")));
        var warg_armor = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "warg_armor")));
        var broadhoof_goat_armor = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "broadhoof_goat_armor")));
        var great_horn_armor = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "great_horn_armor")));
        var dyeable = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("dyeable")));
        var chains = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "chains")));
        var troll_weapons = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "troll_weapons")));
        var troll_food = valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "troll_food")));

        var characterHideHair = valueLookupBuilder(ItemTagsME.CHARACTER_HELMET_HIDE_HAIR);
        var characterHideBeard = valueLookupBuilder(ItemTagsME.CHARACTER_HELMET_HIDE_BEARD);
        var characterShowEars = valueLookupBuilder(ItemTagsME.CHARACTER_HELMET_SHOW_EARS);

        TagKey<Item> iron_ores = TagKey.of(RegistryKeys.ITEM, Identifier.of("iron_ores"));
        TagKey<Item> gold_ores = TagKey.of(RegistryKeys.ITEM, Identifier.of("gold_ores"));
        TagKey<Item> copper_ores = TagKey.of(RegistryKeys.ITEM, Identifier.of("copper_ores"));
        TagKey<Item> coal_ores = TagKey.of(RegistryKeys.ITEM, Identifier.of("coal_ores"));

        TagKey<Item> saplings = TagKey.of(RegistryKeys.ITEM, Identifier.of("saplings"));
        TagKey<Item> wooden_slabs = TagKey.of(RegistryKeys.ITEM, Identifier.of("wooden_slabs"));
        TagKey<Item> wooden_vertical_slabs = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "wooden_vertical_slabs"));
        TagKey<Item> wooden_fences = TagKey.of(RegistryKeys.ITEM, Identifier.of( "wooden_fences"));
        TagKey<Item> wooden_stairs = TagKey.of(RegistryKeys.ITEM, Identifier.of("wooden_stairs"));
        TagKey<Item> wooden_doors = TagKey.of(RegistryKeys.ITEM, Identifier.of("wooden_doors"));
        TagKey<Item> wooden_trapdoors = TagKey.of(RegistryKeys.ITEM, Identifier.of("wooden_trapdoors"));
        TagKey<Item> wooden_pressure_plates = TagKey.of(RegistryKeys.ITEM, Identifier.of("wooden_pressure_plates"));
        TagKey<Item> wooden_buttons = TagKey.of(RegistryKeys.ITEM, Identifier.of("wooden_buttons"));
        TagKey<Item> fence_gates = TagKey.of(RegistryKeys.ITEM, Identifier.of("fence_gates"));
        TagKey<Item> logs_that_burn = TagKey.of(RegistryKeys.ITEM, Identifier.of("logs_that_burn"));
        TagKey<Item> stone_crafting_materials = TagKey.of(RegistryKeys.ITEM, Identifier.of("stone_crafting_materials"));
        TagKey<Item> stone_tool_materials = TagKey.of(RegistryKeys.ITEM, Identifier.of("stone_tool_materials"));
        TagKey<Item> leaves = TagKey.of(RegistryKeys.ITEM, Identifier.of("leaves"));

        TagKey<Item> ingot_shaping = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "ingot_shaping"));
        TagKey<Item> nugget_shaping = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "nugget_shaping"));

        TagKey<Item> tin_ores = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "tin_ores"));
        TagKey<Item> lead_ores = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "lead_ores"));
        TagKey<Item> silver_ores = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "silver_ores"));
        TagKey<Item> mithril_ores = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "mithril_ores"));
        TagKey<Item> shingles = TagKey.of(RegistryKeys.ITEM, Identifier.of(MiddleEarth.MOD_ID, "shingles"));

        TagKey<Item> mod_stripped_logs = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("mod_stripped_logs"));
        TagKey<Item> stripped_logs = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "stripped_logs"));
        TagKey<Item> daggers = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("daggers"));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("mod_planks"))).add(Planks.getItemPlanksWithoutVanilla().toArray(new Item[0]));

        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("planks"))).add(Planks.getItemPlanks().toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("wooden_slabs"))).add(Planks.getItemPlanksSlabs().toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("logs"))).add(Logs.getItemLogs().toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("leaves"))).add(LeavesSets.getItemLeaves().toArray(new Item[0]));

        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("axes"))).add(WeaponEnchants.axes.toArray(new Item[0]));
        valueLookupBuilder(daggers).add(WeaponEnchants.daggers.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("swords"))).add(WeaponEnchants.swords.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("spears"))).add(WeaponItemsME.spears.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("spears"))).add(WeaponItemsME.spears.toArray(new Item[0]));
        // Bows, crossbows and shields are registered as weapons too, but melee enchantments don't belong on them
        Item[] meleeWeapons = WeaponEnchants.weapons.stream()
                .filter(item -> !(item instanceof RangedWeaponItem) && !(item instanceof ShieldItem))
                .toArray(Item[]::new);
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/weapon"))).add(meleeWeapons);
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/melee_weapon"))).add(WeaponEnchants.sharpWeapons.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/sweeping"))).add(WeaponEnchants.sharpWeapons.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/sharp_weapon"))).add(WeaponEnchants.sharpWeapons.toArray(new Item[0]));
        // Not melee_weapon, that would add Fire Aspect, Looting and Knockback
        // celerity.json lists the contents of sharp_weapon itself to leave these out
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/sharp_weapon"))).add(WeaponEnchants.daggers.toArray(new Item[0]));

        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/bow"))).add(Bows.bows.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "tools/ranged_weapon"))).add(Bows.bows.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "tools/bow"))).add(Bows.bows.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "tools/bows"))).add(Bows.bows.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/crossbow"))).add(Crossbows.crossbows.toArray(new Item[0]));

        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/durability"))).add(ArmorTags.armors.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/durability"))).add(WeaponEnchants.weapons.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/durability"))).add(SmithingItems.smithingHammers.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/durability"))).add(Crossbows.crossbows.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/vanishing"))).add(ArmorTags.armors.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/vanishing"))).add(WeaponEnchants.weapons.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/vanishing"))).add(SmithingItems.smithingHammers.toArray(new Item[0]));

        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "tools/shields"))).add(WeaponItemsME.shields.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "tools/shield"))).add(WeaponItemsME.shields.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/equippable"))).add(ArmorTags.armors.toArray(new Item[0]));

        ArmorTags.basicArmors.addAll(List.of(new Item[]{Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS}));
        ArmorTags.mediumArmors.addAll(List.of(new Item[]{Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS,
                Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS}));
        ArmorTags.sturdyArmors.addAll(List.of(new Item[]{Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.TURTLE_HELMET}));
        ArmorTags.heavyArmors.addAll(List.of(new Item[]{Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS,
                Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS}));

        ArmorTags.incompleteArmors.addAll(List.of(Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS,
                Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS,
                Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS,
                Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS, Items.TURTLE_HELMET));

        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("minecraft", "enchantable/armor"))).add(ArmorTags.armors.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of( "minecraft", "enchantable/head_armor"))).add(ArmorTags.headArmors.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM,Identifier.of( "minecraft", "enchantable/chest_armor"))).add(ArmorTags.chestArmors.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM,Identifier.of( "minecraft", "enchantable/leg_armor"))).add(ArmorTags.legArmors.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM,Identifier.of( "minecraft", "enchantable/foot_armor"))).add(ArmorTags.footArmors.toArray(new Item[0]));

        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.idFilePath( "enchantable", "basic_armor"))).add(ArmorTags.basicArmors.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.idFilePath( "enchantable", "light_armor"))).add(ArmorTags.lightArmors.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.idFilePath( "enchantable", "medium_armor"))).add(ArmorTags.mediumArmors.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.idFilePath( "enchantable", "sturdy_armor"))).add(ArmorTags.sturdyArmors.toArray(new Item[0]));

        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.idFilePath( "enchantable", "heavy_armor"))).add(ArmorTags.heavyArmors.toArray(new Item[0]));
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.idFilePath( "enchantable", "incomplete_armors"))).add(ArmorTags.incompleteArmors.toArray(new Item[0]));

        ArrayList<Item> upToArmor = (ArrayList<Item>) ArmorTags.basicArmors;
        upToArmor.addAll(ArmorTags.lightArmors);

        ArrayList<Item> lightChest = new ArrayList<>();
        ArrayList<Item> lightLegging = new ArrayList<>();
        for(Item chestItem : EquipmentItemsME.armorPiecesListChestplates) {
            if(upToArmor.contains(chestItem)) {
                lightChest.add(chestItem);
            }
        }
        for(Item legItem : EquipmentItemsME.armorPiecesListLeggings) {
            if(upToArmor.contains(legItem)) {
                lightLegging.add(legItem);
            }
        }
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.idFilePath( "enchantable", "light_chest"))).add(lightChest);
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.idFilePath( "enchantable", "light_leg"))).add(lightLegging);

        upToArmor.addAll(ArmorTags.mediumArmors);

        ArrayList<Item> mediumBoots = new ArrayList<>();
        for(Item bootItem : EquipmentItemsME.armorPiecesListBoots) {
            if(upToArmor.contains(bootItem)) {
                mediumBoots.add(bootItem);
            }
        }
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, MiddleEarth.idFilePath( "enchantable", "medium_foot"))).add(mediumBoots);

        addTagsForOtherMods(daggers);

        warg_food.add(Items.RABBIT);
        warg_food.add(Items.CHICKEN);
        warg_food.add(Items.PORKCHOP);
        warg_food.add(Items.BEEF);
        warg_food.add(Items.MUTTON);
        warg_food.add(FoodItemsME.RAW_HORSE);
        warg_food.add(ItemsWT.RAW_VENISON);

        warg_armor.add(EquipmentItemsME.WARG_MORDOR_PLATE_ARMOR);
        warg_armor.add(EquipmentItemsME.WARG_GUNDABAD_PLATE_ARMOR);
        warg_armor.add(EquipmentItemsME.WARG_ISENGARD_PLATE_ARMOR);
        warg_armor.add(EquipmentItemsME.WARG_MORDOR_MAIL_ARMOR);
        warg_armor.add(EquipmentItemsME.WARG_LEATHER_ARMOR);
        warg_armor.add(EquipmentItemsME.WARG_REINFORCED_LEATHER_ARMOR);

        broadhoof_goat_armor.add(EquipmentItemsME.BROADHOOF_GOAT_PLATE_ARMOR);
        broadhoof_goat_armor.add(EquipmentItemsME.BROADHOOF_GOAT_PADDED_ARMOR);
        broadhoof_goat_armor.add(EquipmentItemsME.BROADHOOF_GOAT_ORNAMENTED_PADDED_ARMOR);

        great_horn_armor.add(EquipmentItemsME.GREAT_HORN_LIGHT_ARMOR);
        great_horn_armor.add(EquipmentItemsME.GREAT_HORN_LIGHT_GRAY_ARMOR);
        great_horn_armor.add(EquipmentItemsME.GREAT_HORN_LIGHT_GREEN_ARMOR);
        great_horn_armor.add(EquipmentItemsME.GREAT_HORN_PLATE_ARMOR);
        great_horn_armor.add(EquipmentItemsME.GREAT_HORN_ORNAMENTED_PLATE_ARMOR);
        great_horn_armor.add(EquipmentItemsME.GREAT_HORN_GREEN_PLATE_ARMOR);

        bones.add(Items.BONE);
        bones.add(ResourceItemsME.DIRTY_BONE);
        bones.add(ResourceItemsME.FANG);

        feathers.add(ItemsWT.SWAN_FEATHER);
        feathers.add(Items.FEATHER);

        EquipmentItemsME.helmetAttachments.forEach(cloaks::add);
        EquipmentItemsME.backAttachments.forEach(cloaks::add);

        dyeable.add(EquipmentItemsME.BROADHOOF_GOAT_PADDED_ARMOR);
        dyeable.add(EquipmentItemsME.BROADHOOF_GOAT_ORNAMENTED_PADDED_ARMOR);

        dyeable.add(EquipmentItemsME.GREAT_HORN_LIGHT_ARMOR);
        dyeable.add(EquipmentItemsME.GREAT_HORN_LIGHT_GRAY_ARMOR);
        dyeable.add(EquipmentItemsME.GREAT_HORN_LIGHT_GREEN_ARMOR);

        chains.add(Items.IRON_CHAIN);
        chains.add(DecorativeBlockRegistryME.BRONZE_CHAIN.asItem());
        chains.add(DecorativeBlockRegistryME.BRONZE_BROAD_CHAIN.asItem());
        chains.add(DecorativeBlockRegistryME.CRUDE_CHAIN.asItem());
        chains.add(DecorativeBlockRegistryME.CRUDE_BROAD_CHAIN.asItem());
        chains.add(DecorativeBlockRegistryME.SPIKY_CHAIN.asItem());

        troll_weapons.add(WeaponItemsME.TROLL_MACE);
        troll_weapons.add(WeaponItemsME.MACE_OF_SAURON);

        troll_food.add(FoodItemsME.RAW_HORSE);
        troll_food.add(FoodItemsME.COOKED_HORSE);
        troll_food.add(ItemsWT.RAW_VENISON);
        troll_food.add(ItemsWT.COOKED_VENISON);
        troll_food.add(FoodItemsME.COOKED_MEAT_SKEWER);
        troll_food.add(Items.PORKCHOP);
        troll_food.add(Items.COOKED_PORKCHOP);
        troll_food.add(Items.MUTTON);
        troll_food.add(Items.COOKED_MUTTON);
        troll_food.add(Items.BEEF);
        troll_food.add(Items.COOKED_BEEF);
        troll_food.add(Items.CHICKEN);
        troll_food.add(Items.COOKED_CHICKEN);
        troll_food.add(Items.ROTTEN_FLESH);
        troll_food.add(Items.MUSHROOM_STEW);
        troll_food.add(Items.BROWN_MUSHROOM);
        troll_food.add(Items.RED_MUSHROOM);

        // SHOW Ears
        characterShowEars.add(EquipmentItemsME.LORIEN_DIADEM);
        characterShowEars.add(EquipmentItemsME.KETTLE_HAT);
        characterShowEars.add(EquipmentItemsME.MORDOR_KETTLE_HAT);
        characterShowEars.add(EquipmentItemsME.RUSTED_MORDOR_KETTLE_HAT);
        characterShowEars.add(EquipmentItemsME.DOL_GULDUR_JAILER_COLLAR);
        characterShowEars.add(EquipmentItemsME.WEATHERED_DOL_GULDUR_JAILER_COLLAR);

        characterShowEars.add(EquipmentItemsME.MORIA_GOBLIN_MANDIBLE_HELMET);
        characterShowEars.add(EquipmentItemsME.MORIA_GOBLIN_SCREECHER_HELMET);
        characterShowEars.add(EquipmentItemsME.MORIA_GOBLIN_CAPTAIN_HELMET);

        // HIDE Hairs
        characterHideHair.add(EquipmentItemsME.MAIL_COIF);
        characterHideHair.add(EquipmentItemsME.CLOSED_MAIL_COIF);

        characterHideHair.add(EquipmentItemsME.HOOD);
        characterHideHair.add(EquipmentItemsME.TALL_HOOD);
        characterHideHair.add(EquipmentItemsME.TAN_FUR_HOOD);
        characterHideHair.add(EquipmentItemsME.BLACK_FUR_HOOD);
        characterHideHair.add(EquipmentItemsME.GRAY_FUR_HOOD);
        characterHideHair.add(EquipmentItemsME.BROWN_FUR_HOOD);
        characterHideHair.add(EquipmentItemsME.WHITE_FUR_HOOD);

        characterHideHair.add(EquipmentItemsME.ELVEN_MAIL_COIF);
        characterHideHair.add(EquipmentItemsME.LORIEN_MAIL_COIF_DIADEM);

        characterHideHair.add(EquipmentItemsME.DWARVEN_MAIL_COIF);
        characterHideHair.add(EquipmentItemsME.EREBOR_MAIL_COIF);
        characterHideHair.add(EquipmentItemsME.EREBOR_GILDED_MAIL_COIF);

        characterHideHair.add(EquipmentItemsME.ORCISH_MAIL_COIF);
        characterHideHair.add(EquipmentItemsME.RUSTED_ORCISH_MAIL_COIF);

        // HIDE Beards
        characterHideBeard.add(EquipmentItemsME.CLOSED_MAIL_COIF);
        characterHideBeard.add(EquipmentItemsME.KETTLE_HAT_WITH_CLOSED_COIF);

        for (OreStoneSetRegistryME.OreRockSet set : OreStoneSetRegistryME.sets) {
            if(set.coal_ore() != null) {
                valueLookupBuilder(coal_ores)
                        .add(set.coal_ore().asItem());
            }
            if(set.copper_ore() != null) {
                valueLookupBuilder(copper_ores)
                        .add(set.copper_ore().asItem());
            }
            if(set.tin_ore() != null) {
                valueLookupBuilder(tin_ores)
                        .add(set.tin_ore().asItem());
            }
            if(set.lead_ore() != null) {
                valueLookupBuilder(lead_ores)
                        .add(set.lead_ore().asItem());
            }
            if(set.silver_ore() != null) {
                valueLookupBuilder(silver_ores)
                        .add(set.silver_ore().asItem());
            }
            if(set.gold_ore() != null) {
                valueLookupBuilder(gold_ores)
                        .add(set.gold_ore().asItem());
            }
            if(set.iron_ore() != null) {
                valueLookupBuilder(iron_ores)
                        .add(set.iron_ore().asItem());
            }
            if(set.mithril_ore() != null) {
                valueLookupBuilder(mithril_ores)
                        .add(set.mithril_ore().asItem());
            }
        }

        // Warg armor has a tinted icon, but no texture that shows a dye on the warg
        List<Item> wargArmors = List.of(EquipmentItemsME.WARG_LEATHER_ARMOR, EquipmentItemsME.WARG_REINFORCED_LEATHER_ARMOR, EquipmentItemsME.WARG_MORDOR_MAIL_ARMOR);
        SimpleDyeableItemModel.items.stream().filter(item -> !wargArmors.contains(item)).forEach(dyeable::add);

        WoodenSlabs.woodenSlabs.forEach(block -> {
            valueLookupBuilder(wooden_slabs).add(block.asItem());
        });

        WoodenVerticalSlabs.woodenVericalSlabs.forEach(block -> {
            valueLookupBuilder(wooden_vertical_slabs).add(block.asItem());
        });

        Fences.fences.forEach(block -> {
            valueLookupBuilder(wooden_fences).add(block.asItem());
        });

        WoodenVariants.stairs.forEach(block -> {
            valueLookupBuilder(wooden_stairs).add(block.asItem());
        });

        WoodenVariants.doors.forEach(block -> {
            valueLookupBuilder(wooden_doors).add(block.asItem());
        });

        WoodenVariants.trapdoors.forEach(block -> {
            valueLookupBuilder(wooden_trapdoors).add(block.asItem());
        });

        WoodenVariants.pressurePlates.forEach(block -> {
            valueLookupBuilder(wooden_pressure_plates).add(block.asItem());
        });

        Buttons.woodButtons.forEach(block -> {
            valueLookupBuilder(wooden_buttons).add(block.asItem());
        });

        FenceGates.fenceGates.forEach(block -> {
            valueLookupBuilder(fence_gates).add(block.asItem());
        });
        valueLookupBuilder(fence_gates).add(DecorativeBlockRegistryME.LARGE_BEECH_FENCE_GATE.asItem());
        valueLookupBuilder(fence_gates).add(DecorativeBlockRegistryME.SIMPLE_LARCH_GATE.asItem());

        ModdedStrippedLogs.strippedLogs.forEach(block -> {
            valueLookupBuilder(mod_stripped_logs).add(block.asItem());
        });

        ModdedStrippedLogs.strippedLogs.forEach(block -> {
            valueLookupBuilder(stripped_logs).add(block.asItem());
        });

        Shingles.shingles.forEach(block -> {
            valueLookupBuilder(shingles).add(block.asItem());
        });

        Saplings.saplings.forEach(sapling -> {
            valueLookupBuilder(saplings).add(sapling.asItem());
        });

        LogsThatBurn.logsThatBurn.forEach(log -> {
            valueLookupBuilder(logs_that_burn).add(log.asItem());
        });

        HotMetalsModel.ingots.forEach(ingot -> {
            valueLookupBuilder(ingot_shaping).add(ingot);
        });

        HotMetalsModel.nuggets.forEach(nugget -> {
            valueLookupBuilder(nugget_shaping).add(nugget);
        });

        StoneBlockSetRegistryME.stoneSetsList.forEach(stone -> {
            if(stone.cobblestoneBlocks != null) {
                valueLookupBuilder(stone_crafting_materials).add(stone.cobblestoneBlocks.base().asItem());
                valueLookupBuilder(stone_tool_materials).add(stone.cobblestoneBlocks.base().asItem());
            }
        });
        valueLookupBuilder(stone_crafting_materials).add(Blocks.BLACKSTONE.asItem());
        valueLookupBuilder(stone_tool_materials).add(Blocks.BLACKSTONE.asItem());
    }

    // Farmer's Delight and others look for these
    private void addTagsForOtherMods(TagKey<Item> daggers) {
        TagKey<Item> knives = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "tools/knife"));

        valueLookupBuilder(knives).addTag(daggers);
        valueLookupBuilder(ConventionalItemTags.TOOLS).addTag(knives);
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("farmersdelight", "tools/knives"))).addTag(daggers);
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "foods/tomato"))).add(FoodItemsME.TOMATO);
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "foods/onion"))).add(FarmingItems.ONION);
        valueLookupBuilder(TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "foods/leafy_green"))).add(FoodItemsME.LETTUCE);
        valueLookupBuilder(ConventionalItemTags.VEGETABLE_FOODS).add(FoodItemsME.TOMATO, FarmingItems.ONION, FoodItemsME.LETTUCE,
                FarmingItems.LEEK, FarmingItems.GARLIC, FoodItemsME.CUCUMBER, FoodItemsME.BELL_PEPPER);

        CropDrops.crops.forEach(crop -> {
            String name = Registries.ITEM.getId(crop.fruit).getPath();
            TagKey<Item> crops = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "crops/" + name));
            valueLookupBuilder(crops).add(crop.fruit);
            valueLookupBuilder(ConventionalItemTags.CROPS).addTag(crops);
            // Garlic, leek and onion are planted themselves
            if (crop.seeds == crop.fruit) return;
            TagKey<Item> seeds = TagKey.of(RegistryKeys.ITEM, Identifier.of("c", "seeds/" + name));
            valueLookupBuilder(seeds).add(crop.seeds);
            valueLookupBuilder(ConventionalItemTags.SEEDS).addTag(seeds);
        });
    }
}
