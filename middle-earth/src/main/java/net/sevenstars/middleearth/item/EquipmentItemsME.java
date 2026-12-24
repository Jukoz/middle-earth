package net.sevenstars.middleearth.item;

import net.sevenstars.middleearth.common.registration.RegistrationLists;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.DyedColorComponent;
import net.minecraft.item.Item;
import net.minecraft.item.equipment.ArmorMaterial;
import net.minecraft.item.equipment.EquipmentType;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Rarity;
import net.sevenstars.middleearth.item.utils.RelicSettings;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockRegistryME;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.datageneration.content.models.SimpleDyeableItemModel;
import net.sevenstars.middleearth.datageneration.content.tags.ArmorTags;
import net.sevenstars.middleearth.item.dataComponents.ArmorTierDataComponent;
import net.sevenstars.middleearth.item.dataComponents.BackAttachmentDataComponent;
import net.sevenstars.middleearth.item.dataComponents.CooldownDataComponent;
import net.sevenstars.middleearth.item.dataComponents.FactionDataComponent;
import net.sevenstars.middleearth.item.dataComponents.HelmetAttachmentDataComponent;
import net.sevenstars.middleearth.item.items.armor.*;
import net.sevenstars.middleearth.item.items.armor.artefact.CustomArtefactHelmetItem;
import net.sevenstars.middleearth.item.items.weapons.utils.ArtefactUtils;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import net.sevenstars.middleearth.item.utils.ItemSettingsME;
import net.sevenstars.middleearth.item.utils.armor.ArmorMaterialsME;
import net.sevenstars.middleearth.item.utils.armor.ExtendedArmorMaterial;
import net.sevenstars.middleearth.item.utils.armor.backAttachments.BackAttachmentsME;
import net.sevenstars.middleearth.item.utils.armor.helmetAttachments.HelmetAttachmentsME;
import net.sevenstars.middleearth.registries.RegistryAliasesME;
import net.sevenstars.middleearth.registries.content.factions.FactionRegistry;
import net.sevenstars.middleearth.resources.datas.factions.Faction;


import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

public class EquipmentItemsME {

    /**
     * Middle-earth mod Equipment Items, armors, capes, hoods registry
     */

    public static List<Item> armorPiecesListHelmets = new ArrayList<>();
    public static List<Item> armorPiecesListChestplates = new ArrayList<>();
    public static List<Item> armorPiecesListLeggings = new ArrayList<>();
    public static List<Item> armorPiecesListBoots = new ArrayList<>();

    public static List<Item> backAttachments = new ArrayList<>();
    public static List<Item> helmetAttachments = new ArrayList<>();

    private static final int CLOTH_GREY = 0x524F47;
    private static final int ORCISH_LEATHER = 0x4A3C34;
    private static final int GUNDABAD_DARK = 0x3C3135;
    private static final int GAMBESON_CREAM = 0xE8CB9B;
    private static final int MORDOR_RED = 0x4F251D;
    private static final int LONGBEARD_LEATHER = 0x5A3E38;
    private static final int LEATHER_BROWN = 0xFFA06540;
    private static final int MORIA_RED = 0x441E17;
    private static final int WOODLAND_GREEN = 0x4A5110;
    private static final int DOL_GULDUR_DARK = 0x3D3232;
    private static final int DALISH_PURPLE = 0x6F5597;
    private static final int EREBOR_LEATHER = 0x6C4F3E;
    private static final int EREBOR_BLUE = 0x38435F;
    private static final int ELVEN_BLUE = 0x495264;
    private static final int DWARVEN_BEIGE = 0xB0967B;
    private static final int EGLADIL_PURPLE = 0x564469;

    //region GENERIC
    //Hoods
    public static final Item HOOD = registerDyeableHelmetAttachment("hood",
            ArmorMaterialsME.FABRIC_T0, HelmetAttachmentsME.HOOD, dyed(CLOTH_GREY));
    public static final Item TALL_HOOD = registerDyeableHelmetAttachment("tall_hood",
            ArmorMaterialsME.FABRIC_T0, HelmetAttachmentsME.TALL_HOOD, dyed(CLOTH_GREY));

    public static final Item BLACK_FUR_HOOD = registerDyeableHelmetAttachment("black_fur_hood",
            ArmorMaterialsME.FUR_T0, HelmetAttachmentsME.BLACK_FUR_HOOD, dyed(CLOTH_GREY));
    public static final Item BROWN_FUR_HOOD = registerDyeableHelmetAttachment("brown_fur_hood",
            ArmorMaterialsME.FUR_T0, HelmetAttachmentsME.BROWN_FUR_HOOD, dyed(CLOTH_GREY));
    public static final Item GRAY_FUR_HOOD = registerDyeableHelmetAttachment("gray_fur_hood",
            ArmorMaterialsME.FUR_T0, HelmetAttachmentsME.GRAY_FUR_HOOD, dyed(CLOTH_GREY));
    public static final Item TAN_FUR_HOOD = registerDyeableHelmetAttachment("tan_fur_hood",
            ArmorMaterialsME.FUR_T0, HelmetAttachmentsME.TAN_FUR_HOOD, dyed(CLOTH_GREY));
    public static final Item WHITE_FUR_HOOD = registerDyeableHelmetAttachment("white_fur_hood",
            ArmorMaterialsME.FUR_T0, HelmetAttachmentsME.WHITE_FUR_HOOD, dyed(CLOTH_GREY));

    //capes
    public static final Item CAPE = registerDyeableBackAttachment("cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.CAPE, dyed(CLOTH_GREY));
    public static final Item SHOULDER_CAPE_LEFT = registerDyeableBackAttachment("shoulder_cape_left",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.SHOULDER_CAPE_LEFT, dyed(CLOTH_GREY));
    public static final Item SHOULDER_CAPE_RIGHT = registerDyeableBackAttachment("shoulder_cape_right",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.SHOULDER_CAPE_RIGHT, dyed(CLOTH_GREY));
    public static final Item SURCOAT = registerDyeableBackAttachment("surcoat",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.SURCOAT, dyed(CLOTH_GREY));
    public static final Item CLOAK = registerDyeableBackAttachment("cloak",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.CLOAK, dyed(CLOTH_GREY));
    public static final Item WANDERER_ROBES = registerDyeableBackAttachment("wanderer_robes",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.WANDERER_ROBES, dyed(CLOTH_GREY));

    public static final Item LEAF_CAPE = registerBackAttachment("leaf_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.LEAF_CAPE, new Item.Settings());
    public static final Item LEAF_LITTER_CAPE = registerBackAttachment("leaf_litter_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.LEAF_LITTER_CAPE, new Item.Settings());
    public static final Item MIRK_LEAF_CAPE = registerBackAttachment("mirk_leaf_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.MIRK_LEAF_CAPE, new Item.Settings());
    public static final Item MIRK_BARK_CAPE = registerBackAttachment("mirk_bark_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.MIRK_BARK_CAPE, new Item.Settings());
    public static final Item AUTUMN_LEAF_CAPE = registerBackAttachment("autumn_leaf_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.AUTUMN_LEAF_CAPE, new Item.Settings());


    public static final Item BLACK_FUR_CLOAK = registerDyeableBackAttachment("black_fur_cloak",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.BLACK_FUR_CLOAK, dyed(CLOTH_GREY));
    public static final Item BROWN_FUR_CLOAK = registerDyeableBackAttachment("brown_fur_cloak",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.BROWN_FUR_CLOAK, dyed(CLOTH_GREY));
    public static final Item GRAY_FUR_CLOAK = registerDyeableBackAttachment("gray_fur_cloak",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.GRAY_FUR_CLOAK, dyed(CLOTH_GREY));
    public static final Item TAN_FUR_CLOAK = registerDyeableBackAttachment("tan_fur_cloak",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.TAN_FUR_CLOAK, dyed(CLOTH_GREY));
    public static final Item WHITE_FUR_CLOAK = registerDyeableBackAttachment("white_fur_cloak",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.WHITE_FUR_CLOAK, dyed(CLOTH_GREY));

    public static final Item BLACK_FUR = registerBackAttachment("black_fur",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.BLACK_FUR, new Item.Settings());
    public static final Item BROWN_FUR = registerBackAttachment("brown_fur",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.BROWN_FUR, new Item.Settings());
    public static final Item GRAY_FUR = registerBackAttachment("gray_fur",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.GRAY_FUR, new Item.Settings());
    public static final Item TAN_FUR = registerBackAttachment("tan_fur",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.TAN_FUR, new Item.Settings());
    public static final Item WHITE_FUR = registerBackAttachment("white_fur",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.WHITE_FUR, new Item.Settings());

    // Gaurhoth pelt: the werewolves' hide, the set that passes for one of them in Taur-nu-Fuin
    public static final Item GAURHOTH_PELT = registerGeneratedItem("gaurhoth_pelt", Item::new, new Item.Settings());
    public static final Item GAURHOTH_HOOD = registerHelmetAttachment("gaurhoth_hood",
            ArmorMaterialsME.FUR_T0, HelmetAttachmentsME.GAURHOTH_HOOD, new Item.Settings());
    public static final Item GAURHOTH_CLOAK = registerBackAttachment("gaurhoth_cloak",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.GAURHOTH_CLOAK, new Item.Settings());
    public static final Item GAURHOTH_PELT_JERKIN = registerArmorPiece("gaurhoth_pelt_jerkin",
            CustomChestplateItem::new, ArmorMaterialsME.GAURHOTH_PELT, new Item.Settings());
    public static final Item GAURHOTH_PELT_LEGGINGS = registerArmorPiece("gaurhoth_pelt_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.GAURHOTH_PELT, new Item.Settings());
    public static final Item GAURHOTH_PELT_BOOTS = registerArmorPiece("gaurhoth_pelt_boots",
            CustomBootsItem::new, ArmorMaterialsME.GAURHOTH_PELT, new Item.Settings());

    public static final Item BAGGY_HAT = registerCustomModelArmorPiece("baggy_hat",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T1, new Item.Settings());
    public static final Item CHAPERON = registerCustomModelArmorPiece("chaperon",
            CustomHelmetItem::new, ArmorMaterialsME.FABRIC_T1, new Item.Settings());

    public static final Item GLASSES = registerCustomModelArmorPiece("glasses",
            CustomHelmetItem::new, ArmorMaterialsME.BRONZE_T1, new Item.Settings());
    public static final Item DWARVEN_MONOCLE = registerCustomModelArmorPiece("dwarven_monocle",
            CustomHelmetItem::new, ArmorMaterialsME.BRONZE_T1, new Item.Settings());

    public static final Item STRAW_HAT = registerCustomModelArmorPiece("straw_hat",
            CustomHelmetItem::new, ArmorMaterialsME.STRAW_T1, new Item.Settings());

    public static final Item WOVEN_HAT = registerCustomModelArmorPiece("woven_hat",
            CustomHelmetItem::new, ArmorMaterialsME.WOOL_T1, new Item.Settings());

    public static final Item BYCOCKET = registerDyeableArmorPiece("bycocket",
            CustomHelmetItem::new, ArmorMaterialsME.WOOL_T1, dyed(LEATHER_BROWN));

    public static final Item BEEKEEPER_MASK = registerDyeableArmorPiece("beekeeper_mask",
            CustomHelmetItem::new, ArmorMaterialsME.STRAW_T1, dyed(0xAB9C54));

    public static final Item WANDERER_HAT = registerDyeableCustomModelArmorPiece("wanderer_hat",
            CustomHelmetItem::new, ArmorMaterialsME.FABRIC_T1, dyed(CLOTH_GREY));

    public static final Item ARMING_COAT = registerDyeableArmorPiece("arming_coat",
            CustomChestplateItem::new, ArmorMaterialsME.FABRIC_T1, dyed(GAMBESON_CREAM));

    public static final Item ARMING_SKIRT = registerDyeableArmorPiece("arming_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.FABRIC_T1, dyed(GAMBESON_CREAM));

    public static final Item SHOES = registerArmorPiece("shoes",
            CustomBootsItem::new, ArmorMaterialsME.FABRIC_T1, new Item.Settings());

    public static final Item WORK_SHOES = registerArmorPiece("work_shoes",
            CustomBootsItem::new, ArmorMaterialsME.FABRIC_T1, new Item.Settings());

    public static final Item LEATHER_SKULLCAP = registerDyeableArmorPiece("leather_skullcap",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, dyed(LEATHER_BROWN));

    public static final Item GAMBESON_CAP = registerDyeableArmorPiece("gambeson_cap",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, dyed(GAMBESON_CREAM));
    public static final Item GAMBESON_COWL = registerDyeableArmorPiece("gambeson_cowl",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, dyed(GAMBESON_CREAM));
    public static final Item KETTLE_HAT = registerCustomModelArmorPiece("kettle_hat",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T2, new Item.Settings());


    public static final Item BLACKSMITH_APRON = registerArmorPiece("blacksmith_apron",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, new Item.Settings());

    public static final Item GAMBESON = registerDyeableArmorPiece("gambeson",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(GAMBESON_CREAM));

    public static final Item LEATHER_VEST = registerDyeableArmorPiece("leather_vest",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(LEATHER_BROWN));

    public static final Item LEATHER_SCALE_VEST = registerDyeableArmorPiece("leather_scale_vest",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(LEATHER_BROWN));

    public static final Item STURDY_BOOTS = registerArmorPiece("sturdy_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, new Item.Settings());
    public static final Item TRAVELLING_BOOTS = registerArmorPiece("travelling_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, new Item.Settings());
    public static final Item HIGH_CUT_BOOTS = registerArmorPiece("high_cut_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, new Item.Settings());

    public static final Item COOKING_POT_HELMET = registerCustomModelArmorPiece("cooking_pot_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item MAIL_COIF = registerArmorPiece("mail_coif",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item CLOSED_MAIL_COIF = registerArmorPiece("closed_mail_coif",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item KETTLE_HAT_WITH_COIF = registerCustomModelArmorPiece("kettle_hat_with_coif",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item KETTLE_HAT_WITH_CLOSED_COIF = registerCustomModelArmorPiece("kettle_hat_with_closed_coif",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item OPEN_FACE_HELMET = registerArmorPiece("open_face_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item WINGED_HELMET = registerCustomModelArmorPiece("winged_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item MAIL_HAUBERK = registerArmorPiece("mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item MAIL_SHIRT = registerArmorPiece("mail_shirt",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item MAIL_SKIRT = registerArmorPiece("mail_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item SALLET = registerCustomModelArmorPiece("sallet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T4, new Item.Settings());
    //endregion

    //region HOBBITS
    public static final Item SHIRRIFF_HAT = registerDyeableCustomModelArmorPiece("shirriff_hat",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T1, dyed(0x347E34));
    //endregion

    //region MEN
    //region GONDOR
    public static final Item GONDORIAN_BOOTS = registerArmorPiece("gondorian_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_CABASSET_HELMET = registerCustomModelArmorPiece("gondorian_cabasset_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_MAIL_HAUBERK = registerArmorPiece("gondorian_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_TABBARD = registerArmorPiece("gondorian_tabbard",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_LEATHER_CUIRASS = registerDyeableArmorPiece("gondorian_leather_cuirass",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, dyed(LEATHER_BROWN, FactionRegistry.GONDOR));
    public static final Item GONDORIAN_LEATHER_CHESTPLATE = registerDyeableArmorPiece("gondorian_leather_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, dyed(LEATHER_BROWN, FactionRegistry.GONDOR));

    public static final Item GONDORIAN_MAIL_COAT = registerArmorPiece("gondorian_mail_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_SOLDIER_HELMET = registerCustomModelArmorPiece("gondorian_soldier_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_SOLDIER_CHESTPLATE = registerArmorPiece("gondorian_soldier_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_PLATE_HELMET = registerCustomModelArmorPiece("gondorian_plate_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_PLATE_CHESTPLATE = registerCustomModelArmorPiece("gondorian_plate_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_PLATE_LEGGINGS = registerArmorPiece("gondorian_plate_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_PLATE_BOOTS = registerArmorPiece("gondorian_plate_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_CAPTAIN_HELMET = registerCustomModelArmorPiece("gondorian_captain_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_KINGS_GUARD_HELMET = registerCustomModelArmorPiece("gondorian_kings_guard_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_KINGS_GUARD_CHESTKPLATE = registerCustomModelArmorPiece("gondorian_kings_guard_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.GONDORIAN_KINGS_GUARD_CAPE)));
    public static final Item GONDORIAN_KINGS_GUARD_LEGGINGS = registerArmorPiece("gondorian_kings_guard_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_KINGS_GUARD_BOOTS = registerArmorPiece("gondorian_kings_guard_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_CITADEL_GUARD_HELMET = registerCustomModelArmorPiece("gondorian_citadel_guard_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR)
                    .component(DataComponentTypesME.HELMET_ATTACHMENT_DATA, HelmetAttachmentDataComponent.newHelmetAttachmentwithState(true, HelmetAttachmentsME.GONDORIAN_CITADEL_GUARD_HOOD)));
    public static final Item GONDORIAN_CITADEL_GUARD_CHESTPLATE = registerArmorPiece("gondorian_citadel_guard_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.GONDORIAN_CITADEL_GUARD_CAPE)));
    public static final Item GONDORIAN_CITADEL_GUARD_LEGGINGS = registerArmorPiece("gondorian_citadel_guard_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_CITADEL_GUARD_BOOTS = registerArmorPiece("gondorian_citadel_guard_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_FOUNTAIN_GUARD_HELMET = registerCustomModelArmorPiece("gondorian_fountain_guard_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_FOUNTAIN_GUARD_CHESTPLATE = registerCustomModelArmorPiece("gondorian_fountain_guard_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.GONDORIAN_FOUNTAIN_GUARD_CAPE)));
    public static final Item GONDORIAN_FOUNTAIN_GUARD_LEGGINGS = registerArmorPiece("gondorian_fountain_guard_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_FOUNTAIN_GUARD_BOOTS = registerArmorPiece("gondorian_fountain_guard_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_CITADEL_GUARD_HOOD = registerHelmetAttachment("gondorian_citadel_guard_hood",
            (settings) -> new HelmetAttachmentItem(settings, ArmorMaterialsME.FABRIC_T0), new Item.Settings()
                    .component(DataComponentTypesME.HELMET_ATTACHMENT_DATA, HelmetAttachmentDataComponent.newHelmetAttachmentwithState(true, HelmetAttachmentsME.GONDORIAN_CITADEL_GUARD_HOOD))
                    .component(DataComponentTypesME.FACTION_DATA, new FactionDataComponent(FactionRegistry.GONDOR)));

    public static final Item GONDORIAN_CAPTAIN_CAPE = registerBackAttachment("gondorian_captain_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.GONDORIAN_CAPTAIN_CAPE, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_HERO_CAPE = registerBackAttachment("gondorian_hero_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.GONDORIAN_HERO_CAPE, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_KINGS_GUARD_CAPE = registerBackAttachment("gondorian_kings_guard_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.GONDORIAN_KINGS_GUARD_CAPE, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_CITADEL_GUARD_CAPE = registerBackAttachment("gondorian_citadel_guard_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.GONDORIAN_CITADEL_GUARD_CAPE, faction(FactionRegistry.GONDOR));
    public static final Item GONDORIAN_FOUNTAIN_GUARD_CAPE = registerBackAttachment("gondorian_fountain_guard_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.GONDORIAN_FOUNTAIN_GUARD_CAPE, faction(FactionRegistry.GONDOR));

    public static final Item GONDORIAN_HORSE_ARMOR = registerGeneratedItem("gondorian_horse_armor",
            Item::new, mountArmor(ItemSettingsME::horseArmor, ArmorMaterialsME.GONDORIAN_HORSE_ARMOR, FactionRegistry.GONDOR));
    //endregion

    //region ROHAN
    public static final Item ROHIRRIC_REINFORCED_COAT = registerDyeableArmorPiece("rohirric_reinforced_coat",
            CustomChestplateItem::new, ArmorMaterialsME.FABRIC_T1, dyed(GAMBESON_CREAM, FactionRegistry.ROHAN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.ROHIRRIC_CAPE)));
    
    public static final Item ROHIRRIC_LEATHER_HELMET = registerArmorPiece("rohirric_leather_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.ROHAN));
    public static final Item ROHIRRIC_REINFORCED_LEATHER_HELMET = registerCustomModelArmorPiece("rohirric_reinforced_leather_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.ROHAN));
    public static final Item ROHIRRIC_ORNAMENTED_LEATHER_HELMET = registerArmorPiece("rohirric_ornamented_leather_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.ROHAN));

    public static final Item ROHIRRIC_LEATHER_VEST = registerDyeableArmorPiece("rohirric_leather_vest",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(GAMBESON_CREAM, FactionRegistry.ROHAN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.ROHIRRIC_CAPE))
                    .component(DataComponentTypesME.FACTION_DATA, new FactionDataComponent(FactionRegistry.ROHAN)));
    public static final Item ROHIRRIC_LEATHER_SCALE_VEST = registerDyeableArmorPiece("rohirric_leather_scale_vest",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(GAMBESON_CREAM, FactionRegistry.ROHAN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.ROHIRRIC_CAPE)));
    public static final Item ROHIRRIC_GAMBESON = registerDyeableArmorPiece("rohirric_gambeson",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(GAMBESON_CREAM, FactionRegistry.ROHAN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.ROHIRRIC_CAPE)));

    public static final Item ROHIRRIC_MILITIA_HELMET = registerArmorPiece("rohirric_militia_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.ROHAN));
    public static final Item ROHIRRIC_BRACED_MILITIA_HELMET = registerCustomModelArmorPiece("rohirric_braced_militia_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.ROHAN));
    public static final Item ROHIRRIC_REINFORCED_MILITIA_HELMET = registerArmorPiece("rohirric_reinforced_militia_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.ROHAN));
    public static final Item ROHIRRIC_ORNAMENTED_MILITIA_HELMET = registerCustomModelArmorPiece("rohirric_ornamented_militia_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.ROHAN));

    public static final Item ROHIRRIC_REINFORCED_LEATHER_VEST = registerDyeableArmorPiece("rohirric_reinforced_leather_vest",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, dyed(GAMBESON_CREAM, FactionRegistry.ROHAN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.ROHIRRIC_CAPE)));
    public static final Item ROHIRRIC_BRACED_MAIL_SHIRT = registerDyeableArmorPiece("rohirric_braced_mail_shirt",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, dyed(GAMBESON_CREAM, FactionRegistry.ROHAN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.ROHIRRIC_CAPE)));

    public static final Item ROHIRRIC_REINFORCED_LEATHER_SCALE_VEST = registerArmorPiece("rohirric_reinforced_leather_scale_vest",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.ROHAN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.ROHIRRIC_CAPE)));

    public static final Item ROHIRRIC_SOLDIER_HELMET = registerArmorPiece("rohirric_soldier_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.ROHAN));
    public static final Item ROHIRRIC_ORNAMENTED_SOLDIER_HELMET = registerCustomModelArmorPiece("rohirric_ornamented_soldier_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.ROHAN));

    public static final Item ROHIRRIC_ROYAL_GUARD_HELMET = registerCustomModelArmorPiece("rohirric_royal_guard_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.ROHAN));

    public static final Item ROHIRRIC_SCALE_HAUBERK = registerArmorPiece("rohirric_scale_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.ROHAN));
    public static final Item ROHIRRIC_ORNAMENTED_SCALE_HAUBERK = registerArmorPiece("rohirric_ornamented_scale_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.ROHAN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.ROHIRRIC_ROYAL_GUARD_CAPE)));

    public static final Item ROHIRRIC_SCALE_JACKET = registerArmorPiece("rohirric_scale_jacket",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.ROHAN));

    public static final Item EORLING_MARSHAL_HELMET = registerCustomModelArmorPiece("eorling_marshal_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ROHAN));
    public static final Item EORLING_MARSHAL_CHESTPLATE = registerArmorPiece("eorling_marshal_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ROHAN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.EORLING_MARSHAL_CAPE)));
    public static final Item EORLING_MARSHAL_LEGGINGS = registerArmorPiece("eorling_marshal_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ROHAN));
    public static final Item EORLING_MARSHAL_BOOTS = registerArmorPiece("eorling_marshal_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ROHAN));

    public static final Item HORSE_LORD_HELMET = registerCustomModelArmorPiece("horse_lord_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ROHAN));
    public static final Item HORSE_LORD_CHESTPLATE = registerArmorPiece("horse_lord_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ROHAN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.HORSE_LORD_CAPE)));
    public static final Item HORSE_LORD_LEGGINGS = registerArmorPiece("horse_lord_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ROHAN));
    public static final Item HORSE_LORD_BOOTS = registerArmorPiece("horse_lord_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ROHAN));

    public static final Item ROHIRRIC_CAPE = registerBackAttachment("rohirric_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.ROHIRRIC_CAPE, faction(FactionRegistry.ROHAN));
    public static final Item ROHIRRIC_ROYAL_GUARD_CAPE = registerBackAttachment("rohirric_royal_guard_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.ROHIRRIC_ROYAL_GUARD_CAPE, faction(FactionRegistry.ROHAN));
    public static final Item EORLING_MARSHAL_CAPE = registerBackAttachment("eorling_marshal_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.EORLING_MARSHAL_CAPE, faction(FactionRegistry.ROHAN));
    public static final Item HORSE_LORD_CAPE = registerBackAttachment("horse_lord_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.HORSE_LORD_CAPE, faction(FactionRegistry.ROHAN));

    public static final Item ROHIRRIC_HORSE_ARMOR = registerGeneratedItem("rohirric_horse_armor",
            Item::new, mountArmor(ItemSettingsME::horseArmor, ArmorMaterialsME.ROHIRRIC_HORSE_ARMOR, FactionRegistry.ROHAN));
    //endregion

    //region DALE
    public static final Item DALISH_ARMING_COAT_BLACK_FUR = registerDyeableArmorPiece("dalish_arming_coat_black_fur",
            CustomChestplateItem::new, ArmorMaterialsME.FABRIC_T1, dyed(DALISH_PURPLE, FactionRegistry.DALE));
    public static final Item DALISH_ARMING_COAT_BROWN_FUR = registerDyeableArmorPiece("dalish_arming_coat_brown_fur",
            CustomChestplateItem::new, ArmorMaterialsME.FABRIC_T1, dyed(DALISH_PURPLE, FactionRegistry.DALE));
    public static final Item DALISH_ARMING_COAT_TAN_FUR = registerDyeableArmorPiece("dalish_arming_coat_tan_fur",
            CustomChestplateItem::new, ArmorMaterialsME.FABRIC_T1, dyed(DALISH_PURPLE, FactionRegistry.DALE));
    public static final Item DALISH_HEYDAY_ARMING_COAT = registerArmorPiece("dalish_heyday_arming_coat",
            CustomChestplateItem::new, ArmorMaterialsME.FABRIC_T1, faction(FactionRegistry.DALE));

    public static final Item DALISH_BOOTS = registerArmorPiece("dalish_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.DALE));

    public static final Item DALISH_HELMET = registerCustomModelArmorPiece("dalish_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.DALE));
    public static final Item DALISH_HELMET_BLACK_FUR = registerCustomModelArmorPiece("dalish_helmet_black_fur",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.DALE));
    public static final Item DALISH_HELMET_BROWN_FUR = registerCustomModelArmorPiece("dalish_helmet_brown_fur",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.DALE));
    public static final Item DALISH_HELMET_TAN_FUR = registerCustomModelArmorPiece("dalish_helmet_tan_fur",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.DALE));

    public static final Item DALISH_MAIL_HAUBERK = registerArmorPiece("dalish_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.DALE));

    public static final Item DALISH_MAIL_COAT = registerArmorPiece("dalish_mail_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.DALE));

    public static final Item DALISH_BURGONET = registerCustomModelArmorPiece("dalish_burgonet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.DALE));

    public static final Item DALISH_SCALE_HAUBERK = registerArmorPiece("dalish_scale_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.DALE));

    public static final Item DALISH_HEYDAY_HELMET = registerCustomModelArmorPiece("dalish_heyday_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.DALE));
    public static final Item DALISH_HEYDAY_CHESTPLATE = registerArmorPiece("dalish_heyday_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.DALE)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.DALISH_HEYDAY_CLOAK)));
    public static final Item DALISH_HEYDAY_MAIL_COAT = registerArmorPiece("dalish_heyday_mail_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.DALE));
    public static final Item DALISH_HEYDAY_BOOTS = registerArmorPiece("dalish_heyday_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T4, faction(FactionRegistry.DALE));

    public static final Item BARDING_SOLDIER_HELMET = registerCustomModelArmorPiece("barding_soldier_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.DALE));
    public static final Item BARDING_SOLDIER_CHESTPLATE = registerArmorPiece("barding_soldier_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.DALE));
    public static final Item BARDING_MAIL_SKIRT = registerArmorPiece("barding_mail_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.DALE));
    public static final Item BARDING_PLATED_BOOTS = registerArmorPiece("barding_plated_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.DALE));

    public static final Item BARDING_SERGEANT_HELMET = registerCustomModelArmorPiece("barding_sergeant_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.DALE));
    public static final Item BARDING_SERGEANT_CHESTPLATE = registerArmorPiece("barding_sergeant_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.DALE)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.BARDING_SERGEANT_CAPE)));

    public static final Item BARDING_SURCOAT = registerBackAttachment("barding_surcoat",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.BARDING_SURCOAT, faction(FactionRegistry.DALE));
    public static final Item DALISH_HEYDAY_CLOAK = registerBackAttachment("dalish_heyday_cloak",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.DALISH_HEYDAY_CLOAK, faction(FactionRegistry.DALE));
    public static final Item BARDING_SERGEANT_CAPE = registerBackAttachment("barding_sergeant_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.BARDING_SERGEANT_CAPE, faction(FactionRegistry.DALE));

    public static final Item DALISH_HORSE_ARMOR = registerGeneratedItem("dalish_horse_armor",
            Item::new, mountArmor(ItemSettingsME::horseArmor, ArmorMaterialsME.DALISH_HORSE_ARMOR, FactionRegistry.DALE));
    //endregion

    //endregion

    //region DWARVES

    //region GENERIC
    public static final Item DWARVEN_MINER_HELMET = registerDyeableCustomModelArmorPiece("dwarven_miner_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, dyed(EREBOR_LEATHER));

    public static final Item DWARVEN_GAMBESON = registerDyeableArmorPiece("dwarven_gambeson",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(DWARVEN_BEIGE));

    public static final Item DWARVEN_MAIL_COIF = registerArmorPiece("dwarven_mail_coif",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item DWARVEN_MAIL_HAUBERK = registerArmorPiece("dwarven_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item DWARVEN_MINER_GAMBESON = registerDyeableArmorPiece("dwarven_miner_gambeson",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, dyed(DWARVEN_BEIGE));

    public static final Item DWARVEN_MAIL_COAT = registerArmorPiece("dwarven_mail_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item DWARVEN_MAIL_CHAUSSES = registerArmorPiece("dwarven_mail_chausses",
            CustomBootsItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item DWARVEN_BOOTS = registerArmorPiece("dwarven_boots",
            CustomBootsItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item DWARVEN_SCALE_HAUBERK = registerArmorPiece("dwarven_scale_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, new Item.Settings());

    public static final Item DWARVEN_SCALE_COAT = registerArmorPiece("dwarven_scale_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, new Item.Settings());

    public static final Item DWARVEN_REINFORCED_BOOTS = registerArmorPiece("dwarven_reinforced_boots",
            CustomBootsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, new Item.Settings());
    //endregion

    //region LONGBEARDS
    public static final Item LONGBEARD_SEGMENTED_HELMET = registerArmorPiece("longbeard_segmented_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BRONZE_T2, faction(FactionRegistry.LONGBEARDS));

    public static final Item LONGBEARD_LEATHER_HAUBERK = registerDyeableArmorPiece("longbeard_leather_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(LONGBEARD_LEATHER, FactionRegistry.LONGBEARDS));
    public static final Item LONGBEARD_WANDERER_COAT = registerDyeableArmorPiece("longbeard_wanderer_coat",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(LONGBEARD_LEATHER, FactionRegistry.LONGBEARDS));

    public static final Item LONGBEARD_LEATHER_LEGGINGS = registerDyeableArmorPiece("longbeard_leather_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(LONGBEARD_LEATHER, FactionRegistry.LONGBEARDS));

    public static final Item LONGBEARD_PARTISAN_OUTFIT = registerDyeableArmorPiece("longbeard_partisan_outfit",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, dyed(LONGBEARD_LEATHER, FactionRegistry.LONGBEARDS));
    public static final Item LONGBEARD_REINFORCED_LEATHER_HAUBERK = registerDyeableArmorPiece("longbeard_reinforced_leather_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, dyed(LONGBEARD_LEATHER, FactionRegistry.LONGBEARDS));

    //region EREBOR
    public static final Item EREBOR_LEATHER_HELMET = registerDyeableArmorPiece("erebor_leather_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T2, dyed(EREBOR_LEATHER, FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_BRACED_LEATHER_HELMET = registerDyeableArmorPiece("erebor_braced_leather_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T2, dyed(0x604636, FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_NASAL_LEATHER_HELMET = registerDyeableArmorPiece("erebor_nasal_leather_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T2, dyed(EREBOR_LEATHER, FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_LEATHER_LEGGINGS = registerDyeableArmorPiece("erebor_leather_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(LONGBEARD_LEATHER, FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_MAIL_COIF = registerArmorPiece("erebor_mail_coif",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_GILDED_MAIL_COIF = registerArmorPiece("erebor_gilded_mail_coif",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_HELMET = registerArmorPiece("erebor_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_MAIL_HAUBERK = registerArmorPiece("erebor_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_PADDED_MAIL_HAUBERK = registerDyeableArmorPiece("erebor_padded_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, dyed(EREBOR_BLUE, FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_MAIL_COAT = registerArmorPiece("erebor_mail_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_MAIL_LEGGINGS = registerArmorPiece("erebor_mail_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_MAIL_CHAUSSES = registerArmorPiece("erebor_mail_chausses",
            CustomBootsItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_BOOTS = registerArmorPiece("erebor_boots",
            CustomBootsItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item RAVENHILL_HELMET = registerArmorPiece("ravenhill_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item RAVENHILL_GILDED_HELMET = registerArmorPiece("ravenhill_gilded_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_SCALE_HAUBERK = registerArmorPiece("erebor_scale_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_LONG_COAT = registerDyeableArmorPiece("erebor_long_coat",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, dyed(LONGBEARD_LEATHER, FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_BRAWLER_CHESTPLATE = registerDyeableArmorPiece("erebor_brawler_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, dyed(EREBOR_BLUE, FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_REINFORCED_LEATHER_HAUBERK = registerDyeableArmorPiece("erebor_reinforced_leather_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, dyed(LONGBEARD_LEATHER, FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_REINFORCED_COAT = registerDyeableArmorPiece("erebor_reinforced_coat",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, dyed(EREBOR_BLUE, FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item RAVENHILL_REINFORCED_MAIL_HAUBERK = registerArmorPiece("ravenhill_reinforced_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_SCALE_COAT = registerArmorPiece("erebor_scale_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_SCALE_LEGGINGS = registerArmorPiece("erebor_scale_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item RAVENHILL_BOOTS = registerArmorPiece("ravenhill_boots",
            CustomBootsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T4, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_GUARD_HELMET = registerArmorPiece("erebor_guard_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_CAPTAIN_HELMET = registerCustomModelArmorPiece("erebor_captain_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_PLATE_HELMET = registerCustomModelArmorPiece("erebor_plate_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_PLATE_CHESTPLATE = registerCustomModelArmorPiece("erebor_plate_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_PLATE_LEGGINGS = registerArmorPiece("erebor_plate_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_PLATE_BOOTS = registerArmorPiece("erebor_plate_boots",
            CustomBootsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item RAVENHILL_WATCHWARDEN_HELMET = registerArmorPiece("ravenhill_watchwarden_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item RAVENHILL_WATCHWARDEN_CHESTPLATE = registerCustomModelArmorPiece("ravenhill_watchwarden_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item RAVENHILL_WATCHWARDEN_LEGGINGS = registerArmorPiece("ravenhill_watchwarden_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item RAVENHILL_WATCHWARDEN_BOOTS = registerArmorPiece("ravenhill_watchwarden_boots",
            CustomBootsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item RAVENHILL_SENTINEL_HELMET = registerCustomModelArmorPiece("ravenhill_sentinel_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item RAVENHILL_SENTINEL_CHESTPLATE = registerCustomModelArmorPiece("ravenhill_sentinel_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.RAVENHILL_SENTINEL_CAPE)));
    public static final Item RAVENHILL_SENTINEL_LEGGINGS = registerArmorPiece("ravenhill_sentinel_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item RAVENHILL_SENTINEL_BOOTS = registerArmorPiece("ravenhill_sentinel_boots",
            CustomBootsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_GATEWARDEN_HELMET = registerCustomModelArmorPiece("erebor_gatewarden_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_GATEWARDEN_CHESTPLATE = registerCustomModelArmorPiece("erebor_gatewarden_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.EREBOR_CAPE)));
    public static final Item EREBOR_GATEWARDEN_LEGGINGS = registerArmorPiece("erebor_gatewarden_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item EREBOR_GATEWARDEN_BOOTS = registerArmorPiece("erebor_gatewarden_boots",
            CustomBootsItem::new, ArmorMaterialsME.DWARVEN_STEEL_T5, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item EREBOR_CAPE = registerBackAttachment("erebor_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.EREBOR_CAPE, faction(FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item RAVENHILL_SENTINEL_CAPE = registerBackAttachment("ravenhill_sentinel_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.RAVENHILL_SENTINEL_CAPE, faction(FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item BROADHOOF_GOAT_PADDED_ARMOR = registerDyeableArmorPiece("broadhoof_goat_leather_armor",
            Item::new, mountArmor(ItemSettingsME::goatArmor, ArmorMaterialsME.BROADHOOF_GOAT_LEATHER_ARMOR, FactionRegistry.LONGBEARDS_EREBOR));

    public static final Item BROADHOOF_GOAT_ORNAMENTED_PADDED_ARMOR = registerDyeableArmorPiece("broadhoof_goat_ornamented_leather_armor",
            Item::new, mountArmor(ItemSettingsME::goatArmor, ArmorMaterialsME.BROADHOOF_GOAT_ORNAMENTED_LEATHER_ARMOR, FactionRegistry.LONGBEARDS_EREBOR));
    public static final Item BROADHOOF_GOAT_PLATE_ARMOR = registerGeneratedItem("broadhoof_goat_plate_armor",
            Item::new, mountArmor(ItemSettingsME::goatArmor, ArmorMaterialsME.BROADHOOF_GOAT_PLATE_ARMOR, FactionRegistry.LONGBEARDS_EREBOR));
    //endregion
    //endregion

    //endregion

    //region ELVES
    //region GENERIC
    public static final Item ELVEN_ARMING_COAT = registerDyeableArmorPiece("elven_arming_coat",
            CustomChestplateItem::new, ArmorMaterialsME.FABRIC_T1, dyed(ELVEN_BLUE));

    public static final Item ELVEN_ARMING_SKIRT = registerDyeableArmorPiece("elven_arming_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.FABRIC_T1, dyed(ELVEN_BLUE));
    public static final Item ELVEN_OPEN_ARMING_SKIRT = registerDyeableArmorPiece("elven_open_arming_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.FABRIC_T1, dyed(ELVEN_BLUE));

    public static final Item ELVEN_BOOTS = registerArmorPiece("elven_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, new Item.Settings());

    public static final Item ELVEN_MAIL_COIF = registerArmorPiece("elven_mail_coif",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item ELVEN_MAIL_HAUBERK = registerArmorPiece("elven_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item ELVEN_MAIL_SKIRT = registerArmorPiece("elven_mail_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item BRONZED_ELVEN_MAIL_COIF = registerArmorPiece("bronzed_elven_mail_coif",
            CustomHelmetItem::new, ArmorMaterialsME.BRONZE_T2, new Item.Settings());

    public static final Item BRONZED_ELVEN_MAIL_HAUBERK = registerArmorPiece("bronzed_elven_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.BRONZE_T2, new Item.Settings());

    public static final Item BRONZED_ELVEN_MAIL_SKIRT = registerArmorPiece("bronzed_elven_mail_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.BRONZE_T2, new Item.Settings());

    public static final Item BRONZED_ELVEN_PADDED_MAIL_HAUBERK = registerArmorPiece("bronzed_elven_padded_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item BRONZED_ELVEN_GORGET_MAIL_HAUBERK = registerArmorPiece("bronzed_elven_gorget_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item ELVEN_SILVER_PADDED_MAIL_HAUBERK = registerArmorPiece("elven_silver_padded_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item ELVEN_SILVER_GORGET_MAIL_HAUBERK = registerArmorPiece("elven_silver_gorget_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item MANTLE_OF_YAVANNA = registerDyeableBackAttachment("mantle_of_yavanna",
            (settings) -> new MantleOfYavannaItem(settings, ArmorMaterialsME.FABRIC_T0), new Item.Settings().rarity(Rarity.EPIC)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.MANTLE_OF_YAVANNA))
                    .component(DataComponentTypes.DYED_COLOR, new DyedColorComponent(0x375729)));
    public static final Item GREAT_HORN_LIGHT_ARMOR = registerDyeableArmorPiece("great_horn_light_armor",
            Item::new, mountArmor(ItemSettingsME::greatHornArmor, ArmorMaterialsME.GREAT_HORN_LIGHT_ARMOR)
                    .component(DataComponentTypes.DYED_COLOR, new DyedColorComponent(0x3B3124)));
    public static final Item GREAT_HORN_LIGHT_GRAY_ARMOR = registerDyeableArmorPiece("great_horn_light_gray_armor",
            Item::new, mountArmor(ItemSettingsME::greatHornArmor, ArmorMaterialsME.GREAT_HORN_LIGHT_GRAY_ARMOR)
                    .component(DataComponentTypes.DYED_COLOR, new DyedColorComponent(0x536375)));
    public static final Item GREAT_HORN_LIGHT_GREEN_ARMOR = registerDyeableArmorPiece("great_horn_light_green_armor",
            Item::new, mountArmor(ItemSettingsME::greatHornArmor, ArmorMaterialsME.GREAT_HORN_LIGHT_GREEN_ARMOR)
                    .component(DataComponentTypes.DYED_COLOR, new DyedColorComponent(0x354835)));
    public static final Item GREAT_HORN_PLATE_ARMOR = registerGeneratedItem("great_horn_plate_armor",
            Item::new, mountArmor(ItemSettingsME::greatHornArmor, ArmorMaterialsME.GREAT_HORN_PLATE_ARMOR));
    public static final Item GREAT_HORN_ORNAMENTED_PLATE_ARMOR = registerGeneratedItem("great_horn_ornamented_plate_armor",
            Item::new, mountArmor(ItemSettingsME::greatHornArmor, ArmorMaterialsME.GREAT_HORN_ORNAMENTED_PLATE_ARMOR));
    public static final Item GREAT_HORN_GREEN_PLATE_ARMOR = registerGeneratedItem("great_horn_green_plate_armor",
            Item::new, mountArmor(ItemSettingsME::greatHornArmor, ArmorMaterialsME.GREAT_HORN_GREEN_PLATE_ARMOR));
    //endregion

    //region LOTHLORIEN
    public static final Item LORIEN_DIADEM = registerCustomModelArmorPiece("lorien_diadem",
            CustomHelmetItem::new, ArmorMaterialsME.BRONZE_T1, faction(FactionRegistry.LOTHLORIEN));

    public static final Item LORIEN_LEATHER_HELMET = registerCustomModelArmorPiece("lorien_leather_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.LOTHLORIEN));

    public static final Item LORIEN_ARMING_COAT = registerArmorPiece("lorien_arming_coat",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.LOTHLORIEN));

    public static final Item LORIEN_ARMING_SKIRT = registerArmorPiece("lorien_arming_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.LOTHLORIEN));

    public static final Item LORIEN_MAIL_COIF_DIADEM = registerCustomModelArmorPiece("lorien_mail_coif_diadem",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LOTHLORIEN));
    public static final Item LORIEN_SHORT_MAIL_COIF_DIADEM = registerCustomModelArmorPiece("lorien_short_mail_coif_diadem",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LOTHLORIEN));

    public static final Item LORIEN_MAIL_HAUBERK = registerArmorPiece("lorien_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LOTHLORIEN));
    public static final Item LORIEN_MARCHWARDEN_MAIL_HAUBERK = registerArmorPiece("lorien_marchwarden_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, faction(FactionRegistry.LOTHLORIEN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.LORIEN_MARCHWARDEN_CAPE)));

    public static final Item LORIEN_SOLDIER_HELMET = registerCustomModelArmorPiece("lorien_soldier_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T4, faction(FactionRegistry.LOTHLORIEN));

    public static final Item LORIEN_SOLDIER_MAIL_HAUBERK = registerArmorPiece("lorien_soldier_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T4, faction(FactionRegistry.LOTHLORIEN));
    public static final Item LORIEN_SOLDIER_SCALE_HAUBERK = registerArmorPiece("lorien_soldier_scale_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T4, faction(FactionRegistry.LOTHLORIEN));

    public static final Item LORIEN_SCALE_COAT = registerArmorPiece("lorien_scale_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T4, faction(FactionRegistry.LOTHLORIEN));

    public static final Item GALADHRIM_HELMET = registerCustomModelArmorPiece("galadhrim_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.LOTHLORIEN)
                    .component(DataComponentTypesME.HELMET_ATTACHMENT_DATA, HelmetAttachmentDataComponent.newHelmetAttachment(HelmetAttachmentsME.GALADHRIM_HOOD)));
    public static final Item GALADHRIM_CHESTPLATE = registerArmorPiece("galadhrim_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.LOTHLORIEN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.GALADHRIM_CAPE)));
    public static final Item GALADHRIM_LEGGINGS = registerArmorPiece("galadhrim_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.LOTHLORIEN));
    public static final Item GALADHRIM_BOOTS = registerArmorPiece("galadhrim_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.LOTHLORIEN));

    public static final Item EGLADIL_SENTINEL_HELMET = registerDyeableCustomModelArmorPiece("egladil_sentinel_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, dyed(EGLADIL_PURPLE, FactionRegistry.LOTHLORIEN));
    public static final Item EGLADIL_SENTINEL_CHESTPLATE = registerDyeableArmorPiece("egladil_sentinel_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, dyed(0x6171AE, FactionRegistry.LOTHLORIEN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.EGLADIL_SENTINEL_CAPE)));
    public static final Item EGLADIL_SENTINEL_LEGGINGS = registerDyeableArmorPiece("egladil_sentinel_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, dyed(EGLADIL_PURPLE, FactionRegistry.LOTHLORIEN));
    public static final Item EGLADIL_SENTINEL_BOOTS = registerArmorPiece("egladil_sentinel_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.LOTHLORIEN));

    public static final Item EGLADIL_COMMANDER_HELMET = registerCustomModelArmorPiece("egladil_commander_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.LOTHLORIEN));

    public static final Item GALADHRIM_LORD_HELMET = registerCustomModelArmorPiece("galadhrim_lord_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.LOTHLORIEN));
    public static final Item GALADHRIM_LORD_CHESTPLATE = registerArmorPiece("galadhrim_lord_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.LOTHLORIEN)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.GALADHRIM_LORD_SURCOAT)));
    public static final Item GALADHRIM_LORD_LEGGINGS = registerArmorPiece("galadhrim_lord_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.LOTHLORIEN));
    public static final Item GALADHRIM_LORD_BOOTS = registerArmorPiece("galadhrim_lord_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.LOTHLORIEN));

    public static final Item LORIEN_MARCHWARDEN_HOOD = registerHelmetAttachment("lorien_marchwarden_hood",
            ArmorMaterialsME.FABRIC_T0, HelmetAttachmentsME.LORIEN_MARCHWARDEN_HOOD, faction(FactionRegistry.LOTHLORIEN));
    public static final Item GALADHRIM_HOOD = registerHelmetAttachment("galadhrim_hood",
            ArmorMaterialsME.FABRIC_T0, HelmetAttachmentsME.GALADHRIM_HOOD, faction(FactionRegistry.LOTHLORIEN));

    public static final Item LORIEN_MARCHWARDEN_CAPE = registerBackAttachment("lorien_marchwarden_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.LORIEN_MARCHWARDEN_CAPE, faction(FactionRegistry.LOTHLORIEN));
    public static final Item GALADHRIM_CAPE = registerBackAttachment("galadhrim_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.GALADHRIM_CAPE, faction(FactionRegistry.LOTHLORIEN));
    public static final Item EGLADIL_SENTINEL_CAPE = registerBackAttachment("egladil_sentinel_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.EGLADIL_SENTINEL_CAPE, faction(FactionRegistry.LOTHLORIEN));
    public static final Item GALADHRIM_LORD_CLOAK = registerBackAttachment("galadhrim_lord_cloak",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.GALADHRIM_LORD_CLOAK, faction(FactionRegistry.LOTHLORIEN));
    public static final Item GALADHRIM_LORD_SURCOAT = registerBackAttachment("galadhrim_lord_surcoat",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.GALADHRIM_LORD_SURCOAT, faction(FactionRegistry.LOTHLORIEN));

    public static final Item LORIEN_HORSE_ARMOR = registerGeneratedItem("lorien_horse_armor",
            Item::new, mountArmor(ItemSettingsME::horseArmor, ArmorMaterialsME.LORIEN_HORSE_ARMOR, FactionRegistry.LOTHLORIEN));
    //endregion

    //region RELIC SETS
    // war-gear of the House of Fëanor, drowned with Beleriand; found broken in Himring and the sunken halls, and
    // reforged at the artisan table
    public static final Item FEANORIAN_HELMET = registerCustomModelArmorPiece("feanorian_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, RelicSettings.repaired("feanorian_helmet"));
    public static final Item FEANORIAN_LORD_HELMET = registerCustomModelArmorPiece("feanorian_lord_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, RelicSettings.repaired("feanorian_lord_helmet"));
    public static final Item FEANORIAN_CHESTPLATE = registerCustomModelArmorPiece("feanorian_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, RelicSettings.repaired("feanorian_chestplate"));
    public static final Item FEANORIAN_LEGGINGS = registerArmorPiece("feanorian_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, RelicSettings.repaired("feanorian_leggings"));
    public static final Item FEANORIAN_BOOTS = registerArmorPiece("feanorian_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, RelicSettings.repaired("feanorian_boots"));
    public static final Item FEANORIAN_CLOAK = registerBackAttachment("feanorian_cloak",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.FEANORIAN_CLOAK, RelicSettings.repaired("feanorian_cloak"));
    public static final Item BROKEN_FEANORIAN_HELMET = registerCustomModelArmorPiece("broken_feanorian_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.RELIC_BROKEN, RelicSettings.broken());
    public static final Item BROKEN_FEANORIAN_LORD_HELMET = registerCustomModelArmorPiece("broken_feanorian_lord_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.RELIC_BROKEN, RelicSettings.broken());
    public static final Item BROKEN_FEANORIAN_CHESTPLATE = registerCustomModelArmorPiece("broken_feanorian_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.RELIC_BROKEN, RelicSettings.broken());
    public static final Item BROKEN_FEANORIAN_LEGGINGS = registerArmorPiece("broken_feanorian_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.RELIC_BROKEN, RelicSettings.broken());
    public static final Item BROKEN_FEANORIAN_BOOTS = registerArmorPiece("broken_feanorian_boots",
            CustomBootsItem::new, ArmorMaterialsME.RELIC_BROKEN, RelicSettings.broken());
    public static final Item BROKEN_FEANORIAN_CLOAK = registerBackAttachment("broken_feanorian_cloak",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.BROKEN_FEANORIAN_CLOAK, RelicSettings.broken());
    public static final Item BROKEN_FEANORIAN_SWORD = registerGeneratedItem("broken_feanorian_sword",
            Item::new, RelicSettings.brokenWeapon());
    public static final Item BROKEN_FEANORIAN_SPEAR = registerGeneratedItem("broken_feanorian_spear",
            Item::new, RelicSettings.brokenWeapon());
    public static final Item BROKEN_FEANORIAN_SHIELD = registerGeneratedItem("broken_feanorian_shield",
            Item::new, RelicSettings.brokenWeapon());

    // war-gear of the Gwaith-i-Mírdain of Ost-in-Edhil, found broken in the ruins of Eregion
    public static final Item EREGION_HELMET = registerCustomModelArmorPiece("eregion_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, RelicSettings.repaired("eregion_helmet"));
    public static final Item EREGION_CHESTPLATE = registerCustomModelArmorPiece("eregion_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, RelicSettings.repaired("eregion_chestplate"));
    public static final Item EREGION_LEGGINGS = registerArmorPiece("eregion_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, RelicSettings.repaired("eregion_leggings"));
    public static final Item EREGION_BOOTS = registerArmorPiece("eregion_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, RelicSettings.repaired("eregion_boots"));
    public static final Item EREGION_CLOAK = registerBackAttachment("eregion_cloak",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.EREGION_CLOAK, RelicSettings.repaired("eregion_cloak"));
    public static final Item BROKEN_EREGION_HELMET = registerCustomModelArmorPiece("broken_eregion_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.RELIC_BROKEN, RelicSettings.broken());
    public static final Item BROKEN_EREGION_CHESTPLATE = registerCustomModelArmorPiece("broken_eregion_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.RELIC_BROKEN, RelicSettings.broken());
    public static final Item BROKEN_EREGION_LEGGINGS = registerArmorPiece("broken_eregion_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.RELIC_BROKEN, RelicSettings.broken());
    public static final Item BROKEN_EREGION_BOOTS = registerArmorPiece("broken_eregion_boots",
            CustomBootsItem::new, ArmorMaterialsME.RELIC_BROKEN, RelicSettings.broken());
    public static final Item BROKEN_EREGION_CLOAK = registerBackAttachment("broken_eregion_cloak",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.BROKEN_EREGION_CLOAK, RelicSettings.broken());
    public static final Item BROKEN_EREGION_SWORD = registerGeneratedItem("broken_eregion_sword",
            Item::new, RelicSettings.brokenWeapon());
    public static final Item BROKEN_EREGION_SPEAR = registerGeneratedItem("broken_eregion_spear",
            Item::new, RelicSettings.brokenWeapon());
    public static final Item BROKEN_EREGION_SHIELD = registerGeneratedItem("broken_eregion_shield",
            Item::new, RelicSettings.brokenWeapon());
    //endregion

    //region WOODLAND_REALM
    public static final Item WOODLAND_REALM_ARMING_COAT = registerDyeableArmorPiece("woodland_realm_arming_coat",
            CustomChestplateItem::new, ArmorMaterialsME.FABRIC_T1, dyed(WOODLAND_GREEN));
    public static final Item WOODLAND_REALM_LEATHER_ARMING_COAT = registerDyeableArmorPiece("woodland_realm_leather_arming_coat",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(WOODLAND_GREEN));
    public static final Item WOODLAND_REALM_LEATHER_BRONZED_ARMING_COAT = registerDyeableArmorPiece("woodland_realm_leather_bronzed_arming_coat",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(WOODLAND_GREEN));
    public static final Item WOODLAND_REALM_LEATHER_SILVER_ARMING_COAT = registerDyeableArmorPiece("woodland_realm_leather_silver_arming_coat",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(WOODLAND_GREEN));

    public static final Item WOODLAND_REALM_BRONZE_TRIMMED_RANGER_HELMET = registerCustomModelArmorPiece("woodland_realm_bronze_trimmed_ranger_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WOODLAND_REALM_SILVER_TRIMMED_RANGER_HELMET = registerCustomModelArmorPiece("woodland_realm_silver_trimmed_ranger_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item WOODLAND_REALM_CAVALRY_HELMET = registerDyeableCustomModelArmorPiece("woodland_realm_cavalry_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T4, dyed(0x515638, FactionRegistry.WOODLAND_REALM));
    public static final Item WOODLAND_REALM_GILDED_SCALE_HAUBERK = registerArmorPiece("woodland_realm_gilded_scale_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T4, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WOODLAND_REALM_GILDED_SCALE_SKIRT = registerArmorPiece("woodland_realm_gilded_scale_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T4, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item WOODLAND_REALM_ROYAL_GUARD_HELMET = registerDyeableCustomModelArmorPiece("woodland_realm_royal_guard_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T4, dyed(0x532E29, FactionRegistry.WOODLAND_REALM));
    public static final Item WOODLAND_REALM_SCALE_HAUBERK = registerArmorPiece("woodland_realm_scale_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T4, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WOODLAND_REALM_SCALE_SKIRT = registerArmorPiece("woodland_realm_scale_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T4, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item WOODLAND_REALM_SOLDIER_HELMET = registerCustomModelArmorPiece("woodland_realm_soldier_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WOODLAND_REALM_SOLDIER_CHESTPLATE = registerArmorPiece("woodland_realm_soldier_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.WOODLAND_REALM_SOLDIER_CAPE)));
    public static final Item WOODLAND_REALM_SOLDIER_LEGGINGS = registerArmorPiece("woodland_realm_soldier_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WOODLAND_REALM_SOLDIER_BOOTS = registerArmorPiece("woodland_realm_soldier_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item WARDEN_OF_THE_GLADE_HELMET = registerDyeableCustomModelArmorPiece("warden_of_the_glade_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, dyed(0x5C5445, FactionRegistry.WOODLAND_REALM));
    public static final Item WARDEN_OF_THE_GLADE_CHESTPLATE = registerArmorPiece("warden_of_the_glade_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.WARDEN_OF_THE_GLADE_CAPE)));
    public static final Item WARDEN_OF_THE_GLADE_LEGGINGS = registerArmorPiece("warden_of_the_glade_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WARDEN_OF_THE_GLADE_BOOTS = registerArmorPiece("warden_of_the_glade_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item WARRIOR_OF_THE_NIGHTSHADE_HELMET = registerCustomModelArmorPiece("warrior_of_nightshade_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WARRIOR_OF_THE_NIGHTSHADE_CHESTPLATE = registerArmorPiece("warrior_of_nightshade_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.WARRIOR_OF_NIGHTSHADE_CAPE)));
    public static final Item WARRIOR_OF_THE_NIGHTSHADE_LEGGINGS = registerArmorPiece("warrior_of_nightshade_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WARRIOR_OF_THE_NIGHTSHADE_BOOTS = registerArmorPiece("warrior_of_nightshade_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item ERYN_GALEN_WATCHWARDEN_HELMET = registerCustomModelArmorPiece("eryn_galen_watchwarden_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item ERYN_GALEN_WATCHWARDEN_CHESTPLATE = registerArmorPiece("eryn_galen_watchwarden_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item ERYN_GALEN_WATCHWARDEN_LEGGINGS = registerArmorPiece("eryn_galen_watchwarden_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item ERYN_GALEN_WATCHWARDEN_BOOTS = registerArmorPiece("eryn_galen_watchwarden_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item OXIDISED_ERYN_GALEN_WATCHWARDEN_HELMET = registerCustomModelArmorPiece("oxidised_eryn_galen_watchwarden_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item OXIDISED_ERYN_GALEN_WATCHWARDEN_CHESTPLATE = registerArmorPiece("oxidised_eryn_galen_watchwarden_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item OXIDISED_ERYN_GALEN_WATCHWARDEN_LEGGINGS = registerArmorPiece("oxidised_eryn_galen_watchwarden_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item OXIDISED_ERYN_GALEN_WATCHWARDEN_BOOTS = registerArmorPiece("oxidised_eryn_galen_watchwarden_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item WOODLAND_REALM_COMMANDER_HELMET = registerCustomModelArmorPiece("woodland_realm_commander_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WOODLAND_REALM_COMMANDER_CHESTPLATE = registerArmorPiece("woodland_realm_commander_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.WOODLAND_REALM_SOLDIER_CAPE)));
    public static final Item WOODLAND_REALM_COMMANDER_LEGGINGS = registerArmorPiece("woodland_realm_commander_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WOODLAND_REALM_COMMANDER_BOOTS = registerArmorPiece("woodland_realm_commander_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item SILVAN_LORD_HELMET = registerCustomModelArmorPiece("silvan_lord_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item SILVAN_LORD_CHESTPLATE = registerArmorPiece("silvan_lord_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.SILVAN_LORD_CAPE)));
    public static final Item SILVAN_LORD_LEGGINGS = registerArmorPiece("silvan_lord_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item SILVAN_LORD_BOOTS = registerArmorPiece("silvan_lord_boots",
            CustomBootsItem::new, ArmorMaterialsME.ELVEN_STEEL_T5, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item WOODLAND_REALM_SOLDIER_CAPE = registerBackAttachment("woodland_realm_soldier_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.WOODLAND_REALM_SOLDIER_CAPE, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WOODLAND_REALM_ROYAL_GUARD_CAPE = registerBackAttachment("woodland_realm_royal_guard_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.WOODLAND_REALM_ROYAL_GUARD_CAPE, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item LORD_OF_THE_GREENWOOD_CAPE = registerBackAttachment("lord_of_the_greenwood_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.LORD_OF_THE_GREENWOOD_CAPE, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WARDEN_OF_THE_GLADE_CAPE = registerBackAttachment("warden_of_the_glade_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.WARDEN_OF_THE_GLADE_CAPE, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item WARRIOR_OF_NIGHTSHADE_CAPE = registerBackAttachment("warrior_of_nightshade_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.WARRIOR_OF_NIGHTSHADE_CAPE, faction(FactionRegistry.WOODLAND_REALM));
    public static final Item SILVAN_LORD_CAPE = registerBackAttachment("silvan_lord_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.SILVAN_LORD_CAPE, faction(FactionRegistry.WOODLAND_REALM));

    public static final Item WOODLAND_REALM_CROWN = registerCustomModelArmorPiece("woodland_realm_crown",
            (settings) -> new WoodlandRealmCrownItem(ArmorMaterialsME.WOOD_T1, settings), new Item.Settings().rarity(Rarity.EPIC)
                    .component(DataComponentTypesME.FACTION_DATA, new FactionDataComponent(FactionRegistry.WOODLAND_REALM))
                    .component(DataComponentTypesME.COOLDOWN, new CooldownDataComponent(0)));
    //endregion

    //endregion

    //region ORCS

    //region GENERIC
    public static final Item ORCISH_LEATHER_STRAP = registerDyeableArmorPiece("orcish_leather_strap",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T1, dyed(ORCISH_LEATHER));

    public static final Item ORCISH_SANDALS = registerDyeableArmorPiece("orcish_sandals",
            CustomBootsItem::new, ArmorMaterialsME.FABRIC_T1, dyed(ORCISH_LEATHER));

    public static final Item RUSTED_ORCISH_MAIL_COIF = registerArmorPiece("rusted_orcish_mail_coif",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T2, new Item.Settings());

    public static final Item ORCISH_LEATHER_CHESTPLATE = registerDyeableArmorPiece("orcish_leather_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(ORCISH_LEATHER));
    public static final Item ORCISH_LEATHER_SCALE_VEST = registerDyeableArmorPiece("orcish_leather_scale_vest",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(ORCISH_LEATHER));
    public static final Item RUSTED_ORCISH_MAIL_HAUBERK = registerArmorPiece("rusted_orcish_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T2, new Item.Settings());
    public static final Item RUSTED_ORCISH_MAIL_SHIRT = registerArmorPiece("rusted_orcish_mail_shirt",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T2, new Item.Settings());

    public static final Item ORCISH_LEATHER_SKIRT = registerDyeableArmorPiece("orcish_leather_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(ORCISH_LEATHER));
    public static final Item ORCISH_LEG_BRACER = registerDyeableArmorPiece("orcish_leg_bracer",
            CustomLeggingsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(ORCISH_LEATHER));
    public static final Item RUSTED_ORCISH_MAIL_COAT = registerArmorPiece("rusted_orcish_mail_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T2, new Item.Settings());
    public static final Item RUSTED_ORCISH_REINFORCED_LEATHER_SKIRT = registerDyeableArmorPiece("rusted_orcish_reinforced_leather_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T2, dyed(ORCISH_LEATHER));
    public static final Item RUSTED_ORCISH_REINFORCED_STRIP_LEATHER_SKIRT = registerDyeableArmorPiece("rusted_orcish_reinforced_strip_leather_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T2, dyed(ORCISH_LEATHER));
    public static final Item ORCISH_STRIP_LEATHER_SKIRT = registerDyeableArmorPiece("orcish_strip_leather_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(ORCISH_LEATHER));

    public static final Item ORCISH_BLACK_FUR_BOOTS = registerDyeableArmorPiece("orcish_black_fur_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(ORCISH_LEATHER));
    public static final Item ORCISH_BROWN_FUR_BOOTS = registerDyeableArmorPiece("orcish_brown_fur_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(ORCISH_LEATHER));
    public static final Item ORCISH_GRAY_FUR_BOOTS = registerDyeableArmorPiece("orcish_gray_fur_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(ORCISH_LEATHER));
    public static final Item ORCISH_TAN_FUR_BOOTS = registerDyeableArmorPiece("orcish_tan_fur_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(ORCISH_LEATHER));
    public static final Item ORCISH_WHITE_FUR_BOOTS = registerDyeableArmorPiece("orcish_white_fur_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(ORCISH_LEATHER));

    public static final Item ORCISH_BRACED_HELMET = registerCustomModelArmorPiece("orcish_braced_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item ORCISH_HELMET = registerArmorPiece("orcish_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item ORCISH_MAIL_COIF = registerArmorPiece("orcish_mail_coif",
            CustomHelmetItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item ORCISH_MAIL_HAUBERK = registerArmorPiece("orcish_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item ORCISH_MAIL_SHIRT = registerArmorPiece("orcish_mail_shirt",
            CustomChestplateItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());

    public static final Item ORCISH_MAIL_COAT = registerArmorPiece("orcish_mail_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T3, new Item.Settings());
    public static final Item ORCISH_REINFORCED_LEATHER_SKIRT = registerDyeableArmorPiece("orcish_reinforced_leather_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T3, dyed(ORCISH_LEATHER));
    public static final Item ORCISH_REINFORCED_STRIP_LEATHER_SKIRT = registerDyeableArmorPiece("orcish_reinforced_strip_leather_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.IRON_T3, dyed(ORCISH_LEATHER));

    public static final Item ORCISH_SALLET = registerCustomModelArmorPiece("orcish_sallet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, new Item.Settings());

    public static final Item ORCISH_BELLY_PLATE_CHESTPLATE = registerDyeableArmorPiece("orcish_belly_plate_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(ORCISH_LEATHER));
    public static final Item ORCISH_SCALE_VEST = registerDyeableArmorPiece("orcish_scale_vest",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(ORCISH_LEATHER));

    public static final Item ORCISH_REINFORCED_LEG_BRACER = registerArmorPiece("orcish_reinforced_leg_bracer",
            CustomLeggingsItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, new Item.Settings());

    public static final Item ORCISH_BRACED_SANDALS = registerDyeableArmorPiece("orcish_braced_sandals",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(ORCISH_LEATHER));

    public static final Item ORCISH_CAPE = registerBackAttachment("orcish_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.ORCISH_CAPE, new Item.Settings());
    public static final Item ORCISH_LONG_CAPE = registerBackAttachment("orcish_long_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.ORCISH_LONG_CAPE, new Item.Settings());
    public static final Item ORCISH_SHOULDERS = registerDyeableBackAttachment("orcish_shoulders",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.ORCISH_SHOULDERS, dyed(MORDOR_RED));

    public static final Item ORCISH_BLACK_FUR_SURCOAT_WITH_BONE = registerBackAttachment("orcish_black_fur_surcoat_with_bone",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.ORCISH_BLACK_FUR_SURCOAT_WITH_BONE, new Item.Settings());
    public static final Item ORCISH_BROWN_FUR_SURCOAT_WITH_BONE = registerBackAttachment("orcish_brown_fur_surcoat_with_bone",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.ORCISH_BROWN_FUR_SURCOAT_WITH_BONE, new Item.Settings());
    public static final Item ORCISH_GRAY_FUR_SURCOAT_WITH_BONE = registerBackAttachment("orcish_gray_fur_surcoat_with_bone",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.ORCISH_GRAY_FUR_SURCOAT_WITH_BONE, new Item.Settings());
    public static final Item ORCISH_TAN_FUR_SURCOAT_WITH_BONE = registerBackAttachment("orcish_tan_fur_surcoat_with_bone",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.ORCISH_TAN_FUR_SURCOAT_WITH_BONE, new Item.Settings());
    public static final Item ORCISH_WHITE_FUR_SURCOAT_WITH_BONE = registerBackAttachment("orcish_white_fur_surcoat_with_bone",
            ArmorMaterialsME.FUR_T0, BackAttachmentsME.ORCISH_WHITE_FUR_SURCOAT_WITH_BONE, new Item.Settings());

    public static final Item WARG_LEATHER_ARMOR = registerDyeableArmorPiece("warg_leather_armor",
            Item::new, mountArmor(ItemSettingsME::wargArmor, ArmorMaterialsME.WARG_LEATHER_ARMOR));

    public static final Item WARG_REINFORCED_LEATHER_ARMOR = registerDyeableArmorPiece("warg_reinforced_leather_armor",
            Item::new, mountArmor(ItemSettingsME::wargArmor, ArmorMaterialsME.WARG_REINFORCED_LEATHER_ARMOR));
    //endregion

    //region MORDOR
    public static final Item RUSTED_MORDOR_HELMET = registerArmorPiece("rusted_mordor_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T2, faction(FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_KETTLE_HAT = registerCustomModelArmorPiece("rusted_mordor_kettle_hat",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T2, faction(FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_KETTLE_HAT_WITH_COIF = registerCustomModelArmorPiece("rusted_mordor_kettle_hat_with_coif",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T2, faction(FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_NASAL_HELMET = registerArmorPiece("rusted_mordor_nasal_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T2, faction(FactionRegistry.MORDOR));

    public static final Item MORDOR_LEATHER_CUIRASS = registerDyeableArmorPiece("mordor_leather_cuirass",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(MORDOR_RED, FactionRegistry.MORDOR));
    public static final Item MORDOR_PAINTED_LEATHER_CUIRASS = registerDyeableArmorPiece("mordor_painted_leather_cuirass",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(MORDOR_RED, FactionRegistry.MORDOR));

    public static final Item MORDOR_HELMET = registerArmorPiece("mordor_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_KETTLE_HAT = registerCustomModelArmorPiece("mordor_kettle_hat",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_KETTLE_HAT_WITH_COIF = registerCustomModelArmorPiece("mordor_kettle_hat_with_coif",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_NASAL_HELMET = registerArmorPiece("mordor_nasal_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_CREST_HELMET = registerCustomModelArmorPiece("rusted_mordor_crest_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T3, faction(FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_MANDIBLE_HELMET = registerArmorPiece("rusted_mordor_mandible_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T3, faction(FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_SALLET = registerCustomModelArmorPiece("rusted_mordor_sallet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T3, faction(FactionRegistry.MORDOR));

    public static final Item RUSTED_MORDOR_CHESTPLATE = registerArmorPiece("rusted_mordor_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T3, faction(FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_CUIRASS = registerDyeableArmorPiece("rusted_mordor_cuirass",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T3, dyed(MORDOR_RED, FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_GORGET_HAUBERK = registerArmorPiece("rusted_mordor_gorget_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T3, faction(FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_REINFORCED_COAT = registerDyeableArmorPiece("rusted_mordor_reinforced_coat",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T3, dyed(MORDOR_RED, FactionRegistry.MORDOR));

    public static final Item RUSTED_MORDOR_PLATE_BOOTS = registerArmorPiece("rusted_mordor_plate_boots",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T3, faction(FactionRegistry.MORDOR));

    public static final Item MORDOR_CREST_HELMET = registerCustomModelArmorPiece("mordor_crest_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_MANDIBLE_HELMET = registerArmorPiece("mordor_mandible_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_SALLET = registerCustomModelArmorPiece("mordor_sallet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_GREAT_HELMET = registerCustomModelArmorPiece("rusted_mordor_great_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));
    public static final Item RUSTED_MORDOR_SNOUT_HELMET = registerCustomModelArmorPiece("rusted_mordor_snout_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));

    public static final Item MORDOR_CHESTPLATE = registerArmorPiece("mordor_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_CUIRASS = registerDyeableArmorPiece("mordor_cuirass",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(MORDOR_RED, FactionRegistry.MORDOR));
    public static final Item MORDOR_DEGRADED_GONDORIAN_CHESTPLATE = registerDyeableArmorPiece("mordor_degraded_gondorian_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(MORDOR_RED, FactionRegistry.MORDOR));
    public static final Item MORDOR_GORGET_HAUBERK = registerArmorPiece("mordor_gorget_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_PAINTED_CUIRASS = registerDyeableArmorPiece("mordor_painted_cuirass",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(MORDOR_RED, FactionRegistry.MORDOR));
    public static final Item MORDOR_REINFORCED_COAT = registerDyeableArmorPiece("mordor_reinforced_coat",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(MORDOR_RED, FactionRegistry.MORDOR));

    public static final Item MORDOR_SCALE_COAT = registerArmorPiece("mordor_scale_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));

    public static final Item MORDOR_PLATE_BOOTS = registerArmorPiece("mordor_plate_boots",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));

    public static final Item MORDOR_GREAT_HELMET = registerCustomModelArmorPiece("mordor_great_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_SNOUT_HELMET = registerCustomModelArmorPiece("mordor_snout_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item BLACK_URUK_PLATE_HELMET = registerArmorPiece("black_uruk_plate_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item BLACK_URUK_FACE_PLATE_HELMET = registerArmorPiece("black_uruk_face_plate_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item BLACK_URUK_PLATE_CHESTPLATE = registerCustomModelArmorPiece("black_uruk_plate_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item BLACK_URUK_PLATE_LEGGINGS = registerArmorPiece("black_uruk_plate_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item BLACK_URUK_PLATE_BOOTS = registerArmorPiece("black_uruk_plate_boots",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item BLACK_URUK_COMMANDER_HELMET = registerArmorPiece("black_uruk_commander_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR)
                    .component(DataComponentTypesME.HELMET_ATTACHMENT_DATA, HelmetAttachmentDataComponent.newHelmetAttachment(HelmetAttachmentsME.SKULL)));
    public static final Item BLACK_URUK_COMMANDER_CHESTPLATE = registerCustomModelArmorPiece("black_uruk_commander_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item BLACK_CASTELLAN_HELMET = registerCustomModelArmorPiece("black_castellan_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item BLACK_CASTELLAN_CHESTPLATE = registerCustomModelArmorPiece("black_castellan_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.BLACK_CASTELLAN_CAPE)));
    public static final Item BLACK_CASTELLAN_LEGGINGS = registerArmorPiece("black_castellan_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item BLACK_CASTELLAN_BOOTS = registerArmorPiece("black_castellan_boots",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item MORDOR_BLACK_NUMENOREAN_PLATE_HELMET = registerCustomModelArmorPiece("mordor_black_numenorean_plate_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_BLACK_NUMENOREAN_PLATE_CHESTPLATE = registerCustomModelArmorPiece("mordor_black_numenorean_plate_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.MORDOR_BLACK_NUMENOREAN_CAPE)));
    public static final Item MORDOR_BLACK_NUMENOREAN_PLATE_LEGGINGS = registerArmorPiece("mordor_black_numenorean_plate_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_BLACK_NUMENOREAN_PLATE_BOOTS = registerArmorPiece("mordor_black_numenorean_plate_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item BLACK_CASTELLAN_CAPE = registerBackAttachment("black_castellan_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.BLACK_CASTELLAN_CAPE, faction(FactionRegistry.MORDOR));
    public static final Item MORDOR_BLACK_NUMENOREAN_CAPE = registerBackAttachment("mordor_black_numenorean_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.MORDOR_BLACK_NUMENOREAN_CAPE, faction(FactionRegistry.MORDOR));

    public static final Item NAZGUL_HOOD = registerHelmetAttachment("nazgul_hood",
            ArmorMaterialsME.FABRIC_T0, HelmetAttachmentsME.NAZGUL_HOOD, faction(FactionRegistry.MORDOR));
    public static final Item NAZGUL_ROBES = registerBackAttachment("nazgul_robes",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.NAZGUL_ROBES, faction(FactionRegistry.MORDOR));

    public static final Item RINGWRAITH_MAIL_HAUBERK = registerArmorPiece("ringwraith_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item RINGWRAITH_LEGGINGS = registerArmorPiece("ringwraith_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item RINGWRAITH_BOOTS = registerArmorPiece("ringwraith_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item WARG_MORDOR_MAIL_ARMOR = registerDyeableArmorPiece("warg_mordor_mail_armor",
            Item::new, mountArmor(ItemSettingsME::wargArmor, ArmorMaterialsME.WARG_MORDOR_MAIL_ARMOR, FactionRegistry.MORDOR));

    public static final Item WARG_MORDOR_PLATE_ARMOR = registerGeneratedItem("warg_mordor_plate_armor",
            Item::new, mountArmor(ItemSettingsME::wargArmor, ArmorMaterialsME.WARG_MORDOR_PLATE_ARMOR, FactionRegistry.MORDOR));


    //region DOL GULDUR
    public static final Item DOL_GULDUR_JAILER_COLLAR = registerArmorPiece("dol_guldur_jailer_collar",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T1, faction(FactionRegistry.MORDOR));
    public static final Item WEATHERED_DOL_GULDUR_JAILER_COLLAR = registerArmorPiece("weathered_dol_guldur_jailer_collar",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T1, faction(FactionRegistry.MORDOR));

    public static final Item DOL_GULDUR_EXECUTIONER_HOOD = registerCustomModelArmorPiece("dol_guldur_executioner_hood",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.MORDOR));

    public static final Item DOL_GULDUR_EXECUTIONER_CHESTPLATE = registerArmorPiece("dol_guldur_executioner_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.MORDOR));
    public static final Item WEATHERED_DOL_GULDUR_EXECUTIONER_CHESTPLATE = registerArmorPiece("weathered_dol_guldur_executioner_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.MORDOR));

    public static final Item DOL_GULDUR_PADDED_CHESTPLATE = registerArmorPiece("dol_guldur_padded_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.MORDOR));

    public static final Item DOL_GULDUR_HUNTER_HELMET = registerCustomModelArmorPiece("dol_guldur_hunter_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));

    public static final Item DOL_GULDUR_RAIDER_HELMET = registerCustomModelArmorPiece("dol_guldur_raider_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));
    public static final Item WEATHERED_DOL_GULDUR_RAIDER_HELMET = registerCustomModelArmorPiece("weathered_dol_guldur_raider_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));

    public static final Item DOL_GULDUR_RAIDER_CHESTPLATE = registerArmorPiece("dol_guldur_raider_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));
    public static final Item WEATHERED_DOL_GULDUR_RAIDER_CHESTPLATE = registerArmorPiece("weathered_dol_guldur_raider_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));

    public static final Item DOL_GULDUR_RAIDER_COAT = registerArmorPiece("dol_guldur_raider_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));

    public static final Item DOL_GULDUR_BOOTS = registerArmorPiece("dol_guldur_boots",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));
    public static final Item WEATHERED_DOL_GULDUR_BOOTS = registerArmorPiece("weathered_dol_guldur_boots",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORDOR));

    public static final Item DOL_GULDUR_MARAUDER_HELMET = registerCustomModelArmorPiece("dol_guldur_marauder_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item DOL_GULDUR_MARAUDER_CHESTPLATE = registerCustomModelArmorPiece("dol_guldur_marauder_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item DOL_GULDUR_MARAUDER_LEGGINGS = registerArmorPiece("dol_guldur_marauder_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item DOL_GULDUR_MARAUDER_BOOTS = registerArmorPiece("dol_guldur_marauder_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item WEATHERED_DOL_GULDUR_MARAUDER_HELMET = registerCustomModelArmorPiece("weathered_dol_guldur_marauder_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item WEATHERED_DOL_GULDUR_MARAUDER_CHESTPLATE = registerCustomModelArmorPiece("weathered_dol_guldur_marauder_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item WEATHERED_DOL_GULDUR_MARAUDER_LEGGINGS = registerArmorPiece("weathered_dol_guldur_marauder_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item WEATHERED_DOL_GULDUR_MARAUDER_BOOTS = registerArmorPiece("weathered_dol_guldur_marauder_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item DOL_GULDUR_STALKER_HELMET = registerDyeableCustomModelArmorPiece("dol_guldur_stalker_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, dyed(DOL_GULDUR_DARK, FactionRegistry.MORDOR));
    public static final Item DOL_GULDUR_STALKER_CHESTPLATE = registerDyeableCustomModelArmorPiece("dol_guldur_stalker_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, dyed(DOL_GULDUR_DARK, FactionRegistry.MORDOR)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.DOL_GULDUR_STALKER_CAPE)));
    public static final Item DOL_GULDUR_STALKER_LEGGINGS = registerArmorPiece("dol_guldur_stalker_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item DOL_GULDUR_STALKER_BOOTS = registerArmorPiece("dol_guldur_stalker_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item WEATHERED_DOL_GULDUR_STALKER_HELMET = registerDyeableCustomModelArmorPiece("weathered_dol_guldur_stalker_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, dyed(DOL_GULDUR_DARK, FactionRegistry.MORDOR));
    public static final Item WEATHERED_DOL_GULDUR_STALKER_CHESTPLATE = registerDyeableCustomModelArmorPiece("weathered_dol_guldur_stalker_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, dyed(DOL_GULDUR_DARK, FactionRegistry.MORDOR)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.DOL_GULDUR_STALKER_CAPE)));
    public static final Item WEATHERED_DOL_GULDUR_STALKER_LEGGINGS = registerArmorPiece("weathered_dol_guldur_stalker_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));
    public static final Item WEATHERED_DOL_GULDUR_STALKER_BOOTS = registerArmorPiece("weathered_dol_guldur_stalker_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item BLACK_REAVER_HELMET = registerCustomModelArmorPiece("black_reaver_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORDOR));

    public static final Item BLACK_REAVER_SHOULDER_CAPE = registerBackAttachment("black_reaver_shoulder_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.BLACK_REAVER_SHOULDER_CAPE, faction(FactionRegistry.MORDOR));
    public static final Item DOL_GULDUR_STALKER_CAPE = registerBackAttachment("dol_guldur_stalker_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.DOL_GULDUR_STALKER_CAPE, faction(FactionRegistry.MORDOR));
    //endregion
    //endregion

    //region ISENGARD
    public static final Item URUK_HAI_LEATHER_SCOUT_CAP = registerCustomModelArmorPiece("uruk_hai_leather_scout_cap",
            CustomHelmetItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.ISENGARD));

    public static final Item URUK_HAI_LEATHER_CHESTPLATE = registerArmorPiece("uruk_hai_leather_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PAINTED_LEATHER_CHESTPLATE = registerArmorPiece("uruk_hai_painted_leather_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_LEATHER_HAUBERK = registerArmorPiece("uruk_hai_leather_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.ISENGARD));

    public static final Item URUK_HAI_BOOTS = registerArmorPiece("uruk_hai_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.ISENGARD));

    public static final Item URUK_HAI_LIGHT_HELMET = registerCustomModelArmorPiece("uruk_hai_light_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PAINTED_LIGHT_HELMET = registerCustomModelArmorPiece("uruk_hai_painted_light_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_REINFORCED_HELMET = registerCustomModelArmorPiece("uruk_hai_reinforced_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PAINTED_REINFORCED_HELMET = registerCustomModelArmorPiece("uruk_hai_painted_reinforced_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.ISENGARD));

    public static final Item URUK_HAI_MAIL_HAUBERK = registerArmorPiece("uruk_hai_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.ISENGARD));

    public static final Item URUK_HAI_MAIL_COAT = registerArmorPiece("uruk_hai_mail_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_MAIL_SKIRT = registerArmorPiece("uruk_hai_mail_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.ISENGARD));

    public static final Item URUK_HAI_SOLDIER_HELMET = registerCustomModelArmorPiece("uruk_hai_soldier_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PAINTED_SOLDIER_HELMET = registerCustomModelArmorPiece("uruk_hai_painted_soldier_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.ISENGARD));

    public static final Item URUK_HAI_CUIRASS = registerArmorPiece("uruk_hai_cuirass",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.ISENGARD));

    public static final Item URUK_HAI_PLATE_HELMET = registerCustomModelArmorPiece("uruk_hai_plate_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PAINTED_PLATE_HELMET = registerCustomModelArmorPiece("uruk_hai_painted_plate_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_SAPPER_HELMET = registerCustomModelArmorPiece("uruk_hai_sapper_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PAINTED_SAPPER_HELMET = registerCustomModelArmorPiece("uruk_hai_painted_sapper_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_BERSERKER_HELMET = registerCustomModelArmorPiece("uruk_hai_berserker_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PAINTED_BERSERKER_HELMET = registerCustomModelArmorPiece("uruk_hai_painted_berserker_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_COMMANDER_HELMET = registerCustomModelArmorPiece("uruk_hai_commander_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PAINTED_COMMANDER_HELMET = registerCustomModelArmorPiece("uruk_hai_painted_commander_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PLATE_CHESTPLATE = registerCustomModelArmorPiece("uruk_hai_plate_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PLATE_LEGGINGS = registerArmorPiece("uruk_hai_plate_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item URUK_HAI_PLATE_BOOTS = registerArmorPiece("uruk_hai_plate_boots",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.ISENGARD));

    public static final Item ORTHANC_GUARD_HELMET = registerCustomModelArmorPiece("orthanc_guard_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item ORTHANC_COMMANDER_HELMET = registerCustomModelArmorPiece("orthanc_commander_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item ORTHANC_GUARD_CHESTPLATE = registerArmorPiece("orthanc_guard_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ISENGARD)
                    .component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(BackAttachmentsME.ORTHANC_GUARD_CAPE)));
    public static final Item ORTHANC_GUARD_LEGGINGS = registerArmorPiece("orthanc_guard_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ISENGARD));
    public static final Item ORTHANC_GUARD_BOOTS = registerArmorPiece("orthanc_guard_boots",
            CustomBootsItem::new, ArmorMaterialsME.STEEL_T5, faction(FactionRegistry.ISENGARD));

    public static final Item ORTHANC_GUARD_CAPE = registerBackAttachment("orthanc_guard_cape",
            ArmorMaterialsME.FABRIC_T0, BackAttachmentsME.ORTHANC_GUARD_CAPE, faction(FactionRegistry.ISENGARD));

    public static final Item WARG_ISENGARD_PLATE_ARMOR = registerGeneratedItem("warg_isengard_plate_armor",
            Item::new, mountArmor(ItemSettingsME::wargArmor, ArmorMaterialsME.WARG_ISENGARD_PLATE_ARMOR, FactionRegistry.ISENGARD));
    //endregion

    //region HOBGOB TRIBES
    public static final Item GUNDABAD_BONE_PAULDRON = registerDyeableArmorPiece("gundabad_bone_pauldron",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T1, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_SEEKER_HELMET = registerDyeableCustomModelArmorPiece("gundabad_seeker_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T2, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_LEATHER_SCALE_COAT = registerDyeableArmorPiece("gundabad_leather_scale_coat",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_LEATHER_LEGGINGS = registerDyeableArmorPiece("gundabad_leather_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_LACED_BOOTS = registerDyeableArmorPiece("gundabad_laced_boots",
            CustomBootsItem::new, ArmorMaterialsME.LEATHER_T2, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_SKULLCAP_HELMET = registerDyeableCustomModelArmorPiece("gundabad_skullcap_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));
    public static final Item GUNDABAD_MAIL_COIF = registerArmorPiece("gundabad_mail_coif",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_MAIL_HAUBERK = registerArmorPiece("gundabad_mail_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_MAIL_COAT = registerDyeableArmorPiece("gundabad_mail_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.CRUDE_T3, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_SCREECHER_HELMET = registerDyeableCustomModelArmorPiece("gundabad_screecher_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));
    public static final Item GUNDABAD_SOLDIER_HELMET = registerDyeableCustomModelArmorPiece("gundabad_soldier_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_REINFORCED_LEATHER_SCALE_COAT = registerDyeableArmorPiece("gundabad_reinforced_leather_scale_coat",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));
    public static final Item GUNDABAD_REINFORCED_LEATHER_VEST = registerDyeableArmorPiece("gundabad_reinforced_leather_vest",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_CAPTAIN_HELMET = registerDyeableCustomModelArmorPiece("gundabad_captain_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, dyed(GUNDABAD_DARK, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item GUNDABAD_HOBGOBLIN_PLATE_CRESTED_HELMET = registerCustomModelArmorPiece("gundabad_hobgoblin_plate_crested_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));
    public static final Item GUNDABAD_HOBGOBLIN_PLATE_LARGE_CREST_HELMET = registerCustomModelArmorPiece("gundabad_hobgoblin_plate_large_crest_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));
    public static final Item GUNDABAD_HOBGOBLIN_PLATE_LONG_HORN_HELMET = registerCustomModelArmorPiece("gundabad_hobgoblin_plate_long_horn_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));
    public static final Item GUNDABAD_HOBGOBLIN_PLATE_SMALL_HORN_HELMET = registerCustomModelArmorPiece("gundabad_hobgoblin_plate_small_horn_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));
    public static final Item GUNDABAD_HOBGOBLIN_PLATE_CHESTPLATE = registerCustomModelArmorPiece("gundabad_hobgoblin_plate_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));
    public static final Item GUNDABAD_HOBGOBLIN_MAIL_COAT = registerArmorPiece("gundabad_hobgoblin_mail_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));
    public static final Item GUNDABAD_HOBGOBLIN_PLATED_BOOTS = registerArmorPiece("gundabad_hobgoblin_plated_boots",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));

    public static final Item WARG_GUNDABAD_PLATE_ARMOR = registerGeneratedItem("warg_gundabad_plate_armor",
            Item::new, mountArmor(ItemSettingsME::wargArmor, ArmorMaterialsME.WARG_GUNDABAD_PLATE_ARMOR, FactionRegistry.HOBGOBLIN_TRIBES_GUNDABAD));
    //endregion

    //region MORIA GOBS
    public static final Item MORIA_GOBLIN_SNAGA_NASAL_HELMET = registerDyeableCustomModelArmorPiece("moria_goblin_snaga_nasal_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T2, dyed(MORIA_RED, FactionRegistry.MORIA));
    public static final Item MORIA_GOBLIN_SNAGA_HELMET = registerDyeableCustomModelArmorPiece("moria_goblin_snaga_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T2, dyed(MORIA_RED, FactionRegistry.MORIA));

    public static final Item MORIA_GOBLIN_SNAGA_CUIRASS = registerCustomModelArmorPiece("moria_goblin_snaga_cuirass",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T2, faction(FactionRegistry.MORIA));
    public static final Item MORIA_GOBLIN_SNAGA_BELLY_PLATE = registerCustomModelArmorPiece("moria_goblin_snaga_belly_plate",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T2, faction(FactionRegistry.MORIA));

    public static final Item MORIA_GOBLIN_CLOTH_COAT = registerDyeableArmorPiece("moria_goblin_cloth_coat",
            CustomLeggingsItem::new, ArmorMaterialsME.CRUDE_T2, dyed(MORIA_RED, FactionRegistry.MORIA));
    public static final Item MORIA_GOBLIN_SNAGA_SKIRT = registerArmorPiece("moria_goblin_snaga_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.CRUDE_T2, faction(FactionRegistry.MORIA));

    public static final Item MORIA_GOBLIN_CRUDE_BOOTS = registerArmorPiece("moria_goblin_crude_boots",
            CustomBootsItem::new, ArmorMaterialsME.CRUDE_T2, faction(FactionRegistry.MORIA));

    public static final Item MORIA_GOBLIN_CHARGER_HELMET = registerCustomModelArmorPiece("moria_goblin_charger_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.MORIA));
    public static final Item MORIA_RUINED_DWARVEN_HELMET = registerCustomModelArmorPiece("moria_ruined_dwarven_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.MORIA));

    public static final Item MORIA_GOBLIN_HAUBERK = registerDyeableCustomModelArmorPiece("moria_goblin_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T3, dyed(MORIA_RED, FactionRegistry.MORIA));
    public static final Item MORIA_RUINED_DWARVEN_HAUBERK = registerCustomModelArmorPiece("moria_ruined_dwarven_hauberk",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.MORIA));

    public static final Item MORIA_GOBLIN_BITER_HELMET = registerCustomModelArmorPiece("moria_goblin_biter_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORIA));
    public static final Item MORIA_GOBLIN_MANDIBLE_HELMET = registerCustomModelArmorPiece("moria_goblin_mandible_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, faction(FactionRegistry.MORIA));

    public static final Item MORIA_GOBLIN_REINFORCED_COAT = registerDyeableCustomModelArmorPiece("moria_goblin_reinforced_coat",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T4, dyed(MORIA_RED, FactionRegistry.MORIA));

    public static final Item MORIA_GOBLIN_SCREECHER_HELMET = registerCustomModelArmorPiece("moria_goblin_screecher_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORIA));
    public static final Item MORIA_GOBLIN_SCREECHER_CHESTPLATE = registerCustomModelArmorPiece("moria_goblin_screecher_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORIA));
    public static final Item MORIA_GOBLIN_SCREECHER_LEGGINGS = registerDyeableArmorPiece("moria_goblin_screecher_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, dyed(MORIA_RED, FactionRegistry.MORIA));
    public static final Item MORIA_GOBLIN_SCREECHER_BOOTS = registerArmorPiece("moria_goblin_screecher_boots",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORIA));

    public static final Item MORIA_GOBLIN_CAPTAIN_HELMET = registerCustomModelArmorPiece("moria_goblin_captain_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORIA));

    public static final Item MORIA_GOBLIN_CHIEF_HELMET = registerCustomModelArmorPiece("moria_goblin_chief_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORIA));
    public static final Item MORIA_GOBLIN_CHIEF_CHESTPLATE = registerCustomModelArmorPiece("moria_goblin_chief_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORIA));
    public static final Item MORIA_GOBLIN_CHIEF_LEGGINGS = registerArmorPiece("moria_goblin_chief_leggings",
            CustomLeggingsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORIA));
    public static final Item MORIA_GOBLIN_CHIEF_BOOTS = registerArmorPiece("moria_goblin_chief_boots",
            CustomBootsItem::new, ArmorMaterialsME.BURZUM_STEEL_T5, faction(FactionRegistry.MORIA));
    //endregion

    //region GOBLIN TOWN
    public static final Item GOBLIN_KING_CROWN = registerCustomModelArmorPiece("goblin_king_crown",
            CustomHelmetItem::new, ArmorMaterialsME.BONE_T0, faction(FactionRegistry.GOBLIN_TOWN));

    public static final Item GOBLIN_TOWN_CAP = registerCustomModelArmorPiece("goblin_town_cap",
            CustomHelmetItem::new, ArmorMaterialsME.FABRIC_T1, faction(FactionRegistry.GOBLIN_TOWN));
    public static final Item GOBLIN_TOWN_BONE_MANDIBLE_CAP = registerCustomModelArmorPiece("goblin_town_bone_mandible_cap",
            CustomHelmetItem::new, ArmorMaterialsME.BONE_T1, faction(FactionRegistry.GOBLIN_TOWN));
    public static final Item GOBLIN_TOWN_CROSSBONES_HELMET = registerCustomModelArmorPiece("goblin_town_crossbones_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.BONE_T1, faction(FactionRegistry.GOBLIN_TOWN));
    
    public static final Item GOBLIN_TOWN_BONE_STRAP = registerArmorPiece("goblin_town_bone_strap",
            CustomChestplateItem::new, ArmorMaterialsME.BONE_T1, faction(FactionRegistry.GOBLIN_TOWN));
    public static final Item GOBLIN_TOWN_RIBCAGE = registerArmorPiece("goblin_town_ribcage",
            CustomChestplateItem::new, ArmorMaterialsME.BONE_T1, faction(FactionRegistry.GOBLIN_TOWN));

    public static final Item GOBLIN_TOWN_LOINCLOTH = registerArmorPiece("goblin_town_loincloth",
            CustomLeggingsItem::new, ArmorMaterialsME.FABRIC_T1, faction(FactionRegistry.GOBLIN_TOWN));

    public static final Item GOBLIN_TOWN_SANDALS = registerArmorPiece("goblin_town_sandals",
            CustomBootsItem::new, ArmorMaterialsME.FABRIC_T1, faction(FactionRegistry.GOBLIN_TOWN));

    public static final Item GOBLIN_TOWN_NASAL_HELMET = registerCustomModelArmorPiece("goblin_town_nasal_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.GOBLIN_TOWN));
    public static final Item GOBLIN_TOWN_SKULL_CAP = registerCustomModelArmorPiece("goblin_town_skull_cap",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.GOBLIN_TOWN));
    public static final Item GOBLIN_TOWN_TUNNELER_HELMET = registerCustomModelArmorPiece("goblin_town_tunneler_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.GOBLIN_TOWN));

    public static final Item GOBLIN_TOWN_BONE_SCALE_COAT = registerCustomModelArmorPiece("goblin_town_bone_scale_coat",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.GOBLIN_TOWN));
    public static final Item GOBLIN_TOWN_CARAPACE_HARNESS = registerCustomModelArmorPiece("goblin_town_carapace_harness",
            CustomChestplateItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.GOBLIN_TOWN));

    public static final Item GOBLIN_TOWN_LEATHER_SKIRT = registerArmorPiece("goblin_town_leather_skirt",
            CustomLeggingsItem::new, ArmorMaterialsME.LEATHER_T2, faction(FactionRegistry.GOBLIN_TOWN));

    public static final Item GOBLIN_TOWN_HEAVY_NASAL_HELMET = registerCustomModelArmorPiece("goblin_town_heavy_nasal_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.GOBLIN_TOWN));
    public static final Item GOBLIN_TOWN_MANDIBLE_HELMET = registerCustomModelArmorPiece("goblin_town_mandible_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.GOBLIN_TOWN));
    public static final Item GOBLIN_TOWN_SKULKER_GUARD_HELMET = registerCustomModelArmorPiece("goblin_town_skulker_guard_helmet",
            CustomHelmetItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.GOBLIN_TOWN));

    public static final Item GOBLIN_TOWN_CRUDE_SCALE_CHESTPLATE = registerCustomModelArmorPiece("goblin_town_crude_scale_chestplate",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.GOBLIN_TOWN));
    public static final Item GOBLIN_TOWN_BELLY_PLATE = registerArmorPiece("goblin_town_belly_plate",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.GOBLIN_TOWN));
    public static final Item GOBLIN_TOWN_REINFORCED_CARAPACE = registerCustomModelArmorPiece("goblin_town_reinforced_carapace",
            CustomChestplateItem::new, ArmorMaterialsME.CRUDE_T3, faction(FactionRegistry.GOBLIN_TOWN));
    //endregion

    //endregion

    //endregion

    public static final Item HELMET_OF_HELM_HAMMERHAND = registerCustomModelArmorPiece("helmet_of_helm_hammerhand",
            (settings) -> new CustomArtefactHelmetItem(ArmorMaterialsME.STEEL_T5, settings), new Item.Settings().rarity(Rarity.EPIC)
                    .component(DataComponentTypesME.FACTION_DATA, new FactionDataComponent(FactionRegistry.ROHAN))
                    .component(DataComponentTypes.LORE, ArtefactUtils.getArtefactLore("helmet_of_helm_hammerhand")));

    private static Item.Settings faction(RegistryKey<Faction> faction) {
        return new Item.Settings().component(DataComponentTypesME.FACTION_DATA, new FactionDataComponent(faction));
    }

    private static Item.Settings dyed(int color) {
        return new Item.Settings().component(DataComponentTypes.DYED_COLOR, new DyedColorComponent(color));
    }

    private static Item.Settings dyed(int color, RegistryKey<Faction> faction) {
        return faction(faction).component(DataComponentTypes.DYED_COLOR, new DyedColorComponent(color));
    }

    private static Item.Settings mountArmor(Function<ArmorMaterial, Item.Settings> mount, ExtendedArmorMaterial material) {
        return mount.apply(material.material()).component(DataComponentTypesME.ARMOR_TIER_DATA, new ArmorTierDataComponent(material.tier()));
    }

    private static Item.Settings mountArmor(Function<ArmorMaterial, Item.Settings> mount, ExtendedArmorMaterial material, RegistryKey<Faction> faction) {
        return mountArmor(mount, material).component(DataComponentTypesME.FACTION_DATA, new FactionDataComponent(faction));
    }

    private static Item registerHelmetAttachment(String name, ExtendedArmorMaterial material, HelmetAttachmentsME attachment, Item.Settings settings) {
        return registerHelmetAttachment(name, itemSettings -> new HelmetAttachmentItem(itemSettings, material),
                settings.component(DataComponentTypesME.HELMET_ATTACHMENT_DATA, HelmetAttachmentDataComponent.newHelmetAttachment(attachment)));
    }

    private static Item registerDyeableHelmetAttachment(String name, ExtendedArmorMaterial material, HelmetAttachmentsME attachment, Item.Settings settings) {
        return registerDyeableHelmetAttachment(name, itemSettings -> new HelmetAttachmentItem(itemSettings, material),
                settings.component(DataComponentTypesME.HELMET_ATTACHMENT_DATA, HelmetAttachmentDataComponent.newHelmetAttachment(attachment)));
    }

    private static Item registerBackAttachment(String name, ExtendedArmorMaterial material, BackAttachmentsME attachment, Item.Settings settings) {
        return registerBackAttachment(name, itemSettings -> new BackAttachmentItem(itemSettings, material),
                settings.component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(attachment)));
    }

    private static Item registerDyeableBackAttachment(String name, ExtendedArmorMaterial material, BackAttachmentsME attachment, Item.Settings settings) {
        return registerDyeableBackAttachment(name, itemSettings -> new BackAttachmentItem(itemSettings, material),
                settings.component(DataComponentTypesME.BACK_ATTACHMENT_DATA, BackAttachmentDataComponent.newBackAttachment(attachment)));
    }

    private static Item registerArmorPiece(String name, BiFunction<ExtendedArmorMaterial, Item.Settings, Item> factory, ExtendedArmorMaterial material, Item.Settings settings) {
        return registerArmorPiece(name, itemSettings -> factory.apply(material, itemSettings), settings);
    }

    private static Item registerDyeableArmorPiece(String name, BiFunction<ExtendedArmorMaterial, Item.Settings, Item> factory, ExtendedArmorMaterial material, Item.Settings settings) {
        return registerDyeableArmorPiece(name, itemSettings -> factory.apply(material, itemSettings), settings);
    }

    private static Item registerCustomModelArmorPiece(String name, BiFunction<ExtendedArmorMaterial, Item.Settings, Item> factory, ExtendedArmorMaterial material, Item.Settings settings) {
        return registerCustomModelArmorPiece(name, itemSettings -> factory.apply(material, itemSettings), settings);
    }

    private static Item registerDyeableCustomModelArmorPiece(String name, BiFunction<ExtendedArmorMaterial, Item.Settings, Item> factory, ExtendedArmorMaterial material, Item.Settings settings) {
        return registerDyeableCustomModelArmorPiece(name, itemSettings -> factory.apply(material, itemSettings), settings);
    }

    private static Item registerHelmetAttachment(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        return register(name, factory, settings, false, helmetAttachments);
    }

    private static Item registerDyeableHelmetAttachment(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        return register(name, factory, settings, true, helmetAttachments);
    }

    private static Item registerBackAttachment(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        return register(name, factory, settings, false, backAttachments);
    }

    private static Item registerDyeableBackAttachment(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        return register(name, factory, settings, true, backAttachments);
    }

    private static Item registerGeneratedItem(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        return register(name, factory, settings, false, null);
    }

    private static Item registerDyeableArmorPiece(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        Item item = register(name, factory, settings, true, null);
        List<Item> pieces = armorPieceList(item);
        if (pieces != null) pieces.add(item);
        return item;
    }

    private static Item registerArmorPiece(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        Item item = register(name, factory, settings, false, null);
        List<Item> pieces = armorPieceList(item);
        if (pieces == null) throw new IllegalStateException("Unexpected value: " + item);
        pieces.add(item);
        return item;
    }

    // the client renders custom model armor pieces separately
    private static Item registerCustomModelArmorPiece(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        return register(name, factory, settings, false, null);
    }

    private static Item registerDyeableCustomModelArmorPiece(String name, Function<Item.Settings, Item> factory, Item.Settings settings) {
        return register(name, factory, settings, true, null);
    }

    private static Item register(String name, Function<Item.Settings, Item> factory, Item.Settings settings, boolean dyeable, List<Item> list) {
        Item item = factory.apply(settings.registryKey(BlockRegistryME.keyOfItem(name)));
        ItemGroupsME.EQUIPMENT_CONTENTS.add(item.getDefaultStack());
        if (dyeable) SimpleDyeableItemModel.items.add(item);
        else RegistrationLists.SIMPLE_ITEM_MODELS.add(item);
        if (list != null) list.add(item);
        return registerItem(item, name);
    }

    private static List<Item> armorPieceList(Item item) {
        return switch (item) {
            case CustomHelmetItem helmet -> armorPiecesListHelmets;
            case CustomChestplateItem chestplate -> armorPiecesListChestplates;
            case CustomLeggingsItem leggings -> armorPiecesListLeggings;
            case CustomBootsItem boots -> armorPiecesListBoots;
            default -> null;
        };
    }

    private static Item registerItem(Item item, String name){
        TranslationEntries.itemEntries.add(item);
        if (item instanceof ArmorItem armorItem){
            ArmorTags.armors.add(armorItem);
            switch (armorItem.getMaterial().tier()){
                case BASIC -> ArmorTags.basicArmors.add(item);
                case LIGHT -> ArmorTags.lightArmors.add(item);
                case MEDIUM -> ArmorTags.mediumArmors.add(item);
                case STURDY -> ArmorTags.sturdyArmors.add(item);
                case HEAVY -> ArmorTags.heavyArmors.add(item);
                default -> {}
            }

            Map<EquipmentType, Integer> defensePointsMap = armorItem.getMaterial().material().defense();

            switch (item){
                case CustomHelmetItem helmetItem -> {
                    ArmorTags.headArmors.add(helmetItem);
                    if(defensePointsMap.get(EquipmentType.HELMET) < 3) ArmorTags.incompleteArmors.add(item);
                }
                case CustomChestplateItem chestplateItem -> {
                    ArmorTags.chestArmors.add(chestplateItem);
                    if(defensePointsMap.get(EquipmentType.CHESTPLATE) < 8) ArmorTags.incompleteArmors.add(item);
                }
                case CustomLeggingsItem leggingsItem -> {
                    ArmorTags.legArmors.add(leggingsItem);
                    if(defensePointsMap.get(EquipmentType.LEGGINGS) < 6) ArmorTags.incompleteArmors.add(item);
                }
                case CustomBootsItem bootsItem -> {
                    ArmorTags.footArmors.add(bootsItem);
                    if(defensePointsMap.get(EquipmentType.BOOTS) < 3) ArmorTags.incompleteArmors.add(item);
                }
                default -> {}
            }

        }
        RegistryAliasesME.aliases.add(new RegistryAliasesME.Alias(Registries.ITEM, name));
        return Registry.register(Registries.ITEM, BlockRegistryME.keyOfItem(name), item);
    }

    public static void registerModItems() {
        MiddleEarth.LOGGER.logDebugMsg("Registering Mod Equipment Items for " + MiddleEarth.MOD_ID);
        ArmorTags.registerRecipesTemplates();
    }
}
