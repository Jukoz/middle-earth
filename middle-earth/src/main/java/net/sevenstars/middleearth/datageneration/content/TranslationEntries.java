package net.sevenstars.middleearth.datageneration.content;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.util.Identifier;
import net.sevenstars.api.enums.LangCategory;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.content.races.RacePools;
import net.sevenstars.middleearth.resources.datas.structure_manager_datas.StructureManagerData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TranslationEntries {
    public static List<Block> blockEntries = new ArrayList<>() {
    };

    public static List<Item> itemEntries = new ArrayList<>() {
    };

    public static List<Identifier> spawnEggEntries = new ArrayList<>() {
    };

    public static List<EntityType<?>> entityEntries = new ArrayList<>() {
    };

    public static List<String> biomeEntries = new ArrayList<>() {
    };

    public static List<String> bannerPatternEntries = new ArrayList<>() {
    };
    public static List<String> raceEntries = new ArrayList<>() {
    };
    public static List<String> factionEntries = new ArrayList<>() {
    };
    public static List<String> npcClassEntries = new ArrayList<>() {
    };
    public static List<StructureManagerData> structureManagerEntries = new ArrayList<>() {
    };
    public static List<String> spawnEntries = new ArrayList<>() {
    };

    public static List<String> inscriptionEntries = new ArrayList<>() {

    };

    public static Map<String, String> manualEntries = new HashMap<>() {
        {
            put(of(LangCategory.ITEM_GROUP, "stone_blocks"), "Middle-earth Stone Blocks");
            put(of(LangCategory.ITEM_GROUP, "wood_blocks"), "Middle-earth Wood Blocks");
            put(of(LangCategory.ITEM_GROUP, "misc_blocks"), "Middle-earth Misc Blocks");
            put(of(LangCategory.ITEM_GROUP, "nature_blocks"), "Middle-earth Nature Blocks");
            put(of(LangCategory.ITEM_GROUP, "decorative_blocks"), "Middle-earth Decorative Blocks");
            put(of(LangCategory.ITEM_GROUP, "food_items"), "Middle-earth Food");
            put(of(LangCategory.ITEM_GROUP, "weapon_items"), "Middle-earth Weapons");
            put(of(LangCategory.ITEM_GROUP, "equipment_items"), "Middle-earth Equipment");
            put(of(LangCategory.ITEM_GROUP, "tool_items"), "Middle-earth Tools");
            put(of(LangCategory.ITEM_GROUP, "resource_items"), "Middle-earth Resources");
            put(of(LangCategory.ITEM_GROUP, "spawn_egg_items"), "Middle-earth Spawn Eggs");

            put(of(LangCategory.ADVANCEMENTS, "middle_earth.root.title"), "Long expected journey");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.root.description"), "Enter Middle-earth!");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_dale.title"), "The Kingdom of Dale");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_dale.description"), "Enter the realm of Dale");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_gondor.title"), "The South-kingdom");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_gondor.description"), "Enter the last Kingdom of Númenor's legacy");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_gundabad.title"), "The Three Peaks");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_gundabad.description"), "Gundabad, the awakening mountain of Durin the Deathless, now infested by orcs.");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_lothlorien.title"), "The Golden Trees");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_lothlorien.description"), "Enter Lothlórien");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_lonely_mountain.title"), "Erebor");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_lonely_mountain.description"), "The capital of the dwarves");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_mirkwood.title"), "Stay on the path!");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_mirkwood.description"), "Enter the forest of Mirkwood");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_dol_guldur.title"), "Necromancer's Hill");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_dol_guldur.description"), "Enter Dol Guldur");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_woodland_realm.title"), "Elvenking's Halls");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_woodland_realm.description"), "Enter The Woodland Realm");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_misty_mountains.title"), "Far over...");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_misty_mountains.description"), "Enter the Misty Mountains");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_mordor.title"), "One does not simply...");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_mordor.description"), "Walk into Mordor");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_nan_curunir.title"), "The valley of the Wizard");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_nan_curunir.description"), "Enter the valley of Nan Curunír");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_rohan.title"), "Riddermark");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_rohan.description"), "Enter the Kingdom of the Rohirrim");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_shire.title"), "The quiet countryside");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.enter_shire.description"), "Enter the Shire");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.brigand_dungeon.title"), "Shirriff, open up!");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.brigand_dungeon.description"), "Raid the thieves in their dungeon!");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.spider_burrows.title"), "Sticky lair");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.spider_burrows.description"), "Climb down to the Spider Burrows");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.kill_spawn_of_shelob.title"), "Attercop?");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.kill_spawn_of_shelob.description"), "Kill a spawn of Shelob!");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.arkenstone.title"), "Heart of the Mountain");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.arkenstone.description"), "Find the Arkenstone, the jewel of the Lonely Mountain!");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.lembas.title"), "Elvish Bread");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.lembas.description"), "One bite is enough to fill the stomach of a grown man!");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.strawberry.title"), "Do you remember?");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.strawberry.description"), "The taste of strawberries");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.mithril.title"), "As light as feathers");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.mithril.description"), "Mine some Mithril!");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.tin.title"), "Fool's Iron");
            put(of(LangCategory.ADVANCEMENTS, "middle_earth.tin.description"), "Tin again! Maybe I can find iron deeper");

            put(of(LangCategory.ADVANCEMENTS, "smithing.root.title"), "Smithing");
            put(of(LangCategory.ADVANCEMENTS, "smithing.root.description"), "All begins with the Forge!");
            put(of(LangCategory.ADVANCEMENTS, "smithing.bellows.title"), "Not Hot Enough?");
            put(of(LangCategory.ADVANCEMENTS, "smithing.bellows.description"), "Craft bellows to heat up your forge");
            put(of(LangCategory.ADVANCEMENTS, "smithing.artisan_table.title"), "Artisan Work");
            put(of(LangCategory.ADVANCEMENTS, "smithing.artisan_table.description"), "Craft the artisan table");
            put(of(LangCategory.ADVANCEMENTS, "smithing.inscription_table.title"), "Inspired Smithing");
            put(of(LangCategory.ADVANCEMENTS, "smithing.inscription_table.description"), "Improve a piece of equipment like the smiths of yore");
            put(of(LangCategory.ADVANCEMENTS, "smithing.chisel.title"), "Chiseled Figure");
            put(of(LangCategory.ADVANCEMENTS, "smithing.chisel.description"), "Create an Inscribing Chisel");
            put("message.middle-earth.smithing.too_hot", "Too Hot: Take it with tongs");
            put("message.middle-earth.shire_pony.too_big", "You are too big for this pony");
            put("message.middle-earth.stoutsnout_boar.dwarves_only", "Only a Dwarf can tame or ride a Stoutsnout");
            put("screen.middle-earth.saddlebags.open", "Saddlebags");
            put(of(LangCategory.ADVANCEMENTS, "smithing.smithing_hammer.title"), "Hammer Time");
            put(of(LangCategory.ADVANCEMENTS, "smithing.smithing_hammer.description"), "Create a Smithing Hammer");
            put(of(LangCategory.ADVANCEMENTS, "smithing.bronze_ingot.title"), "Bronze Age");
            put(of(LangCategory.ADVANCEMENTS, "smithing.bronze_ingot.description"), "A bit of tin and some copper");
            put(of(LangCategory.ADVANCEMENTS, "smithing.crude_ingot.title"), "Orcish Handiwork");
            put(of(LangCategory.ADVANCEMENTS, "smithing.crude_ingot.description"), "Forge the cruel and wicked crude metal");
            put(of(LangCategory.ADVANCEMENTS, "smithing.khazad_steel.title"), "Dwarven Mastery");
            put(of(LangCategory.ADVANCEMENTS, "smithing.khazad_steel.description"), "Forge the renowned Khazâd-Steel");
            put(of(LangCategory.ADVANCEMENTS, "smithing.dwarven_treated_anvil.title"), "Song of the Mountain Halls");
            put(of(LangCategory.ADVANCEMENTS, "smithing.dwarven_treated_anvil.description"), "Craft a Dwarven anvil to create Dwarven items");
            put(of(LangCategory.ADVANCEMENTS, "smithing.edhel_steel.title"), "Firstborn Artistry");
            put(of(LangCategory.ADVANCEMENTS, "smithing.edhel_steel.description"), "Forge the delightful Edhel-Steel");
            put(of(LangCategory.ADVANCEMENTS, "smithing.elven_treated_anvil.title"), "Ballad of Fëanor");
            put(of(LangCategory.ADVANCEMENTS, "smithing.elven_treated_anvil.description"), "Craft an Elven anvil to create Elven items");
            put(of(LangCategory.ADVANCEMENTS, "smithing.steel.title"), "Mannish Smithing");
            put(of(LangCategory.ADVANCEMENTS, "smithing.steel.description"), "Forge the popular steel of middle-men");
            put(of(LangCategory.ADVANCEMENTS, "smithing.sturdy_storage.title"), "Sturdy Storage");
            put(of(LangCategory.ADVANCEMENTS, "smithing.sturdy_storage.description"), "Craft the reinforced chest");
            put(of(LangCategory.ADVANCEMENTS, "smithing.tin_cauldron.title"), "Quenching the fire");
            put(of(LangCategory.ADVANCEMENTS, "smithing.tin_cauldron.description"), "Craft a tin cauldron to cool down your smithing work");
            put(of(LangCategory.ADVANCEMENTS, "smithing.treated_anvil.title"), "Forged in Fire");
            put(of(LangCategory.ADVANCEMENTS, "smithing.treated_anvil.description"), "Craft a basic anvil to begin smithing");
            put(of(LangCategory.ADVANCEMENTS, "smithing.burzum_steel.title"), "Wicked Metalwork");
            put(of(LangCategory.ADVANCEMENTS, "smithing.burzum_steel.description"), "Forge the mighty Búrzum-Steel");
            put(of(LangCategory.ADVANCEMENTS, "smithing.orcish_treated_anvil.title"), "Touched by Shadow");
            put(of(LangCategory.ADVANCEMENTS, "smithing.orcish_treated_anvil.description"), "Craft an Orcish anvil to create Orcish items");
            put(of(LangCategory.ADVANCEMENTS, "smithing.orcish_sconce.title"), "Cruel Fire");
            put(of(LangCategory.ADVANCEMENTS, "smithing.orcish_sconce.description"), "Craft an orcish sconce");
            put(of(LangCategory.ADVANCEMENTS, "smithing.crystal_lamp.title"), "Light of Khazad-dûm");
            put(of(LangCategory.ADVANCEMENTS, "smithing.crystal_lamp.description"), "Craft a crystal lamp");
            put(of(LangCategory.ADVANCEMENTS, "smithing.dwarven_lantern.title"), "A light in the dark");
            put(of(LangCategory.ADVANCEMENTS, "smithing.dwarven_lantern.description"), "Craft a dwarven lantern");
            put(of(LangCategory.ADVANCEMENTS, "smithing.elven_lantern.title"), "Light of the Elves");
            put(of(LangCategory.ADVANCEMENTS, "smithing.elven_lantern.description"), "Light your way like the Quendi");
            put(of(LangCategory.ADVANCEMENTS, "smithing.hot_ones.title"), "Hot Ones");
            put(of(LangCategory.ADVANCEMENTS, "smithing.hot_ones.description"), "Eat a spicy chicken nugget");

            put(of(LangCategory.EFFECT, "hallucination"), "Hallucination");
            put(of(LangCategory.EFFECT, "enshrouded"), "Enshrouded");
            put(of(LangCategory.EFFECT, "restrained"), "Restrained");

            put(of(LangCategory.ENCHANTMENT, "ailment_protection"), "Ailment Protection");
            put(of(LangCategory.ENCHANTMENT, "aule_blessing"), "Aulë Blessing");
            put(of(LangCategory.ENCHANTMENT, "bane_of_giants"), "Bane of Giants");
            put(of(LangCategory.ENCHANTMENT, "beheading"), "Beheading");
            put(of(LangCategory.ENCHANTMENT, "celerity"), "Celerity");
            put(of(LangCategory.ENCHANTMENT, "first_strike"), "First Strike");
            put(of(LangCategory.ENCHANTMENT, "grounded"), "Grounded");
            put(of(LangCategory.ENCHANTMENT, "hewing"), "Hewing");
            put(of(LangCategory.ENCHANTMENT, "high_step"), "High Step");
            put(of(LangCategory.ENCHANTMENT, "miner_reach"), "Miner Reach");
            put(of(LangCategory.ENCHANTMENT, "stealthy_trail"), "Stealthy Trail");
            put(of(LangCategory.ENCHANTMENT, "stride"), "Stride");
            put(of(LangCategory.ENCHANTMENT, "stalwart"), "Stalwart");
            put(of(LangCategory.ENCHANTMENT, "tree_feller"), "Tree Feller");
            put(of(LangCategory.ENCHANTMENT, "vantage"), "Vantage");

            put(of(LangCategory.BLOCK, "potted_ash_sapling"), "Potted Ash Sapling");
            put(of(LangCategory.BLOCK, "potted_linden_sapling"), "Potted Linden Sapling");
            put(of(LangCategory.BLOCK, "potted_rowan_sapling"), "Potted Rowan Sapling");
            put(of(LangCategory.BLOCK, "potted_delduwath_pine_sapling"), "Potted Deldúwath Pine Sapling");
            put(of(LangCategory.BLOCK, "potted_thon_veleg_sapling"), "Potted Thôn Veleg Sapling");
            put(of(LangCategory.BLOCK, "potted_beech_sapling"), "Potted Beech Sapling");
            put(of(LangCategory.BLOCK, "potted_chestnut_sapling"), "Potted Chestnut Sapling");
            put(of(LangCategory.BLOCK, "potted_fir_sapling"), "Potted Fir Sapling");
            put(of(LangCategory.BLOCK, "potted_holly_sapling"), "Potted Holly Sapling");
            put(of(LangCategory.BLOCK, "potted_larch_sapling"), "Potted Larch Sapling");
            put(of(LangCategory.BLOCK, "potted_lebethron_sapling"), "Potted Lebethron Sapling");
            put(of(LangCategory.BLOCK, "potted_white_lebethron_sapling"), "Potted White Lebethron Sapling");
            put(of(LangCategory.BLOCK, "potted_mallorn_sapling"), "Potted Mallorn Sapling");
            put(of(LangCategory.BLOCK, "potted_maple_sapling"), "Potted Maple Sapling");
            put(of(LangCategory.BLOCK, "potted_silver_maple_sapling"), "Potted Silver Maple Sapling");
            put(of(LangCategory.BLOCK, "potted_mirkwood_sapling"), "Potted Mirkwood Sapling");
            put(of(LangCategory.BLOCK, "potted_palm_sapling"), "Potted Palm Sapling");
            put(of(LangCategory.BLOCK, "potted_white_palm_sapling"), "Potted White Palm Sapling");
            put(of(LangCategory.BLOCK, "potted_pine_sapling"), "Potted Pine Sapling");
            put(of(LangCategory.BLOCK, "potted_black_pine_sapling"), "Potted Black Pine Sapling");
            put(of(LangCategory.BLOCK, "potted_willow_sapling"), "Potted Willow Sapling");
            put(of(LangCategory.BLOCK, "potted_umbrella_thorn_sapling"), "Potted Umbrella Thorn Sapling");

            put(of(LangCategory.BLOCK, "potted_green_shrub"), "Potted Green Shrub");
            put(of(LangCategory.BLOCK, "potted_mallos"), "Potted Mallos");
            put(of(LangCategory.BLOCK, "potted_yellow_flower"), "Potted Yellow Flower");
            put(of(LangCategory.BLOCK, "potted_yellow_trollius"), "Potted Yellow Trollius");
            put(of(LangCategory.BLOCK, "potted_tan_shrub"), "Potted Tan Shrub");
            put(of(LangCategory.BLOCK, "potted_green_jewel_cornflower"), "Potted Green Jewel Cornflower");
            put(of(LangCategory.BLOCK, "potted_scorched_shrub"), "Potted Scorched Shrub");
            put(of(LangCategory.BLOCK, "potted_frozen_shrub"), "Potted Frozen Shrub");

            put(of(LangCategory.BLOCK, "potted_cave_amanita"), "Potted Cave Amanita");
            put(of(LangCategory.BLOCK, "potted_deep_firecap"), "Potted Deep Firecap");
            put(of(LangCategory.BLOCK, "potted_ghostshroom"), "Potted Ghostshroom");
            put(of(LangCategory.BLOCK, "potted_morsel"), "Potted Morel");
            put(of(LangCategory.BLOCK, "potted_sky_firecap"), "Potted Sky Firecap");
            put(of(LangCategory.BLOCK, "potted_trumpet_shroom"), "Potted Trumpet Shroom");
            put(of(LangCategory.BLOCK, "potted_tubeshroom"), "Potted Tubeshroom");
            put(of(LangCategory.BLOCK, "potted_violet_caps"), "Potted Violet Caps");
            put(of(LangCategory.BLOCK, "potted_white_mushroom"), "Potted White Mushroom");
            put(of(LangCategory.BLOCK, "potted_yellow_amanita"), "Potted Yellow Amanita");

            put(of(LangCategory.BLOCK, "sconce"), "Sconce");
            put(of(LangCategory.BLOCK, "gilded_sconce"), "Gilded Sconce");
            put(of(LangCategory.BLOCK, "orcish_sconce"), "Orcish Sconce");

            put(of(LangCategory.BLOCK, "duckweed"), "Duckweed");
            put(of(LangCategory.BLOCK, "lily_pads"), "Lily Pads");
            put(of(LangCategory.BLOCK, "small_lily_pads"), "Small Lily Pads");
            put(of(LangCategory.BLOCK, "small_flowering_lily_pads"), "Small Flowering Lily Pads");

            put(of(LangCategory.BLOCK, "strawberry_bush"), "Strawberry Bush");
            put(of(LangCategory.BLOCK, "raspberry_bush"), "Raspberry Bush");
            put(of(LangCategory.BLOCK, "blackberry_bush"), "Blackberry Bramble");
            put(of(LangCategory.BLOCK, "blueberry_bush"), "Blueberry Bush");
            put(of(LangCategory.BLOCK, "tough_berry_bush"), "Tough Berry Bush");

            put(of(LangCategory.BLOCK, "glowworm_main"), "Glowworm Main");

            put(of(LangCategory.BLOCK, "floating_ice"), "Floating Ice");

            put(of(LangCategory.BLOCK, "dwarven_lantern"), "Dwarven Lantern");
            put(of(LangCategory.BLOCK, "crystal_lamp"), "Crystal Lamp");
            put(of(LangCategory.BLOCK, "silver_lantern"), "Silver Lantern");
            put(of(LangCategory.BLOCK, "elven_lantern"), "Elven Lantern");

            put(of(LangCategory.BLOCK, "forge"), "Forge");
            put(of(LangCategory.BLOCK, "dwarven_forge"), "Dwarven Forge");
            put(of(LangCategory.BLOCK, "elven_forge"), "Elven Forge");
            put(of(LangCategory.BLOCK, "orcish_forge"), "Orcish Forge");
            put(of(LangCategory.BLOCK, "bellows"), "Bellows");
            put(of(LangCategory.BLOCK, "quenching_barrel"), "Quenching Barrel");
            put(of(LangCategory.BLOCK, "treated_anvil"), "Treated Anvil");
            put(of(LangCategory.BLOCK, "dwarven_treated_anvil"), "Dwarven Treated Anvil");
            put(of(LangCategory.BLOCK, "elven_treated_anvil"), "Elven Treated Anvil");
            put(of(LangCategory.BLOCK, "orcish_treated_anvil"), "Orcish Treated Anvil");
            put(of(LangCategory.BLOCK, "artisan_table"), "Artisan Table");
            put(of(LangCategory.BLOCK, "orcish_artisan_table"), "Orcish Artisan Table");
            put(of(LangCategory.BLOCK, "inscription_table"), "Inscription Table");

            put(of(LangCategory.BLOCK, "structure_manager"), "Structure Manager");
            put(of(LangCategory.BLOCK, "structure_marker"), "Structure Marker");

            put(of(LangCategory.BLOCK, "larch_coffer"), "Larch Coffer");
            put(of(LangCategory.BLOCK, "pine_coffer"), "Pine Coffer");
            put(of(LangCategory.BLOCK, "spruce_coffer"), "Spruce Coffer");
            put(of(LangCategory.BLOCK, "fir_coffer"), "Fir Coffer");
            put(of(LangCategory.BLOCK, "beech_coffer"), "Beech Coffer");
            put(of(LangCategory.BLOCK, "chestnut_coffer"), "Chestnut Coffer");
            put(of(LangCategory.BLOCK, "oak_coffer"), "Oak Coffer");
            put(of(LangCategory.BLOCK, "willow_coffer"), "Willow Coffer");
            put(of(LangCategory.BLOCK, "reinforced_chest"), "Reinforced Chest");
            put(of(LangCategory.BLOCK, "small_crate"), "Small Crate");
            put(of(LangCategory.BLOCK, "thin_barrel"), "Thin Barrel");

            put(of(LangCategory.BLOCK, "fire_of_orthanc"), "Fire of Orthanc");
            put(of(LangCategory.BLOCK, "torch_of_orthanc"), "Torch of Orthanc");

            put(of(LangCategory.BLOCK, "wood_pile"), "Wood Pile");

            put(of(LangCategory.BLOCK, "tall_black_pine_door"), "Tall Black Pine Door");

            put(of(LangCategory.BLOCK, "oak_stable_door"), "Oak Stable Door");
            put(of(LangCategory.BLOCK, "reinforced_spruce_door"), "Reinforced Spruce Door");
            put(of(LangCategory.BLOCK, "reinforced_black_pine_door"), "Reinforced Black Pine Door");
            put(of(LangCategory.BLOCK, "simple_larch_gate"), "Simple Larch Gate");
            put(of(LangCategory.BLOCK, "rickety_simple_larch_door"), "Rickety Simple Larch Gate");
            put(of(LangCategory.BLOCK, "spruce_stable_door"), "Spruce Stable Door");

            put(of(LangCategory.BLOCK, "large_sturdy_door"), "Large Sturdy Door");

            put(of(LangCategory.BLOCK, "large_beech_fence_gate"), "Large Beech Fence Gate");

            put(of(LangCategory.BLOCK, "larch_hobbit_door"), "Larch Hobbit Door");
            put(of(LangCategory.BLOCK, "spruce_hobbit_door"), "Spruce Hobbit Door");

            put(of(LangCategory.BLOCK, "blue_hobbit_door"), "Blue Hobbit Door");
            put(of(LangCategory.BLOCK, "green_hobbit_door"), "Green Hobbit Door");
            put(of(LangCategory.BLOCK, "light_blue_hobbit_door"), "Light Blue Hobbit Door");
            put(of(LangCategory.BLOCK, "red_hobbit_door"), "Red Hobbit Door");
            put(of(LangCategory.BLOCK, "yellow_hobbit_door"), "Yellow Hobbit Door");

            put(of(LangCategory.BLOCK, "great_gondorian_gate"), "Great Gondorian Gate");

            put(of(LangCategory.BLOCK, "great_dwarven_gate"), "Great Dwarven Gate");
            put(of(LangCategory.BLOCK, "varnished_dwarven_door"), "Varnished Dwarven Door");
            put(of(LangCategory.BLOCK, "ruined_dwarven_door"), "Ruined Dwarven Door");
            put(of(LangCategory.BLOCK, "hidden_dwarven_door"), "Hidden Dwarven Door");

            put(of(LangCategory.BLOCK, "great_elven_gate"), "Great Elven Gate");

            put(of(LangCategory.BLOCK, "great_orcish_gate"), "Great Orcish Gate");

            put(of(LangCategory.BLOCK, "faction_banner"), "%s Banner");

            put(of(LangCategory.ITEM, "gondor_banner_pattern.desc"), "White Tree of Gondor");
            put(of(LangCategory.ITEM, "rohan_banner_pattern.desc"), "Rohan Horse Head");
            put(of(LangCategory.ITEM, "lothlorien_banner_pattern.desc"), "Tree of Lórien");
            put(of(LangCategory.ITEM, "mordor_banner_pattern.desc"), "The Great Eye of Sauron");
            put(of(LangCategory.ITEM, "misty_mountains_orcs_banner_pattern.desc"), "The symbols of the Orcs of the Misty Mountains");
            put(of(LangCategory.ITEM, "isengard_banner_pattern.desc"), "The White Hand of Saruman");
            put(of(LangCategory.ITEM, "goblin_skull_banner_pattern.desc"), "The Skull of a Goblin");
            put(of(LangCategory.ITEM, "anvil_banner_pattern.desc"), "Anvil Icons");
            put(of(LangCategory.ITEM, "bell_banner_pattern.desc"), "Bell Icons");
            put(of(LangCategory.ITEM, "bow_banner_pattern.desc"), "Bow Icons");
            put(of(LangCategory.ITEM, "dwarf_crown_banner_pattern.desc"), "Dwarf Crown Icons");
            put(of(LangCategory.ITEM, "great_horn_pattern.desc"), "Elk and Stag");
            put(of(LangCategory.ITEM, "oak_leaf.desc"), "Oak Leaf");
            put(of(LangCategory.ITEM, "antlers.desc"), "Lost Antlers");
            put(of(LangCategory.ITEM, "dragon_banner_pattern.desc"), "A great Dragon");
            put(of(LangCategory.ITEM, "pipeweed_banner_pattern.desc"), "A delicacy from the Shire");
            put(of(LangCategory.ITEM, "snail_banner_pattern.desc"), "The Slimy Overlord");
            put(of(LangCategory.ITEM, "spider_banner_pattern.desc"), "Spider of Mirkwood");

            put("middle-earth.music.menu.swept_away", "Swept Away");

            put(of(LangCategory.SOUNDS, "bellows_push"), "Bellows blowing");
            // NOTE: SoundsME registers the three chisel hits separately,
            //        so the whole family has to be declared, not a single "chisel_hit"
            put(of(LangCategory.SOUNDS, "chisel_hit_first"), "Chisel hits");
            put(of(LangCategory.SOUNDS, "chisel_hit_second"), "Chisel hits");
            put(of(LangCategory.SOUNDS, "chisel_hit_third"), "Chisel hits");
            put(of(LangCategory.SOUNDS, "chisel_enchant"), "Chisel enchants");
            put(of(LangCategory.SOUNDS, "nazgul_fade"), "Nazgûl fading");
            put(of(LangCategory.SOUNDS, "nazgul_scream"), "Nazgûl screaming");
            put(of(LangCategory.SOUNDS, "pipe_refill"), "Pipe refills");
            put(of(LangCategory.SOUNDS, "pipe_exhale"), "Pipe exhales");
            put(of(LangCategory.SOUNDS, "pipe_ignite"), "Pipe ignites");
            put(of(LangCategory.SOUNDS, "pipe_cough"), "Pipe coughs");
            put(of(LangCategory.SOUNDS, "orc_drum"), "Orc drums");
            put(of(LangCategory.SOUNDS, "great_horn_idle"), "Great Horn grunts");
            put(of(LangCategory.SOUNDS, "great_horn_hurt"), "Great Horn hurts");
            put(of(LangCategory.SOUNDS, "great_horn_call"), "Great Horn bugles");
            put(of(LangCategory.SOUNDS, "great_horn_death"), "Great Horn dies");

            put(of(LangCategory.SOUNDS, "cave_troll_death"), "Cave Troll dies");
            put(of(LangCategory.SOUNDS, "cave_troll_hurt"), "Cave Troll hurts");
            put(of(LangCategory.SOUNDS, "cave_troll_idle"), "Cave Troll grunts");
            put(of(LangCategory.SOUNDS, "cave_troll_roar"), "Cave Troll roars");
            put(of(LangCategory.SOUNDS, "cave_troll_step"), "Cave Troll steps");
            put(of(LangCategory.SOUNDS, "troll_slam"), "Troll slams");

            put(of(LangCategory.SCREEN, "structure_manager"), "Structure Manager");
            put(of(LangCategory.SCREEN, "structure_marker"), "Structure Marker");
            put(of(LangCategory.SCREEN, "bed_tag"), "Bed Tag");
            put(of(LangCategory.CONTAINER, "artisan_table"), "Artisan Table");
            put(of(LangCategory.CONTAINER, "inscription_table"), "Inscription Table");
            put(of(LangCategory.CONTAINER, "small_crate"), "Small Crate");
            put(of(LangCategory.CONTAINER, "thin_barrel"), "Thin Barrel");
            put(of(LangCategory.CONTAINER, "wood_pile"), "Wood Pile");
            put(of(LangCategory.SCREEN, "larch_coffer"), "Larch Coffer");
            put(of(LangCategory.SCREEN, "pine_coffer"), "Pine Coffer");
            put(of(LangCategory.SCREEN, "spruce_coffer"), "Spruce Coffer");
            put(of(LangCategory.SCREEN, "fir_coffer"), "Fir Coffer");
            put(of(LangCategory.SCREEN, "beech_coffer"), "Beech Coffer");
            put(of(LangCategory.SCREEN, "chestnut_coffer"), "Chestnut Coffer");
            put(of(LangCategory.SCREEN, "oak_coffer"), "Oak Coffer");
            put(of(LangCategory.SCREEN, "willow_coffer"), "Willow Coffer");
            put(of(LangCategory.SCREEN, "reinforced_chest"), "Reinforced Chest");
            put(of(LangCategory.SCREEN, "sack"), "Sack");
            put(of(LangCategory.SCREEN, "wood_pile"), "Wood Pile");
            put(of(LangCategory.SCREEN, "shaping_anvil"), "Shaping Anvil");
            put(of(LangCategory.SCREEN, "artisan_table.weapons"), "Weapons");
            put(of(LangCategory.SCREEN, "artisan_table.sword"), "Sword");
            put(of(LangCategory.SCREEN, "artisan_table.axe"), "Axe");
            put(of(LangCategory.SCREEN, "artisan_table.spear"), "Spear");
            put(of(LangCategory.SCREEN, "artisan_table.bow"), "Bow");
            put(of(LangCategory.SCREEN, "artisan_table.crossbow"), "Crossbow");
            put(of(LangCategory.SCREEN, "artisan_table.tools"), "Tools");
            put(of(LangCategory.SCREEN, "artisan_table.pickaxe"), "Pickaxe");
            put(of(LangCategory.SCREEN, "artisan_table.shovel"), "Shovel");
            put(of(LangCategory.SCREEN, "artisan_table.hoe"), "Hoe");
            put(of(LangCategory.SCREEN, "artisan_table.chisel"), "Chisel");
            put(of(LangCategory.SCREEN, "artisan_table.armors"), "Armors");
            put(of(LangCategory.SCREEN, "artisan_table.helmet"), "Helmet");
            put(of(LangCategory.SCREEN, "artisan_table.chestplate"), "Chestplate");
            put(of(LangCategory.SCREEN, "artisan_table.leggings"), "Leggings");
            put(of(LangCategory.SCREEN, "artisan_table.boots"), "Boots");
            put(of(LangCategory.SCREEN, "artisan_table.mount_armor"), "Mount Armor");
            put(of(LangCategory.SCREEN, "artisan_table.shields"), "Shields");
            put(of(LangCategory.SCREEN, "artisan_table.light_shield"), "Light Shield");
            put(of(LangCategory.SCREEN, "artisan_table.medium_shield"), "Medium Shield");
            put(of(LangCategory.SCREEN, "artisan_table.heavy_shield"), "Heavy Shield");
            put(of(LangCategory.SCREEN, "artisan_table.misc"), "Misc");
            put(of(LangCategory.SCREEN, "artisan_table.hat"), "Hat");
            put(of(LangCategory.SCREEN, "artisan_table.helmet_attachment"), "Helmet Attachment");
            put(of(LangCategory.SCREEN, "artisan_table.back_attachment"), "Back Attachment");
            put(of(LangCategory.SCREEN, "artisan_table.pipe"), "Pipe");
            
            put(of(LangCategory.TOOLTIP, "type"), "Type: ");
            put(of(LangCategory.TOOLTIP, "faction"), "Faction: ");
            put(of(LangCategory.TOOLTIP, "sub_faction"), "Sub Faction: ");
            put(of(LangCategory.TOOLTIP, "race"), "Race: ");
            put(of(LangCategory.TOOLTIP, "customizations"), "Custom Parts: ");
            put(of(LangCategory.TOOLTIP, "reach"), "Reach: ");
            put(of(LangCategory.TOOLTIP, "dyed"), "Dyed: ");
            put(of(LangCategory.TOOLTIP, "artisan"), "Artisan: ");
            put(of(LangCategory.TOOLTIP, "author"), "Author: ");
            put(of(LangCategory.TOOLTIP, "blocks_range"), " Blocks");
            put(of(LangCategory.TOOLTIP, "backstab"), "+50% damage when backstabbing");
            put(of(LangCategory.TOOLTIP, "door_size"), "Door size: ");

            put(of(LangCategory.TOOLTIP, "tier_clothing"), "Clothing");
            put(of(LangCategory.TOOLTIP, "tier_basic"), "Basic Armor");
            put(of(LangCategory.TOOLTIP, "tier_light"), "Light Armor");
            put(of(LangCategory.TOOLTIP, "tier_medium"), "Medium Armor");
            put(of(LangCategory.TOOLTIP, "tier_sturdy"), "Sturdy Armor");
            put(of(LangCategory.TOOLTIP, "tier_heavy"), "Heavy Armor");
            put(of(LangCategory.TOOLTIP, "tier_mithril"), "Mithril");

            put(of(LangCategory.TOOLTIP, "artefact"), "Artefact");
            put(of(LangCategory.TOOLTIP, "broken"), "Broken");

            put(of(LangCategory.TOOLTIP, "sword"), "Sword");
            put(of(LangCategory.TOOLTIP, "axe"), "Axe");
            put(of(LangCategory.TOOLTIP, "dagger"), "Dagger");
            put(of(LangCategory.TOOLTIP, "spear"), "Spear");
            put(of(LangCategory.TOOLTIP, "longsword"), "Longsword");
            put(of(LangCategory.TOOLTIP, "troll_weapon"), "Troll Weapon");

            put(of(LangCategory.TOOLTIP, "bow"), "Bow");
            put(of(LangCategory.TOOLTIP, "longbow"), "Longbow");
            put(of(LangCategory.TOOLTIP, "crossbow"), "Crossbow");

            put(of(LangCategory.TOOLTIP, "light_shield"), "Light Shield");
            put(of(LangCategory.TOOLTIP, "medium_shield"), "Medium Shield");
            put(of(LangCategory.TOOLTIP, "heavy_shield"), "Heavy Shield");

            put(of(LangCategory.TOOLTIP, "generic"), "Generic");

            put(of(LangCategory.TOOLTIP, "dwarven"), "Dwarven");
            put(of(LangCategory.TOOLTIP, "elven"), "Elven");
            put(of(LangCategory.TOOLTIP, "orc"), "Orc");

            put(of(LangCategory.TOOLTIP, "color"), "Color");

            put(of(LangCategory.TOOLTIP, "mount_armor_addon_top"), "Top Armor Addon, Enabled");
            put(of(LangCategory.TOOLTIP, "mount_armor_addon_side"), "Side Armor Addon, Enabled");

            put(of(LangCategory.TOOLTIP, "anvil_hammer"), "Left click the anvil with a");
            put(of(LangCategory.TOOLTIP, "anvil_hammer_2"), "Smithing Hammer to shape the metal.");


            put(of(LangCategory.TOOLTIP, "temp_1"), "Warm");
            put(of(LangCategory.TOOLTIP, "temp_2"), "Hot");
            put(of(LangCategory.TOOLTIP, "temp_3"), "Very Hot");
            put(of(LangCategory.TOOLTIP, "temp_4"), "Searing Hot");
            put(of(LangCategory.TOOLTIP, "temp_5"), "Blazing Hot");
            put(of(LangCategory.TOOLTIP, "shaping_progress"), "Shaped: %s%%");
            put(of(LangCategory.TOOLTIP, "quench_to_finish"), "Quench to finish");
            put(of(LangCategory.TOOLTIP, "soft_metal"), "Soft Metal: Can be hammered cold");

            put(of(LangCategory.TOOLTIP, "biome"), "Biome");

            //TODO try to automate
            put(of(LangCategory.TRIM_PATTERN, "smithing_part"), "Smithing Part");
            put(of(LangCategory.TRIM_MATERIAL, "copper"), "Copper");
            put(of(LangCategory.TRIM_MATERIAL, "iron"), "Iron");
            put(of(LangCategory.TRIM_MATERIAL, "gold"), "Gold");
            put(of(LangCategory.TRIM_MATERIAL, "netherite"), "Netherite");
            put(of(LangCategory.TRIM_MATERIAL, "jade"), "Jade");
            put(of(LangCategory.TRIM_MATERIAL, "tin"), "Tin");
            put(of(LangCategory.TRIM_MATERIAL, "zinc"), "Zinc");
            put(of(LangCategory.TRIM_MATERIAL, "lead"), "Lead");
            put(of(LangCategory.TRIM_MATERIAL, "silver"), "Silver");
            put(of(LangCategory.TRIM_MATERIAL, "bronze"), "Bronze");
            put(of(LangCategory.TRIM_MATERIAL, "brass"), "Brass");
            put(of(LangCategory.TRIM_MATERIAL, "steel"), "Steel");
            put(of(LangCategory.TRIM_MATERIAL, "crude"), "Crude");
            put(of(LangCategory.TRIM_MATERIAL, "burzum_steel"), "Búrzum-Steel");
            put(of(LangCategory.TRIM_MATERIAL, "edhel_steel"), "Edhel-Steel");
            put(of(LangCategory.TRIM_MATERIAL, "khazad_steel"), "Khazâd-Steel");
            put(of(LangCategory.TRIM_MATERIAL, "morgul_steel"), "Morgul Steel");
            put(of(LangCategory.TRIM_MATERIAL, "mithril"), "Mithril");
            put(of(LangCategory.TRIM_MATERIAL, "thikil_mahalul"), "Thikil-Mahalul");

            put(of(LangCategory.FACTION, "example.fallback"), "Example...");
            put(of(LangCategory.FACTION, "misty_mountains_goblins.fallback"), "Misty Mts. Goblins");

            put(of(LangCategory.SPAWN, "coordinates_base.dynamic"), "[x,z] ");
            put(of(LangCategory.SPAWN, "coordinates_base_values.dynamic"), "%s, %s");
            put(of(LangCategory.SPAWN, "coordinates_base.custom"), "[x,y,z] ");
            put(of(LangCategory.SPAWN, "coordinates_base_values.custom"), "%s, %s, %s");

            put(of(LangCategory.SPAWN, "none"), "None");

            put(of(LangCategory.TOOLTIP, "race_stats.attribute_header"), "Attributes : ");
            put(of(LangCategory.TOOLTIP, "race_stats.no_attribute_change"), "Nothing changes!");

            put(of(LangCategory.TOOLTIP, "arkenstone_lore_0"), "The fairest of gems found beneath");
            put(of(LangCategory.TOOLTIP, "arkenstone_lore_1"), "the lonely mountain.");

            put(of(LangCategory.TOOLTIP, "dagamarth_lore_0"), "A storied blade forged by Narvi and Celebrimbor,");
            put(of(LangCategory.TOOLTIP, "dagamarth_lore_1"), "thought lost.");
            put(of(LangCategory.TOOLTIP, "herugrim_lore_0"), "A sword set with green jewels, passed down through");
            put(of(LangCategory.TOOLTIP, "herugrim_lore_1"), "the line of Eorl for generations.");
            put(of(LangCategory.TOOLTIP, "nazgul_sword_lore_0"), "Cold as death,");
            put(of(LangCategory.TOOLTIP, "nazgul_sword_lore_1"), "with a wicked point.");

            put(of(LangCategory.TOOLTIP, "mace_of_sauron_lore_0"), "Wielded by the Dark Lord,");
            put(of(LangCategory.TOOLTIP, "mace_of_sauron_lore_1"), "this weapon has claimed many lives.");
            put(of(LangCategory.TOOLTIP, "hammer_of_helm_hammerhand_lore_0"), "Once wielded by a King of Rohan,");
            put(of(LangCategory.TOOLTIP, "hammer_of_helm_hammerhand_lore_1"), "who fell in the Deep.");

            put(of(LangCategory.TOOLTIP, "anguirel_lore_0"), "A unique black blade forged in");
            put(of(LangCategory.TOOLTIP, "anguirel_lore_1"), "elder days from a meteorite.");
            put(of(LangCategory.TOOLTIP, "glamdring_lore_0"), "The Foe-Hammer, mate of Orcrist,");
            put(of(LangCategory.TOOLTIP, "glamdring_lore_1"), "once borne by the King of Gondolin.");
            put(of(LangCategory.TOOLTIP, "long_forgotten_longsword_lore_0"), "A mysterious melted and shattered");
            put(of(LangCategory.TOOLTIP, "long_forgotten_longsword_lore_1"), "longsword.");
            put(of(LangCategory.TOOLTIP, "longsword_of_elder_kings_lore_0"), "A well-crafted blade,");
            put(of(LangCategory.TOOLTIP, "longsword_of_elder_kings_lore_1"), "said to have belonged to the King of Nargothrond.");
            put(of(LangCategory.TOOLTIP, "narsil_lore_0"), "The Red and White Flame, borne by the King of the Dúnedain.");
            put(of(LangCategory.TOOLTIP, "narsil_lore_1"), "It was broken upon the slopes of Mount Doom.");
            put(of(LangCategory.TOOLTIP, "noldorin_longsword_lore_0"), "Such blades were once borne into battle by");
            put(of(LangCategory.TOOLTIP, "noldorin_longsword_lore_1"), "the Noldor in ages past.");
            put(of(LangCategory.TOOLTIP, "orcrist_lore_0"), "The Goblin-Cleaver, mate of Glamdring,");
            put(of(LangCategory.TOOLTIP, "orcrist_lore_1"), "once used by Thorin Oakenshield.");

            put(of(LangCategory.TOOLTIP, "barrow_blade_lore_0"), "Leaf-shaped and set with fiery jewels,");
            put(of(LangCategory.TOOLTIP, "barrow_blade_lore_1"), "these were made for the princes of Cardolan.");
            put(of(LangCategory.TOOLTIP, "morgul_knife_lore_0"), "A knife forged with wicked sorcery,");
            put(of(LangCategory.TOOLTIP, "morgul_knife_lore_1"), "often carried by the Ringwraiths.");
            put(of(LangCategory.TOOLTIP, "sting_lore_0"), "An elvish knife, made in Gondolin long ago,");
            put(of(LangCategory.TOOLTIP, "sting_lore_1"), "carried by Bilbo Baggins of the Shire.");

            put(of(LangCategory.TOOLTIP, "aeglos_lore_0"), "Called \"Snow-Point\" this legendary spear was carried into battle by");
            put(of(LangCategory.TOOLTIP, "aeglos_lore_1"), "King Gil-galad through many ages.");

            put(of(LangCategory.TOOLTIP, "cuthann_lore_0"), "The Shield of the Moon, mate to Anorthann,");
            put(of(LangCategory.TOOLTIP, "cuthann_lore_1"), "forged long ago in Nargothrond.");
            put(of(LangCategory.TOOLTIP, "anorthann_lore_0"), "The Shield of the Sun, mate to Cúthann,");
            put(of(LangCategory.TOOLTIP, "anorthann_lore_1"), "forged long ago in Nargothrond.");
            put(of(LangCategory.TOOLTIP, "shield_of_durins_guard_lore_0"), "A mithril-trimmed shield bearing the proud");
            put(of(LangCategory.TOOLTIP, "shield_of_durins_guard_lore_1"), "icon of Durin's line.");
            put(of(LangCategory.TOOLTIP, "shield_of_the_king_under_the_mountain_lore_0"), "An iconic shield emblazoned with a");
            put(of(LangCategory.TOOLTIP, "shield_of_the_king_under_the_mountain_lore_1"), "gilded raven.");

            put(of(LangCategory.TOOLTIP, "helmet_of_helm_hammerhand_lore_0"), "Helm of a mighty King of Rohan,");
            put(of(LangCategory.TOOLTIP, "helmet_of_helm_hammerhand_lore_1"), "sign of great power.");

            put(of(LangCategory.DESCRIPTION, "gondor.description_0"), "A last bastion for the Men of the West, the Kings of Gondor long stood watch over the neighbouring darkness. Though their line is broken, the stalwart Gondorians stand strong and fight to keep Mordor at bay.");
            put(of(LangCategory.DESCRIPTION, "mordor.description_0"), "In the land of Mordor, where the shadows lie. An arid wasteland of ash and dust lay around Mount Doom. The Black Legions await the orders of The Dark Lord in Barad-dûr with its watchful Great Eye. The Nazgûl are seeking the One Ring and ready for the upcoming war");
            put(of(LangCategory.DESCRIPTION, "longbeards.erebor.description_0"), "Erebor, or the Lonely Mountain, is the Dwarven kingdom of Durin’s Folk. Reclaimed from Smaug by Thorin Oakenshield, it is now a prosperous center of wealth and craftsmanship, ruled by King Dáin Ironfoot. It forms a crucial alliance with the neighboring kingdom of Dale.");
            put(of(LangCategory.DESCRIPTION, "longbeards.description_0"), "The Longbeards, descended from Durin the Deathless, are the most noble of the Dwarven clans. Renowned for their mastery of stone and metal, their realms include Erebor and Khazad-dûm. They are most loyal to their kin and traditions.");
            put(of(LangCategory.DESCRIPTION, "dale.description_0"), "Dale is a flourishing kingdom of Men located near Erebor, rebuilt after its destruction by Smaug. Known for skilled archers and trade, it is ruled by Bard's descendants and maintains close ties with the Dwarves of Erebor.");
            put(of(LangCategory.DESCRIPTION, "lothlorien.description_0"), "Lothlórien, the Golden Wood, is an enchanted Elven realm ruled by Galadriel and Celeborn. Sheltered by powerful enchantments and nestled within the golden mallorn trees, it is one of the last strongholds of the Elves in Middle-earth, renowned for its beauty and serenity.");
            put(of(LangCategory.DESCRIPTION, "rohan.description_0"), "Rohan, also called the Riddermark, is a kingdom of Men renowned for its skilled horse-lords and cavalry. Located north of Gondor, it is ruled by the line of Eorl. Though once strong allies with Gondor, Rohan now faces growing internal and external threats.");
            put(of(LangCategory.DESCRIPTION, "isengard.description_0"), "Once a fortress of Númenor, the keys of the black tower of Orthanc passed to the White Wizard Saruman in the Third Age. Tempted by dark power, he weaves deceit and plots war from his seat in Isengard upon the neighbouring free peoples.");
            put(of(LangCategory.DESCRIPTION, "hobgoblin_tribes.gundabad.description_0"), "The Goblins of the Misty Mountains are a warlike race of Orcs inhabiting the caves and tunnels beneath the mountains. Once scattered, they now rebuild their strength, preying on travelers and allying with Sauron’s forces.");
            put(of(LangCategory.DESCRIPTION, "goblin_town.description_0"), "Goblin-Town was a dwelling of the Northern Orcs in the Misty Mountains.  A network of branching caves and tunnels carved by the goblins with many entrances like the Front Porch. They often left their homes to raid the Anduin and plunder homes.");
            put(of(LangCategory.DESCRIPTION, "moria.description_0"), "Khazad-Dûm, mansion of the Longbeards, spanning from the east range to the west. However, the dwarves dug too deep. Now in ruin, the ancient halls are home to Goblins, Trolls, and nameless things. With them the city earned a new name, Moria.");
            put(of(LangCategory.DESCRIPTION, "shire.description_0"), "The Shire is a peaceful land inhabited by Hobbits, located in the northwest of Middle-earth. Known for its pastoral beauty and the simple, unadventurous lives of its people. It remains largely untouched by the turmoil of the outside world.");
            put(of(LangCategory.DESCRIPTION, "woodland_realm.description_0"), "Eryn Galen, or Greenwood was once a vibrant forest that housed many creatures, the Sylvan elves of the woodland realm reigning as the greatest among them. Now, through foul sorcery the land has been twisted into Mirkwood, where spiders and orcs lurk beneath its canopy");

            put(of(LangCategory.COMMAND, "fail"), "Command couldn't be sent properly");

            put(of(LangCategory.COMMAND, "faction.banner.success"), "Successfully fetched the <%s> banner");
            put(of(LangCategory.COMMAND, "faction.banner.fail_error"), "Couldn't find the faction <%s>");
            put(of(LangCategory.COMMAND, "faction.banner.fail_id"), "An error occured while fetching the banner for <%s>");

            put(of(LangCategory.COMMAND, "join.faction.join.success"), "%s successfully joined the %s Faction");

            put(of(LangCategory.COMMAND, "clear.faction.success"), "Successfully cleared your faction data");
            put(of(LangCategory.COMMAND, "clear.player.faction.success"), "Successfully cleared %s faction data");

            put(of(LangCategory.COMMAND, "open_target.onboarding.success"), "Successfully opened the onboarding screen for %s.");
            put(of(LangCategory.COMMAND, "open_target.onboarding.error"), "Impossible to open the onboarding screen for %s, their faction is already chosen.");
            put(of(LangCategory.COMMAND, "open.onboarding.error"), "Impossible to open the onboarding screen, you already have your chosen faction.");
            put("generator." + MiddleEarth.MOD_ID + ".middle_earth", "Middle-earth");
            put("gamerule." + MiddleEarth.MOD_ID + ".start_in_middle_earth", "Start in Middle-earth");
            put("gamerule." + MiddleEarth.MOD_ID + ".start_in_middle_earth.description", "Players without a faction choose one when they join and are sent to its spawn in Middle-earth.");

            put(of(LangCategory.COMMAND, "get.faction.success"), "Your initial faction is %s");
            put(of(LangCategory.COMMAND, "get.faction.no_faction"), "You have no initial faction");
            put(of(LangCategory.COMMAND, "get.player.faction.success"), "%s initial faction is %s");
            put(of(LangCategory.COMMAND, "get.player.faction.no_faction"), "%s has no initial faction");

            put(of(LangCategory.COMMAND, "get.spawn.overworld.success"), "Your overworld spawn is [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "get.spawn.overworld.no_spawn"), "You have no overworld spawn assigned, default is at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "get.player.spawn.overworld.success"), "%s overworld spawn is [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "get.player.spawn.overworld.no_spawn"), "%s has no overworld spawn assigned, default is at [%s, %s, %s](xyz)");

            put(of(LangCategory.COMMAND, "get.spawn.middle_earth.success"), "Your Middle-earth spawn is <%s> at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "get.spawn.middle_earth.no_spawn"), "No Middle-earth spawn assigned");
            put(of(LangCategory.COMMAND, "get.player.spawn.middle_earth.success"), "%s Middle-earth spawn is <%s> at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "get.player.spawn.middle_earth.no_spawn"), "%s has no Middle-earth spawn assigned");

            put(of(LangCategory.COMMAND, "set.spawn.overworld.success"), "Your new Overworld return spawn is at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "set.player.spawn.overworld.success"), "%s new Overworld return spawn is at [%s, %s, %s](xyz)");

            put(of(LangCategory.COMMAND, "set.spawn.middle_earth.success"), "Your Middle-earth spawn has been set to <%s> at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "set.spawn.middle_earth.no_faction"), "You cannot assign yourself a Middle-earth spawn without having joined an initial faction");
            put(of(LangCategory.COMMAND, "set.spawn.middle_earth.no_spawn_found"), "Couldn't find the spawn <%s>");
            put(of(LangCategory.COMMAND, "set.player.spawn.middle_earth.success"), "%s Middle-earth spawn has been set to <%s> at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "set.player.spawn.middle_earth.no_faction"), "You cannot assign a Middle-earth spawn to %s when they have not joined an initial faction");

            put(of(LangCategory.COMMAND, "reset.spawn.overworld.success"), "Your Overworld return spawn is reset to [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "reset.player.spawn.overworld.success"), "%s Overworld return spawn is reset to [%s, %s, %s](xyz)");

            put(of(LangCategory.COMMAND, "reset.spawn.middle_earth.success"), "Your Middle-earth spawn has been reset to <%s> at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "reset.spawn.middle_earth.no_faction"), "You cannot reset your Middle-earth spawn when you have not joined an initial faction");
            put(of(LangCategory.COMMAND, "reset.player.spawn.middle_earth.success"), "%s Middle-earth spawn has been reset to <%s> at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "reset.player.spawn.middle_earth.no_faction"), "You cannot reset the Middle-earth spawn of %s when they have not joined an initial faction");

            put(of(LangCategory.COMMAND, "teleport.spawn.middle_earth.success"), "You got teleported to your Middle-earth spawn <%s>");
            put(of(LangCategory.COMMAND, "teleport.spawn.middle_earth.no_spawn"), "You have no Middle-earth spawn assigned");
            put(of(LangCategory.COMMAND, "teleport.player.spawn.middle_earth.success"), "%s got teleported to their Middle-earth spawn <%s> at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "teleport.player.spawn.middle_earth.no_spawn"), "%s has no Middle-earth spawn assigned");

            put(of(LangCategory.COMMAND, "teleport.spawn.overworld.success"), "You got teleported to your Overworld return spawn");
            put(of(LangCategory.COMMAND, "teleport.spawn.overworld.error"), "There was an error while teleporting you to the Overworld return spawn");
            put(of(LangCategory.COMMAND, "teleport.player.spawn.overworld.success"), "%s got teleported to their Overworld return spawn at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "teleport.player.spawn.overworld.no_spawn"), "There was an error while teleporting %s to their Overworld return spawn");

            put(of(LangCategory.COMMAND, "teleport.to.spawn.middle_earth.success"), "You got teleported to <%s> at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "teleport.to.spawn.middle_earth.error"), "You couldn't be teleported to <%s>");
            put(of(LangCategory.COMMAND, "teleport.player.to.spawn.middle_earth.success"), "%s got teleported to <%s> at [%s, %s, %s](xyz)");
            put(of(LangCategory.COMMAND, "teleport.player.to.spawn.middle_earth.error"), "%s couldn't be teleported to <%s>");

            put(of(LangCategory.COMMAND, "race.set.success"), "Your race is set to %s");
            put(of(LangCategory.COMMAND, "race.set.fail"), "Failed to set race to %s");
            put(of(LangCategory.COMMAND, "race.set.target.success"), "%s race is set to %s");
            put(of(LangCategory.COMMAND, "race.set.target.fail"), "Failed to set race to %s");

            put(of(LangCategory.COMMAND, "race.get.success"), "Your race is %s");
            put(of(LangCategory.COMMAND, "race.get.fail"), "You don't have a race");
            put(of(LangCategory.COMMAND, "race.get.target.success"), "%s race is %s");
            put(of(LangCategory.COMMAND, "race.get.target.fail"), "%s don't have a race");

            put(of(LangCategory.COMMAND, "race.reset.success"), "Your race is reset");
            put(of(LangCategory.COMMAND, "race.reset.fail"), "Failed to reset your race");
            put(of(LangCategory.COMMAND, "race.reset.target.success"), "%s race is reset");
            put(of(LangCategory.COMMAND, "race.reset.target.fail"), "Failed to reset race for %s");

            put(of(LangCategory.COMMAND, "back_attachment.success"), "Back Attachment successfully applied, ");
            put(of(LangCategory.COMMAND, "back_attachment.fail"), "Failed to apply Back Attachment.");

            put(of(LangCategory.COMMAND, "helmet_attachment.success"), "Helmet Attachment successfully applied, ");
            put(of(LangCategory.COMMAND, "helmet_attachment.fail"), "Failed to apply Helmet Attachment.");

            put(of(LangCategory.COMMAND, "back_attachment.hand_empty"), "Hand Empty. Take a Middle-earth Mod chestplate in your main hand to apply a Back Attachment.");
            put(of(LangCategory.COMMAND, "helmet_attachment.hand_empty"), "Hand Empty. Take a Middle-earth Mod helmet in your main hand to apply a Helmet Attachment.");

            put(of(LangCategory.COMMAND, "back_attachment.wrong_item"), "Wrong Item type. Take a Middle-earth Mod chestplate in your main hand to apply a Back Attachment.");
            put(of(LangCategory.COMMAND, "helmet_attachment.wrong_item"), "Wrong Item type. Take a Middle-earth Mod helmet in your main hand to apply a Helmet Attachment.");

            put(of(LangCategory.COMMAND, "locate_biome.not_in_middle_earth"), "This only works in Middle-earth.");
            put(of(LangCategory.COMMAND, "locate_biome.not_on_map"), "%s is not on the Middle-earth map (it comes from height, water or caves). Use /locate biome instead.");

            put(of(LangCategory.ALERT, "large_door.blocked"), "Something seems to prevent the door from moving.");

            put(of(LangCategory.ALERT, "hood_down"), "Hood down.");
            put(of(LangCategory.ALERT, "hood_up"), "Hood up.");

            put(of(LangCategory.ALERT, "seat.occupied"), "This seat is occupied.");
            put(of(LangCategory.ALERT, "seat.space_not_empty"), "Block above the seat is not empty.");

            put(of(LangCategory.EVENT, "join.faction.success"), "You have joined %s");
            put(of(LangCategory.EVENT, "leave.faction.success"), "You have left %s");

            put(of(LangCategory.EXCEPTION, "no_faction.target"), "%s has no faction");
            put(of(LangCategory.EXCEPTION, "no_faction.source"), "You have no faction");
            put(of(LangCategory.EXCEPTION, "faction_identifier"), "%s is not a valid faction identifier");
            put(of(LangCategory.EXCEPTION, "spawn_identifier"), "%s is not a valid spawn identifier");
            put(of(LangCategory.EXCEPTION, "identical_faction.target"), "%s already joined %s");
            put(of(LangCategory.EXCEPTION, "identical_faction.source"), "You already joined %s");

            put(of(LangCategory.UI, "onboarding_selection.title"), "Onboarding Screen");
            put(of(LangCategory.UI, "continue_character"), "Continue");
            put(of(LangCategory.UI, "reset_character"), "Reset Affiliation");

            put(of(LangCategory.UI, "return_confirmation.title"), "Onboarding Screen");
            put(of(LangCategory.UI, "return_confirmation.continue_character.title"), "Return Button");
            put(of(LangCategory.UI, "return_confirmation.continue_character.content"), "Go to Overworld");

            put(of(LangCategory.UI, "map_screen.button.fullscreen_toggle"), "Toggle Fullscreen Button");
            put(of(LangCategory.UI, "map_screen.button.map_overlay_toggle"), "Map Overlay Toggle Button");
            put(of(LangCategory.UI, "map_screen.button.recenter_on_player"), "Recenter on Player Button");
            put(of(LangCategory.UI, "map_screen.button.zoom_in"), "Zoom In Button");
            put(of(LangCategory.UI, "map_screen.button.zoom_out"), "Zoom Out Button");
            put(of(LangCategory.UI, "map_screen.tooltip.coordinates_title"), "Coordinates");
            put(of(LangCategory.UI, "map_screen.tooltip.coordinates_label"), "[x,z] ");
            put(of(LangCategory.UI, "map_screen.tooltip.coordinates_content"), "%s, %s");
            put(of(LangCategory.UI, "map_screen.tooltip.biome_label"), "[Biome] ");
            put(of(LangCategory.UI, "map_screen.tooltip.biome_content"), "%s");
            put(of(LangCategory.UI, "map_screen.tooltip.teleport_keybind"), "[%s] to teleport");
            put(of(LangCategory.UI, "map_screen.map_title_text"), "Middle-earth Map");

            put(of(LangCategory.UI, "structure_manager.label_selected_id"), "Selected : %s");
            put(of(LangCategory.UI, "structure_marker.kind_label"), "Kind");
            put(of(LangCategory.UI, "structure_marker.value_label"), "Value");
            put(of(LangCategory.UI, "structure_marker.respawns"), "Respawns : %s");
            put(of(LangCategory.UI, "structure_marker.facing"), "Facing : %s");
            put(of(LangCategory.UI, "structure_marker.save"), "Save");
            put(of(LangCategory.UI, "structure_marker.title"), "Structure marker");
            put(of(LangCategory.UI, "structure_marker.title_new"), "New structure marker");
            put(of(LangCategory.UI, "structure_marker.about"), "At %s, %s, %s");
            put(of(LangCategory.UI, "structure_marker.value_people"), "Who is born here");
            put(of(LangCategory.UI, "structure_marker.value_animal"), "Which animal");
            put(of(LangCategory.UI, "structure_marker.nothing_more"), "Nothing more to set. The block is gone once the build is generated");
            put(of(LangCategory.UI, "structure_marker.count_tip"), "How many are set down here. Hold shift to go by eight");
            put(of(LangCategory.UI, "structure_marker.facing_tip"), "The way the marker faces. Click to turn it");
            put(of(LangCategory.UI, "structure_marker.respawns_tip"), "Whether new animals come when these are gone");
            put(of(LangCategory.UI, "structure_marker.about_guard_post"), "A guard on duty stands here, looking the way the marker faces. One guard to a post. The lord calls at each on its rounds");
            put(of(LangCategory.UI, "structure_marker.about_entrance"), "A way into the build. A guard on duty stands here as at a guard post, looking the way the marker faces");
            put(of(LangCategory.UI, "structure_marker.about_spawn_npc"), "This many of the chosen people are born here, and again when they die. They need no bed");
            put(of(LangCategory.UI, "structure_marker.about_spawn_animal"), "This many of the chosen animal are born here. They come again only if set to respawn");
            put(of(LangCategory.UI, "structure_marker.about_off_limits"), "Npcs leave the block it faces alone. A door stays shut, and a seat, store, table or workplace goes unused");
            put(of(LangCategory.UI, "structure_marker.remove"), "Remove");
            put(of(LangCategory.UI, "structure_marker.no_room"), "No room for a marker there");
            put(of(LangCategory.UI, "structure_marker.off_limits"), "%s is off limits to npcs now");
            put(of(LangCategory.UI, "structure_marker.in_use"), "%s is for npcs to use again");
            put(of(LangCategory.UI, "structure_block.name"), "The template this block saves to or loads from, as namespace:folder/name");
            put(of(LangCategory.UI, "structure_block.position"), "Where the box starts, counted in blocks from this structure block. 0 1 0 is the block above it");
            put(of(LangCategory.UI, "structure_block.size"), "How many blocks the box spans from its start, along X, Y and Z. Done cuts a box of over 48 down to 48: set bigger ones with the builder's tool");
            put(of(LangCategory.UI, "structure_block.integrity"), "How much of the template is placed. 1 places all of it, less leaves blocks out at random");
            put(of(LangCategory.UI, "structure_block.seed"), "Which blocks are left out when integrity is under 1. 0 is different every time");
            put(of(LangCategory.UI, "structure_block.data"), "A label the game's own structures read. This mod does not use it");
            put(of(LangCategory.UI, "structure_block.save"), "Writes the blocks in the box to the template named above");
            put(of(LangCategory.UI, "structure_block.load"), "Shows where the template would go. Pressed again, places it");
            put(of(LangCategory.UI, "structure_block.rotation"), "Turns the template by this much when it is loaded");
            put(of(LangCategory.UI, "structure_block.mirror"), "Flips the template when it is loaded");
            put(of(LangCategory.UI, "structure_block.detect"), "Fits the box between two Corner blocks that have the same name as this one");
            put(of(LangCategory.UI, "structure_block.entities"), "Whether mobs and other entities in the box are saved or loaded with the blocks. Builds leave them out");
            put(of(LangCategory.UI, "structure_block.strict"), "Places the blocks exactly as saved, without letting them settle against their neighbours");
            put(of(LangCategory.UI, "structure_block.show_air"), "Shows the air and structure void inside the box");
            put(of(LangCategory.UI, "structure_block.show_box"), "Shows the outline of the box in the world");
            put(of(LangCategory.UI, "structure_block.mode.save"), "Save: writes a box of the world to a template. Click for the next mode");
            put(of(LangCategory.UI, "structure_block.mode.load"), "Load: places a template in the world. Click for the next mode");
            put(of(LangCategory.UI, "structure_block.mode.corner"), "Corner: marks a corner of a build for a Save block's Detect. Click for the next mode");
            put(of(LangCategory.UI, "structure_block.mode.data"), "Data: a label the game's own structures read, not used by this mod. Click for the next mode");
            put(of(LangCategory.UI, "jigsaw_fits.some"), "Plugs that fit this one: %s");
            put(of(LangCategory.UI, "jigsaw_fits.none"), "No plug of what is loaded fits this one");
            put(of(LangCategory.UI, "structure_bounds.first"), "Bounds: left-click the first corner, then the opposite one. Press %s to cancel");
            put(of(LangCategory.UI, "structure_bounds.second"), "Bounds: left-click the opposite corner");
            put(of(LangCategory.UI, "structure_bounds.stopped"), "Bounds left as they were");
            put(of(LangCategory.UI, "structure_bounds.set"), "%s is now saved as %s");
            put(of(LangCategory.UI, "structure_bounds.in_the_way"), "%s is in the way of those bounds");
            put(of(LangCategory.UI, "structure_bounds.too_big"), "Bounds are at most %s blocks a side");
            put(of(LangCategory.UI, "structure_bounds.same_corner"), "Both corners are the same block. Bounds left as they were");
            put(of(LangCategory.UI, "structure_bounds.view_only"), "An assembled structure is only to look at. Use /structedit view spaced");
            put(of(LangCategory.UI, "structure_bounds.no_build"), "That block is in no build that is loaded");
            put(of(LangCategory.UI, "build_section.title"), "New section");
            put(of(LangCategory.UI, "build_section.title_edit"), "Section");
            put(of(LangCategory.UI, "build_section.create_tip"), "Makes the box a section of its own under this name. Enter does the same");
            put(of(LangCategory.UI, "build_section.rename_tip"), "Gives the section this name. Enter does the same");
            put(of(LangCategory.UI, "build_section.remove_tip"), "Takes the box of the section away. What is built in it stays, and so does a file it was saved to");
            put(of(LangCategory.UI, "build_section.resize_tip"), "Sets the bounds of %s to the box instead of making a new section");
            put(of(LangCategory.UI, "build_section.say_empty"), "Type a name for the section");
            put(of(LangCategory.UI, "build_section.say_same"), "Type another name to cut a new section out of %s");
            put(of(LangCategory.UI, "build_section.say_unchanged"), "Type another name to rename it");
            put(of(LangCategory.UI, "build_section.say_taken"), "Another section here has that name");
            put(of(LangCategory.UI, "build_section.say_create"), "Will be saved as %s");
            put(of(LangCategory.UI, "build_section.say_rename"), "Will be saved as %s");
            put(of(LangCategory.UI, "build_section.size"), "%s x %s x %s");
            put(of(LangCategory.UI, "build_section.name"), "Name, as folder/name");
            put(of(LangCategory.UI, "build_section.create"), "New section");
            put(of(LangCategory.UI, "build_section.resize"), "Only resize");
            put(of(LangCategory.UI, "build_section.made"), "New section %s, %s");
            put(of(LangCategory.UI, "build_section.bad_name"), "Small letters, numbers, _ and / only");
            put(of(LangCategory.UI, "build_section.taken"), "There is a template or a section named %s already");
            put(of(LangCategory.UI, "build_section.overlaps"), "%s still saves these blocks too, until the rest of it is cut into sections as well. /structedit remove %s takes its box away before that");
            put(of(LangCategory.UI, "build_section.cut_up"), "All of %s is cut into sections now, and its own box was taken away");
            put(of(LangCategory.UI, "build_section.rename"), "Rename");
            put(of(LangCategory.UI, "build_section.remove"), "Remove box");
            put(of(LangCategory.UI, "build_section.renamed"), "%s is now named %s");
            put(of(LangCategory.UI, "build_section.removed"), "%s is no section any more");
            put(of(LangCategory.UI, "section_join.again"), "Left-click it again to make %s ask for %s here. Both blocks become plugs");
            put(of(LangCategory.UI, "section_join.made"), "%s now asks for %s here");
            put(of(LangCategory.UI, "section_join.another"), "%s may now be given %s here too");
            put(of(LangCategory.UI, "section_join.undone"), "The plug is the block it stood for again");
            put(of(LangCategory.UI, "section_join.no_seam"), "No other section is beside this block of %s");
            put(of(LangCategory.UI, "section_join.no_section"), "Both blocks have to be in a section or a piece");
            put(of(LangCategory.UI, "section_join.apart"), "Those blocks are not side by side in two sections");
            put(of(LangCategory.UI, "section_join.holds_data"), "A chest, a bed or the like cannot be made a plug. Pick the blocks beside it");
            put(of(LangCategory.UI, "bed_tag.title"), "Who lives here?");
            put(of(LangCategory.UI, "bed_tag.place"), "Place");
            put(of(LangCategory.UI, "bed_tag.type"), "Who lives here");
            put(of(LangCategory.UI, "bed_tag.role"), "Job (optional)");
            put(of(LangCategory.UI, "bed_tag.class"), "Class (optional)");
            put(of(LangCategory.UI, "bed_tag.as_nest"), "As the nest");
            put(of(LangCategory.UI, "bed_tag.nobody"), "Nobody");
            put(of(LangCategory.UI, "bed_tag.nobody_detail"), "for travellers");
            put(of(LangCategory.UI, "bed_tag.common"), "Common folk");
            put(of(LangCategory.UI, "bed_tag.fighters"), "Fighters");
            put(of(LangCategory.UI, "bed_tag.nobles"), "Nobles");
            put(of(LangCategory.UI, "bed_tag.other"), "Other");
            put(of(LangCategory.UI, "bed_tag.villager"), "Villager");
            put(of(LangCategory.UI, "bed_tag.held"), "Who is held here");
            put(of(LangCategory.UI, "bed_tag.anyone"), "One of the usual prisoners");
            put(of(LangCategory.UI, "bed_tag.about"), "Bed at %s, %s, %s");
            put(of(LangCategory.UI, "bed_tag.card"), "What comes of it");
            put(of(LangCategory.UI, "bed_tag.card_born"), "Born here");
            put(of(LangCategory.UI, "bed_tag.card_more"), "and %s more");
            put(of(LangCategory.UI, "bed_tag.card_job"), "Job");
            put(of(LangCategory.UI, "bed_tag.card_or"), " or ");
            put(of(LangCategory.UI, "bed_tag.card_works_at"), "Works at the nearest");
            put(of(LangCategory.UI, "bed_tag.kept_card"), "The bed keeps the tag it has, which this place does not offer");
            put(of(LangCategory.UI, "bed_tag.save_tip"), "Tags the bed with what is picked. Enter does the same");
            put(of(LangCategory.UI, "bed_tag.reset_links_tip"), "Saves, and drops the store and the places of work this bed was tied to by hand");
            put(of(LangCategory.UI, "choice_list.empty"), "Nothing to pick");
            put(of(LangCategory.UI, "choice_list.no_match"), "Nothing by that name");
            put(of(LangCategory.UI, "bed_tag.nobody_born"), "Nobody is born here. Travellers may sleep in it");
            put(of(LangCategory.UI, "bed_tag.kept"), "As it is tagged now: %s");
            put(of(LangCategory.UI, "bed_tag.from_nest"), "One of the nest");
            put(of(LangCategory.UI, "choice_list.search"), "Search");
            put(of(LangCategory.UI, "bed_tag.save"), "Save");
            put(of(LangCategory.UI, "bed_tag.none"), "None");
            put(of(LangCategory.UI, "bed_tag.reset_links"), "Reset links");
            put(of(LangCategory.UI, "bed_link.linked"), "Linked to %s");
            put(of(LangCategory.UI, "bed_link.unlinked"), "Unlinked %s");
            put(of(LangCategory.UI, "bed_link.untagged"), "Tag the bed first");
            put(of(LangCategory.UI, "bed_link.manager_tied"), "Born by this manager");
            put(of(LangCategory.UI, "bed_link.store_tied"), "Keeps its things in this %s");
            put(of(LangCategory.UI, "bed_link.store_untied"), "Keeps its things in the nearest store again");
            put(of(LangCategory.UI, "bed_link.manager_untied"), "Born by the nearest manager again");
            put(of(LangCategory.UI, "structure_manager.label_runtime_id"), "Runtime : %s");
            put(of(LangCategory.UI, "structure_manager.label_enable_status"), "Enabled : %s");
            put(of(LangCategory.UI, "structure_manager.button_kill_all"), "Kill All");
            put(of(LangCategory.UI, "structure_manager.button_spawn_all"), "Spawn All");

            put(of(LangCategory.SCREEN, "faction_selection_screen"), "Faction Selection");
            put(of(LangCategory.SCREEN, "button.faction_randomizer"), "Randomize Faction");
            put(of(LangCategory.SCREEN, "button.full_randomizer"), "Fully Randomize");
            put(of(LangCategory.SCREEN, "button.focus_current"), "Focus Toggle");
            put(of(LangCategory.SCREEN, "button.zoom_out"), "Zoom In");
            put(of(LangCategory.SCREEN, "button.zoom_in"), "Zoom Out");
            put(of(LangCategory.SCREEN, "button.confirm"), "Confirm");
            put(of(LangCategory.SCREEN, "information.subfaction"), "Subfaction , ");
            put(of(LangCategory.SCREEN, "information.races"), "Race");
            put(of(LangCategory.SCREEN, "information.races.many"), "Races");
            put(of(LangCategory.SCREEN, "information.description"), "Description");

            put(of(LangCategory.SCREEN, "playerbook.title"), "Middle-earth");
            put(of(LangCategory.SCREEN, "playerbook.description"), "This mod is about the famous universe of Middle-earth.\n" +
                    "You will find a brand new dimension with custom blocks, items, entities, factions, structures and more!");
            put(of(LangCategory.SCREEN, "playerbook.chapters"), "Chapters");
            put(of(LangCategory.SCREEN, "playerbook.navigate_to"), "Navigate to");
            put(of(LangCategory.SCREEN, "playerbook.chapter_getting_started"), "Getting Started");
            put(of(LangCategory.SCREEN, "playerbook.chapter_mining"), "Mining");
            put(of(LangCategory.SCREEN, "playerbook.chapter_gem_studies"), "Gem Studies");
            put(of(LangCategory.SCREEN, "playerbook.chapter_smithing"), "Smithing");
            put(of(LangCategory.SCREEN, "playerbook.chapter_enchanting"), "Enchanting");
            put(of(LangCategory.SCREEN, "playerbook.chapter_mounts"), "Mounts");
            put(of(LangCategory.SCREEN, "playerbook.chapter_dungeons"), "Dungeons");

            put(of(LangCategory.SCREEN, "playerbook.getting_started_desc"), "To enter Middle-earth and thus begin your adventure, you shall first craft a starlight phial.\n " +
                    "Once the phial is crafted, fill it with water and then combine with a glowing item such as glow berries, glowstone or glow ink to finally craft the starlight phial.");
            put(of(LangCategory.SCREEN, "playerbook.getting_started_desc_right"), "Use it and you'll be brought to the onboarding process to Middle-earth.");

            put(of(LangCategory.SCREEN, "playerbook.mining_desc"), "Basic resources like coal, tin and copper can be found almost anywhere near the surface, " +
                    "but valuable ores and gems are only found at deeper levels.\n\n From shallowest to deepest, " +
                    "the strata of the world consists of layers of Stone, Deepslate, Núrgon, and Medgon.");
            put(of(LangCategory.SCREEN, "playerbook.mining_desc_right"), "");
            put(of(LangCategory.SCREEN, "playerbook.tools"), "Tools");
            put(of(LangCategory.SCREEN, "playerbook.mining_tools_desc"), "You must Smith stronger tools to extract resources from the rock in deeper layers.\n\n " +
                    "Deepslate minerals can be obtained using Stone Tools or better, Núrgon ores require at least Bronze Tools, and Steel Tools are needed to mine Medgon. ");
            put(of(LangCategory.SCREEN, "playerbook.mining_tools_desc_right"), "Read the chapter about Smithing to learn how to get better tools.");
            put(of(LangCategory.SCREEN, "playerbook.cave_monsters"), "Cave Monsters");
            put(of(LangCategory.SCREEN, "playerbook.mining_cave_monster_desc"), "Delving deep is not without danger —  miners tell of roving bands of Wild Goblins patrolling the dark reaches of Middle-earth, " +
                    "preying on the unwary. Some tales even say fouler and darker things stalk the roots of the world, lying in wait… go not into the deep unprepared.");
            put(of(LangCategory.SCREEN, "playerbook.mining_cave_monster_desc_right"), "The dark depths hide many a glimmering prize, but caution is to be exercised!");

            put(of(LangCategory.SCREEN, "playerbook.smithing_desc"), "Better equipment will be essential for survival in the dangerous wilds of the world.\n\n " +
                    "Smithing allows you to create new deadly weapons, more complex armour, and efficient tools to delve more deeply.");
            put(of(LangCategory.SCREEN, "playerbook.smithing_desc_right"), "To work harder metals and alloys you'll need a Foundry to heat it and melt it and a source of heat, such as a Forge, to reheat items that go cold from working them.\n\n A Forge is a furnace walled in bricks on cobbled stone. A Foundry takes an iron chain, bricks, a cauldron, a furnace and smooth stone. For a smaller fire, ring a block of coal with any cobbled stone or brickwork to make a Forge Hearth. To get clay for bricks, either find a lush cave or convert mud to clay.");
            put(of(LangCategory.SCREEN, "playerbook.copper_alloys"), "Copper Alloys");
            put(of(LangCategory.SCREEN, "playerbook.smithing_copper_alloys_smithing_desc"), "Bronze and Crude are simple alloys, harder and more durable than stone and copper.\n\n " +
                    "Copper alloy tools will enable you to mine deeper than before, entering the Nurgon layer of the world and exploiting the riches found there.\n" +
                    "Load copper and tin into a Foundry's crucible, then crank the lid down to melt them together.");
            put(of(LangCategory.SCREEN, "playerbook.smithing_copper_alloys_smithing_desc_right"), "");
            put(of(LangCategory.SCREEN, "playerbook.casting"), "Casting");
            put(of(LangCategory.SCREEN, "playerbook.smithing_casting_desc"), "All molten metals can be cast into Nuggets, Ingots, Rods, Plates, and Large Rods. " +
                    "Different casted parts will require different amounts of molten metal to create.\n\n " +
                    "Pick a mould on the Foundry's casting bench, then crank to pour your molten metal. The crucible holds 64 ingots' worth of metal; take the cast piece out with tongs.");
            put(of(LangCategory.SCREEN, "playerbook.smithing_casting_desc_right"), "");
            put(of(LangCategory.SCREEN, "playerbook.shaping_anvil"), "Shaping Anvil");
            put(of(LangCategory.SCREEN, "playerbook.smithing_shaping_anvil_desc"), "Smithing Anvils are a handy solution to tackle the next step in smithing.\n " +
                    "The Stone Anvil is the most basic type of smithing anvil — create one by laying down a base of three logs of any type under six stones of any kind.");
            put(of(LangCategory.SCREEN, "playerbook.smithing_shaping_anvil_desc_right"), "You’ll need a Smithing Hammer to work your casted parts over the Smithing Anvil");
            put(of(LangCategory.SCREEN, "playerbook.smithing_shaping_anvil_1_desc"), "Now you have all the tools needed for an amateur smith. Put a Hot Large Metal Rod onto the stone anvil.\n\n " +
                    "Next, shape it into a Pickaxe Head. Using the Smithing Hammer, hit the large rod at a stable tempo.");
            put(of(LangCategory.SCREEN, "playerbook.smithing_shaping_anvil_1_desc_right"), "Casted parts can only be worked into new shapes on the smithing anvil while they are hot, " +
                    "and will also cool down over time while on the anvil.\n\n You can reheat cooled parts in a Forge or Forge Hearth, either set down in it or held in it with tongs, without losing their progress.");
            put(of(LangCategory.SCREEN, "playerbook.quenching"), "Quenching");
            put(of(LangCategory.SCREEN, "playerbook.smithing_quenching_desc"), "Once the large rod is fully shaped into the pickaxe head, it must be cool to the touch before being worked further. " +
                    "Quench it in a filled Cauldron. Cauldrons filled with Water will require refilling but an Oil filled Cauldron will last for many quenches. You can obtain Oil by obtaining resin from a Tapper on most trees.");
            put(of(LangCategory.SCREEN, "playerbook.smithing_quenching_desc_right"), "Both the cauldron and bucket can be crafted using Tin, which can be found in caves near the surface.");
            put(of(LangCategory.SCREEN, "playerbook.artisan_table"), "Artisan Table");
            put(of(LangCategory.SCREEN, "playerbook.smithing_artisan_table_desc"), "The Artisan Table is the workstation of choice for armourers, blacksmiths and craftspeople across many realms, " +
                    "and will be required to piece together smithing components into a final product.");
            put(of(LangCategory.SCREEN, "playerbook.smithing_artisan_table_desc_right"), "");
            put(of(LangCategory.SCREEN, "playerbook.smithing_artisan_table_1_desc"), "Place your bronze pickaxe head and two sticks in the Artisan Table, " +
                    "and you are now ready to explore even farther underground using your new Bronze Pickaxe.\n\n " +
                    "Although simple tools and weapons can also be crafted in a normal crafting grid.");
            put(of(LangCategory.SCREEN, "playerbook.smithing_artisan_table_1_desc_right"), "Crafting equipment in the Artisan Table bestows a noticeable bonus in durability.");

            put(of(LangCategory.SCREEN, "playerbook.enchanting_desc"), "The greatest artisans of past ages were known to have honed their craft so wonderfully, " +
                    "resulting in storied blades and armour with extraordinary properties.\n\n" +
                    "First, craft the inscription table as follows.");
            put(of(LangCategory.SCREEN, "playerbook.enchanting_desc_right"), "");
            put(of(LangCategory.SCREEN, "playerbook.inscription_table"), "Inscription Table");
            put(of(LangCategory.SCREEN, "playerbook.inscription_table_desc"), "To use the inscription table, you will need gems, a chisel and the item that you wish to enchant. " +
                    "Each gem has unique words associated with it, you can explore each combination of words until you find a valid enchant.");
            put(of(LangCategory.SCREEN, "playerbook.inscription_table_desc_right"), "Here's an example of the Unbreaking enchantment inscription;");

            put(of(LangCategory.SCREEN, "playerbook.mounts_desc"), "The roads of middle earth are long and winding so consider a mount to assist with your travels.\n\n " +
                    "Such companions come in all shapes and sizes, each having their own unique advantages and disadvantages.");
            put(of(LangCategory.SCREEN, "playerbook.mounts_desc_right"), "Many of those beasts can only be tamed by certain races.\n\n " +
                    "In Middle-earth, you cannot craft golden food such as golden apples to breed horses. Instead you must craft a Sack of Horsefeed, from a hay bale, a lettuce and an apple.");
            put(of(LangCategory.SCREEN, "playerbook.broadhoof_goat"), "Broadhoof Goat");
            put(of(LangCategory.SCREEN, "playerbook.mount_broadhoof_goat_desc"), "The Broadhoof Goat is a great mount for Dwarves that can easily climb mountains.\n" +
                    "You can find them in mountains where Dwarves live, but beware of these fluffy climbers; they can be aggressive if provoked. " +
                    "They may charge with their horns against enemies and jump very high.");
            put(of(LangCategory.SCREEN, "playerbook.mount_broadhoof_goat_desc_right"), "To tame them, you must be a dwarf and offer them wheat.");
            put(of(LangCategory.SCREEN, "playerbook.great_horn"), "Great Horn");
            put(of(LangCategory.SCREEN, "playerbook.mount_great_horn_desc"), "The Great Horn lives in the forests of Anduin and northern Wastelands.\n" +
                    "It's a majestic creature that will flee everyone but elves. " +
                    "Indeed, as an elf, you may tame it with various items, such as clovers, sweet berries, mushrooms, and more.");
            put(of(LangCategory.SCREEN, "playerbook.mount_great_horn_desc_right"), "Great Horns can leap\n        and pierce.");
            put(of(LangCategory.SCREEN, "playerbook.warg"), "Warg");
            put(of(LangCategory.SCREEN, "playerbook.mount_warg_desc"), "The wicked wolves are bred for war and hunting. They attack all good-aligned entities and can be ridden by " +
                    "orcs, snagas, goblins, and uruks.\n To tame this wicked beast, simply give some raw meat.");
            put(of(LangCategory.SCREEN, "playerbook.mount_warg_desc_right"), "Wargs can leap and take down other riders from their mounts.");
            put(of(LangCategory.SCREEN, "playerbook.cave_troll"), "Cave Troll");
            put(of(LangCategory.SCREEN, "playerbook.mount_cave_troll_desc"), "The Cave Troll, a fearsome creature that dwells deep in caves. " +
                    "It attacks everyone when hungry, but if you're evil aligned, you may attempt to tame it with chains while it sleeps.\n " +
                    "The Cave Troll can bear up to three riders on his back and be commanded with a bone.");
            put(of(LangCategory.SCREEN, "playerbook.mount_cave_troll_desc_right"), "It can smash and charge.");

            put(of(LangCategory.SCREEN, "playerbook.dungeons_desc"), "Throughout your adventures in middle earth you may encounter a variety of dungeons with great riches to behold.\n " +
                    "Before entering, you should prepare yourself for whatever unfriendly creatures you may find inside, for such bounty is not left unguarded. ");
            put(of(LangCategory.SCREEN, "playerbook.dungeons_desc_right"), "In each dungeon, you shall find trial spawners, that give keys upon defeating the wave of enemies.\n " +
                    "The trial key is used for the treasure vaults that may be found deeper in the dungeon.");
            put(of(LangCategory.SCREEN, "playerbook.brigands"), "Brigands");
            put(of(LangCategory.SCREEN, "playerbook.dungeon_brigands_desc"), "Brigands' dungeons can be found all around Anduin’s Vale.\n " +
                    "They hold stolen riches from neighboring factions and hide below ruined towers.");
            put(of(LangCategory.SCREEN, "playerbook.dungeon_brigands_desc_right"), "");
            put(of(LangCategory.SCREEN, "playerbook.spider_burrows"), "Spider Burrows");
            put(of(LangCategory.SCREEN, "playerbook.dungeon_spider_burrows_desc"), "The spiders of Shelob have infested the Mirkwood forest.\n " +
                    "Traveling in that corrupted forest is very dangerous, however you may find forgotten traveler's riches, if you ever return alive.");
            put(of(LangCategory.SCREEN, "playerbook.dungeon_spider_burrows_desc_right"), "");

            put(of(LangCategory.TOOLTIP, "held_light.lit"), "Lit");
            put(of(LangCategory.TOOLTIP, "held_light.shaded"), "Shaded");
            put(of(LangCategory.TOOLTIP, "held_light.hint"), "Carry in your off hand and use it to light or shade it");
            put(of(LangCategory.TOOLTIP, "held_light.hold_shift"), "Hold Shift for details");

            put(of(LangCategory.WIDGET, "spawn_tooltip_title"), "Spawns");
            put(of(LangCategory.WIDGET, "marker.selected_title_container.before"), "[");
            put(of(LangCategory.WIDGET, "marker.selected_title_container.after"), "]");
            put(of(LangCategory.WIDGET, "marker.margin_front"), "   ");
            put(of(LangCategory.WIDGET, "marker.more"), "More ...");

            put(of(LangCategory.UI, "search.label"), "Search...");
            put(of(LangCategory.UI, "search.toggle_button"), "Search Bar Toggle");
            put(of(LangCategory.UI, "search.screen_click_button"), "Screen Click Button");

            put(of(LangCategory.UI, "selection.none"), "None");

            put(of(LangCategory.UI, "jigsaw_fits.some"), "Plugs that fit this one: %s");
            put(of(LangCategory.UI, "jigsaw_fits.none"), "No plug of what is loaded fits this one");
            put(of(LangCategory.UI, "structure_bounds.first"), "Bounds: left-click the first corner, then the opposite one. Press %s to cancel");
            put(of(LangCategory.UI, "structure_bounds.second"), "Bounds: left-click the opposite corner");
            put(of(LangCategory.UI, "structure_bounds.stopped"), "Bounds left as they were");
            put(of(LangCategory.UI, "structure_bounds.set"), "%s is now saved as %s");
            put(of(LangCategory.UI, "structure_bounds.in_the_way"), "%s is in the way of those bounds");
            put(of(LangCategory.UI, "structure_bounds.too_big"), "Bounds are at most %s blocks a side");
            put(of(LangCategory.UI, "structure_bounds.same_corner"), "Both corners are the same block. Bounds left as they were");
            put(of(LangCategory.UI, "structure_bounds.no_build"), "That block is in no build that is loaded");
            put(of(LangCategory.UI, "build_section.title"), "New section");
            put(of(LangCategory.UI, "build_section.title_edit"), "Section");
            put(of(LangCategory.UI, "build_section.create_tip"), "Makes the box a section of its own under this name. Enter does the same");
            put(of(LangCategory.UI, "build_section.rename_tip"), "Gives the section this name. Enter does the same");
            put(of(LangCategory.UI, "build_section.remove_tip"), "Takes the box of the section away. What is built in it stays, and so does a file it was saved to");
            put(of(LangCategory.UI, "build_section.resize_tip"), "Sets the bounds of %s to the box instead of making a new section");
            put(of(LangCategory.UI, "build_section.say_empty"), "Type a name for the section");
            put(of(LangCategory.UI, "build_section.say_same"), "Type another name to cut a new section out of %s");
            put(of(LangCategory.UI, "build_section.say_unchanged"), "Type another name to rename it");
            put(of(LangCategory.UI, "build_section.say_taken"), "Another section here has that name");
            put(of(LangCategory.UI, "build_section.say_create"), "Will be saved as %s");
            put(of(LangCategory.UI, "build_section.say_rename"), "Will be saved as %s");
            put(of(LangCategory.UI, "build_section.size"), "%s x %s x %s");
            put(of(LangCategory.UI, "build_section.name"), "Name, as folder/name");
            put(of(LangCategory.UI, "build_section.create"), "New section");
            put(of(LangCategory.UI, "build_section.resize"), "Only resize");
            put(of(LangCategory.UI, "build_section.made"), "New section %s, %s. The world stands still while you build: /structedit close lets it run again");
            put(of(LangCategory.UI, "build_section.no_room"), "No free block by the box for the section's structure block");
            put(of(LangCategory.UI, "build_section.bad_name"), "Small letters, numbers, _ and / only");
            put(of(LangCategory.UI, "build_section.taken"), "There is a template or a section named %s already");
            put(of(LangCategory.UI, "build_section.overlaps"), "%s still saves these blocks too, until the rest of it is cut into sections as well. /structedit remove %s takes its box away before that");
            put(of(LangCategory.UI, "build_section.cut_up"), "All of %s is cut into sections now, and its own box was taken away");
            put(of(LangCategory.UI, "build_section.rename"), "Rename");
            put(of(LangCategory.UI, "build_section.remove"), "Remove box");
            put(of(LangCategory.UI, "build_section.renamed"), "%s is now named %s");
            put(of(LangCategory.UI, "build_section.removed"), "%s is no section any more");
            put(of(LangCategory.UI, "section_join.again"), "Left-click it again to make %s ask for %s here. Both blocks become plugs");
            put(of(LangCategory.UI, "section_join.made"), "%s now asks for %s here");
            put(of(LangCategory.UI, "section_join.another"), "%s may now be given %s here too");
            put(of(LangCategory.UI, "section_join.undone"), "The plug is the block it stood for again");
            put(of(LangCategory.UI, "section_join.no_seam"), "No other section is beside this block of %s");
            put(of(LangCategory.UI, "section_join.no_section"), "Both blocks have to be in a section or a piece");
            put(of(LangCategory.UI, "section_join.apart"), "Those blocks are not side by side in two sections");
            put(of(LangCategory.UI, "section_join.faces_away"), "That plug faces another way. Pick a block beside the way it faces");
            put(of(LangCategory.UI, "section_join.holds_data"), "A chest, a bed or the like cannot be made a plug. Pick the blocks beside it");


            put(of(LangCategory.KEY, "category." + MiddleEarth.MOD_ID, "me"), "Middle-earth");
            put(of(LangCategory.KEY, "hood_state_toggle"), "Toggle Worn Hood state");
            put(of(LangCategory.KEY, "action_wheel"), "Action Wheel");
            put("wheel.middle-earth.select_option", "Choose an option...");
            put("wheel.middle-earth.back", "Back");
            put("wheel.middle-earth.anvil.select_shape", "Choose a shape...");
            put("wheel.middle-earth.anvil.count", "%s × %s");
            put("wheel.middle-earth.anvil.greyed", "%s: %s");
            put("wheel.middle-earth.anvil.needs_count", "Needs %s × %s");
            put("wheel.middle-earth.anvil.needs_heat", "Needs heat");
            put("wheel.middle-earth.anvil.category.stock", "Stock");
            put("wheel.middle-earth.anvil.category.tool_heads", "Tool Heads");
            put("wheel.middle-earth.anvil.category.blades", "Blades & Hilts");
            put("wheel.middle-earth.anvil.category.armour", "Armour");
            put("wheel.middle-earth.anvil.category.metal", "Ingots & Nuggets");
            put("hud.middle-earth.anvil.choose", "Choose a shape (%s)");
            put("hud.middle-earth.anvil.strike", "Strike to begin");
            put("hud.middle-earth.anvil.needs_heat", "Too Cold: Reheat it");
            put("message.middle-earth.anvil.choose_shape", "Choose a shape first (%s)");
            put("message.middle-earth.anvil.needs_heat", "Too Cold: Reheat it");
            put("message.middle-earth.anvil.full", "Anvil full");
            put("message.middle-earth.anvil.in_use", "Someone else is holding this piece");
            put("message.middle-earth.anvil.grip_one", "Tongs hold one piece");
            put("message.middle-earth.anvil.quench", "Quench to finish");
            put("hud.middle-earth.anvil.quench", "Quench to finish");
            put("hud.middle-earth.anvil.quench_cold", "Too Cold: Reheat, then quench");
            put("container.middle-earth.fuelbox", "Fuelbox");
            put("message.middle-earth.crucible.busy", "The crucible is still moving");
            put("message.middle-earth.crucible.no_pot", "No crucible: set one in with Locking Crucible Tongs");
            put("message.middle-earth.crucible.no_room", "No room to stand and pour from here");
            put("message.middle-earth.crucible.has_pot", "There is a crucible in already");
            put("message.middle-earth.crucible.lid_up", "Raising the lid");
            put("message.middle-earth.crucible.empty", "Empty: Add ingredients first");
            put("message.middle-earth.crucible.no_recipe", "These don't melt together");
            put("message.middle-earth.crucible.melting", "Nothing molten yet");
            put("message.middle-earth.crucible.too_little", "Too little molten metal for this mould");
            put("message.middle-earth.crucible.cold", "Cold: Add fuel");
            put("message.middle-earth.crucible.no_mould", "This metal can't be cast in that mould");
            put("message.middle-earth.crucible.wrong_metal", "Mould holds another cast: Take it out");
            put("message.middle-earth.crucible.mould_full", "Mould full: Take the cast out");
            put("message.middle-earth.crucible.fuel_full", "Fuelbox full");
            put("wheel.middle-earth.crucible.title", "Foundry");
            put("wheel.middle-earth.crucible.recipe", "%s (%s)");
            put("wheel.middle-earth.crucible.load_1", "Load 1");
            put("wheel.middle-earth.crucible.load_5", "Load 5");
            put("wheel.middle-earth.crucible.load_all", "Load all");
            put("wheel.middle-earth.crucible.empty", "Empty Crucible");
            put("wheel.middle-earth.crucible_vessel.title", "Crucible");
            put("wheel.middle-earth.crucible_vessel.empty_unmelted", "Empty unmelted");
            put("wheel.middle-earth.crucible.melt", "Melt");
            put("wheel.middle-earth.crucible.melt_title", "Choose a metal to melt...");
            put("wheel.middle-earth.crucible.alloy", "Alloy");
            put("wheel.middle-earth.crucible.alloy_title", "Choose an alloy...");
            put("hud.middle-earth.crucible.burning", "Burning");
            put("hud.middle-earth.crucible.unlit", "Unlit");
            put("hud.middle-earth.crucible.empty", "Empty: Add ingredients");
            put("hud.middle-earth.crucible.no_pot", "No crucible: set one in with tongs");
            put("hud.middle-earth.crucible.melting", "Melting");
            put("hud.middle-earth.crucible.pour", "Molten (%s ingots): Pour into the %s");
            put("hud.middle-earth.crucible.nothing_to_pour", "Nothing Molten");
            put("wheel.middle-earth.crucible.mould_title", "Choose a mould...");
            put("wheel.middle-earth.crucible.mould.nugget", "Nugget Mould");
            put("wheel.middle-earth.crucible.mould.ingot", "Ingot Mould");
            put("wheel.middle-earth.crucible.mould.rod", "Rod Mould");
            put("wheel.middle-earth.crucible.mould.armor_plate", "Armor Plate Mould");
            put("wheel.middle-earth.crucible.mould.large_rod", "Large Rod Mould");
            put("hud.middle-earth.crucible.molten", "Molten (%s ingots)");
            put("message.middle-earth.forge.crucible_in", "A crucible fills the hearth");
            put("message.middle-earth.forge.clear_for_crucible", "Clear the hearth to set a crucible in it");
            put("hud.middle-earth.crucible.cooled", "Cooled (%s ingots): Reheat to pour");
            put("hud.middle-earth.crucible.unmelted", "Unmelted: Melt in a Foundry or Large Forge");
            put("hud.middle-earth.crucible.vessel_empty", "Empty Crucible");
            put("hud.middle-earth.crucible.no_recipe", "No Recipe: These don't melt together");
            put("hud.middle-earth.crucible.no_fuel", "No Fuel: Add fuel");
            put("container.middle-earth.forge", "Forge");
            put("container.middle-earth.dwarven_forge", "Dwarven Forge");
            put("container.middle-earth.elven_forge", "Elven Forge");
            put("container.middle-earth.orcish_forge", "Orcish Forge");
            put("container.middle-earth.coal_forge", "Forge Hearth");
            put("container.middle-earth.large_forge", "Large Forge");
            put("container.middle-earth.large_coal_forge", "Large Forge Hearth");
            put("container.middle-earth.foundry_hearth", "Foundry Hearth");
            put("container.middle-earth.dwarven_foundry_hearth", "Dwarven Foundry Hearth");
            put("container.middle-earth.elven_foundry_hearth", "Elven Foundry Hearth");
            put("container.middle-earth.orcish_foundry_hearth", "Orcish Foundry Hearth");
            put("tooltip.middle-earth.coal_forge.join", "Two of the same stone side by side make a Large Forge Hearth");
            put("message.middle-earth.hearth.clear_for_grille", "Clear the coals before laying a grille");
            put("message.middle-earth.hearth.full", "No room on the grille");
            put("message.middle-earth.hearth.wont_cook", "That won't cook on a grille");
            put("hud.middle-earth.hearth.empty", "Grille: Set food on it");
            put("hud.middle-earth.hearth.cold", "Cold: Add fuel");
            put("hud.middle-earth.hearth.warming", "Warming");
            put("hud.middle-earth.hearth.cooking", "Cooking");
            put("hud.middle-earth.hearth.warm", "Warm");
            put("tooltip.middle-earth.stew.made_with", "Made with:");
            put("message.middle-earth.hearth.clear_for_pot", "Clear the coals or the grille before setting a pot in");
            put("message.middle-earth.cooking_pot.full", "The pot is full");
            put("message.middle-earth.cooking_pot.serve_first", "Serve what's in the pot first");
            put("message.middle-earth.cooking_pot.nothing_to_serve", "Nothing to serve yet");
            put("message.middle-earth.cooking_pot.wrong_vessel", "That needs a different vessel");
            put("hud.middle-earth.cooking_pot.empty", "Empty: Add water");
            put("hud.middle-earth.cooking_pot.no_water", "No water: Add a bucket or bottle");
            put("hud.middle-earth.cooking_pot.water", "Water: %s servings");
            put("hud.middle-earth.cooking_pot.cold", "Cold: Hang it over a lit campfire");
            put("hud.middle-earth.cooking_pot.warming", "Warming");
            put("hud.middle-earth.cooking_pot.cooking", "Cooking");
            put("hud.middle-earth.cooking_pot.warm", "Warm: %s servings");
            put("hud.middle-earth.cooking_pot.served_cold", "Cold: %s servings");
            put("wheel.middle-earth.cooking_pot.title", "Crockpot");
            put("wheel.middle-earth.cooking_pot.take_last", "Take Out Last");
            put("wheel.middle-earth.cooking_pot.empty", "Empty the Pot");
            put("wheel.middle-earth.cooking_pot.lift", "Lift the Pot Off");
            put("wheel.middle-earth.cooking_pot.exit", "Exit");
            put("block.middle-earth.big_keg_part", "Big Keg");
            put("block.middle-earth.weapon_rack_part", "Long Weapon Rack");
            put("block.middle-earth.red_grape_vine", "Red Grape Vine");
            put("block.middle-earth.white_grape_vine", "White Grape Vine");
            put("block.middle-earth.staked_tomatoes", "Staked Tomatoes");
            put("block.middle-earth.staked_cucumbers", "Staked Cucumbers");
            put("block.middle-earth.hop_vine", "Hop Vine");
            put("block.middle-earth.staked_beans", "Staked Beans");
            put("block.middle-earth.set_drinks", "Set Drinks");
            put("block.middle-earth.set_bowl", "Bowl");
            put("item.middle-earth.oil_bottle", "Bottle of Oil");
            put("item.middle-earth.brew_base_bottle", "Bottle of Brew Base");
            put("item.middle-earth.brew_base_bottle.of", "Bottle of %s");
            put("item.middle-earth.brew_base_bucket", "Bucket of Brew Base");
            put("item.middle-earth.rope_tankard", "Rope-bound Tankard");
            put("item.middle-earth.brew_base_bucket.of", "Bucket of %s");
            put("item.middle-earth.vessel_of", "%s of %s");
            put("effect.middle-earth.merry", "Merry");
            put("effect.middle-earth.churning_gut", "Churning Gut");
            put("effect.middle-earth.waybread", "Waybread");
            put("tooltip.middle-earth.brew.aged", "Aged %s days");
            put("tooltip.middle-earth.feanorian_star_brooch_lore_0", "The eight-rayed star of the House of Fëanor, worn at Himring.");
            put("tooltip.middle-earth.golden_flower_clasp_lore_0", "Badge of the House of the Golden Flower, carried out of fallen Gondolin.");
            put("tooltip.middle-earth.serpent_token_lore_0", "A serpent with an emerald eye, carved in bone by the outlaws of Tarn Aeluin.");
            put("tooltip.middle-earth.eregion_seal_lore_0", "A bronze seal cut with a holly leaf: the mark of the Gwaith-i-Mírdain of Eregion.");
            put("tooltip.middle-earth.feanorian_helmet_lore_0", "Forged for the host of the Sons of Fëanor, before Beleriand drowned.");
            put("tooltip.middle-earth.feanorian_lord_helmet_lore_0", "Worn by a captain of Himring, where Maedhros kept the march.");
            put("tooltip.middle-earth.feanorian_chestplate_lore_0", "Mail of the Noldor who swore the Oath of Fëanor.");
            put("tooltip.middle-earth.feanorian_leggings_lore_0", "Steel of the March of Maedhros, long under the sea.");
            put("tooltip.middle-earth.feanorian_boots_lore_0", "Boots that marched to the Nirnaeth Arnoediad.");
            put("tooltip.middle-earth.feanorian_cloak_lore_0", "Crimson of the House of Fëanor, bearing the eight-rayed star.");
            put("tooltip.middle-earth.feanorian_sword_lore_0", "A blade of the Oath, drawn in the wars against Morgoth.");
            put("tooltip.middle-earth.feanorian_spear_lore_0", "Borne by the guard of Himring Hill.");
            put("tooltip.middle-earth.feanorian_shield_lore_0", "Bears the star of the House of Fëanor.");
            put("tooltip.middle-earth.eregion_helmet_lore_0", "Wrought by the Gwaith-i-Mírdain in the days of Celebrimbor.");
            put("tooltip.middle-earth.eregion_chestplate_lore_0", "Ithildin-bright, made in Ost-in-Edhil before its fall.");
            put("tooltip.middle-earth.eregion_leggings_lore_0", "Of Eregion, the Land of Holly, where Elves and Dwarves were friends.");
            put("tooltip.middle-earth.eregion_boots_lore_0", "Worn by the host that stood against Sauron when Eregion was laid waste.");
            put("tooltip.middle-earth.eregion_cloak_lore_0", "Hollin's green, stitched with the holly of Eregion.");
            put("tooltip.middle-earth.eregion_sword_lore_0", "Forged by the Jewel-smiths, heirs of Fëanor's craft.");
            put("tooltip.middle-earth.eregion_spear_lore_0", "Carried in the defence of Ost-in-Edhil.");
            put("tooltip.middle-earth.eregion_shield_lore_0", "The leaf of Eregion beneath the star of Celebrimbor's house.");
            put("tooltip.middle-earth.brew.artisan", "Artisan: %s");
            put("tooltip.middle-earth.brew.origin", "From %s");
            put("tooltip.middle-earth.keg.aging", "%s: %s servings, aging");
            put("tooltip.middle-earth.keg.fermenting", "%s: %s servings, fermenting");
            put("message.middle-earth.keg.aging", "This keg is already aging: draw it all off before adding more");
            put("message.middle-earth.keg.other_brew", "This keg holds another brew");
            put("message.middle-earth.keg.full", "The keg is full");
            put("message.middle-earth.keg.empty", "The keg is empty");
            put("message.middle-earth.keg.fermenting", "Still fermenting: give it time");
            put("message.middle-earth.cooking_pot.bucket_needs_full", "A bucket takes a full pot of four servings");
            put("hud.middle-earth.keg.empty", "Empty: holds %s servings");
            put("hud.middle-earth.keg.fermenting", "Fermenting %s: %s of %s servings");
            put("hud.middle-earth.keg.aging", "%s: aged %s days, %s servings");
            put("hud.middle-earth.keg.aging_signed", "%s: aged %s days, by %s, %s servings");
            put("wheel.middle-earth.keg.title", "Keg");
            put("item.middle-earth.cheese_curd", "Cheese Curd");
            put("item.middle-earth.cheese_curd.of", "%s Curd");
            put("item.middle-earth.cheese_wheel", "Cheese Wheel");
            put("item.middle-earth.cheese_wheel.of", "Wheel of %s");
            put("block.middle-earth.cheese_wheel", "Cheese Wheel");
            put("item.middle-earth.cheese_wedge", "Cheese Wedge");
            put("item.middle-earth.cheese_wedge.of", "Wedge of %s");
            put("tooltip.middle-earth.cheese.grade.young", "Young");
            put("tooltip.middle-earth.cheese.grade.fine", "Mature");
            put("tooltip.middle-earth.cheese.grade.aged", "Vintage");
            put("message.middle-earth.keg.cheese", "This keg holds cheese: take a wheel with an empty hand");
            put("hud.middle-earth.keg.cheese_fermenting", "Curing %s: %s of %s wheels");
            put("hud.middle-earth.keg.cheese_aging", "%s: aged %s days, %s wheels");
            put("hud.middle-earth.keg.cheese_aging_signed", "%s: aged %s days, by %s, %s wheels");
            put("brew.middle-earth.milk", "Milk");
            put("brew.middle-earth.milk.base", "Milk");
            put("brew.middle-earth.farmhouse_cheese", "Farmhouse Cheese");
            put("brew.middle-earth.farmhouse_cheese.base", "Farmhouse Cheese");
            put("brew.middle-earth.shire_cheese", "Shire Cheese");
            put("brew.middle-earth.shire_cheese.base", "Shire Cheese");
            put("brew.middle-earth.hard_cheese", "Hard Yellow Cheese");
            put("brew.middle-earth.hard_cheese.base", "Hard Yellow Cheese");
            put("brew.middle-earth.gondor_cheese", "Gondorian Sheep's Cheese");
            put("brew.middle-earth.gondor_cheese.base", "Gondorian Sheep's Cheese");
            put("brew.middle-earth.dwarven_cheese", "Dwarven Smoked Cheese");
            put("brew.middle-earth.dwarven_cheese.base", "Dwarven Smoked Cheese");
            put("brew.middle-earth.elven_cheese", "Elven Honey Cheese");
            put("brew.middle-earth.elven_cheese.base", "Elven Honey Cheese");
            put("wheel.middle-earth.keg.empty", "Pour It Out");
            put("wheel.middle-earth.keg.exit", "Exit");
            put("screen.middle-earth.keg_sign", "Sign the Keg");
            put("screen.middle-earth.keg_sign.placeholder", "Name your brew");
            put("screen.middle-earth.keg_sign.hint", "Enter to sign, Escape to leave it");
            put("screen.middle-earth.stone_carving", "Carve the Stone");
            put("screen.middle-earth.stone_carving.script", "Script: %s");
            put("screen.middle-earth.stone_carving.script.latin", "Common Letters");
            put("screen.middle-earth.stone_carving.script.tengwar_general", "Tengwar, General Mode");
            put("screen.middle-earth.stone_carving.script.tengwar_beleriand", "Tengwar, Mode of Beleriand");
            put("screen.middle-earth.stone_carving.script.black_speech", "Black Speech");
            put("screen.middle-earth.stone_carving.script.angerthas_moria", "Angerthas Moria");
            put("screen.middle-earth.stone_carving.script.angerthas_erebor", "Angerthas Erebor");
            put("screen.middle-earth.stone_carving.size.normal", "Letters: Normal");
            put("screen.middle-earth.stone_carving.size.large", "Letters: Large");
            put("screen.middle-earth.stone_carving.ithildin.on", "Ithildin: Yes");
            put("screen.middle-earth.stone_carving.ithildin.off", "Ithildin: No");
            put("screen.middle-earth.stone_carving.ithildin.no_dust", "Ithildin needs Ithildin Dust");
            put("screen.middle-earth.stone_carving.carve", "Carve");
            put("message.middle-earth.stone_carving.carved", "Already carved: brush it clean first");
            put("brew.middle-earth.ale", "Wheat Ale");
            put("brew.middle-earth.ale.base", "Wheat Ale Wort");
            put("brew.middle-earth.small_beer", "Small Beer");
            put("brew.middle-earth.small_beer.base", "Small Beer Wort");
            put("brew.middle-earth.shire_ale", "Shire Ale");
            put("brew.middle-earth.shire_ale.base", "Shire Ale Wort");
            put("brew.middle-earth.bree_beer", "Bree Beer");
            put("brew.middle-earth.bree_beer.base", "Bree Beer Wort");
            put("brew.middle-earth.rohan_ale", "Rohan Ale");
            put("brew.middle-earth.rohan_ale.base", "Rohan Ale Wort");
            put("brew.middle-earth.raspberry_wine", "Raspberry Wine");
            put("brew.middle-earth.raspberry_wine.base", "Raspberry Must");
            put("brew.middle-earth.blackberry_wine", "Blackberry Wine");
            put("brew.middle-earth.blackberry_wine.base", "Blackberry Must");
            put("brew.middle-earth.blueberry_wine", "Blueberry Wine");
            put("brew.middle-earth.blueberry_wine.base", "Blueberry Must");
            put("brew.middle-earth.raspberry_juice", "Raspberry Juice");
            put("brew.middle-earth.raspberry_juice.base", "Raspberry Juice");
            put("brew.middle-earth.mulberry_juice", "Mulberry Juice");
            put("brew.middle-earth.mulberry_juice.base", "Mulberry Juice");
            put("brew.middle-earth.blackberry_juice", "Blackberry Juice");
            put("brew.middle-earth.blackberry_juice.base", "Blackberry Juice");
            put("brew.middle-earth.blueberry_juice", "Blueberry Juice");
            put("brew.middle-earth.blueberry_juice.base", "Blueberry Juice");
            put("brew.middle-earth.apple_juice", "Apple Juice");
            put("brew.middle-earth.apple_juice.base", "Apple Juice");
            put("brew.middle-earth.red_grape_juice", "Red Grape Juice");
            put("brew.middle-earth.red_grape_juice.base", "Red Grape Juice");
            put("brew.middle-earth.white_grape_juice", "White Grape Juice");
            put("brew.middle-earth.white_grape_juice.base", "White Grape Juice");
            put("brew.middle-earth.strawberry_juice", "Strawberry Juice");
            put("brew.middle-earth.strawberry_juice.base", "Strawberry Juice");
            put("item.middle-earth.bread_and_jam", "Bread and Jam");
            put("item.middle-earth.mushrooms_and_bacon", "Mushrooms and Bacon");
            put("brew.middle-earth.stout", "Dwarven Stout");
            put("brew.middle-earth.stout.base", "Stout Wort");
            put("brew.middle-earth.fireweed_ale", "Fireweed Ale");
            put("brew.middle-earth.fireweed_ale.base", "Fireweed Wort");
            put("brew.middle-earth.mead", "Rohirric Mead");
            put("brew.middle-earth.mead.base", "Mead Must");
            put("brew.middle-earth.cider", "Cider");
            put("brew.middle-earth.cider.base", "Cider Must");
            put("brew.middle-earth.red_wine", "Red Wine");
            put("brew.middle-earth.red_wine.of", "%s Red Wine");
            put("brew.middle-earth.red_wine.base", "Red Grape Must");
            put("brew.middle-earth.white_wine", "White Wine");
            put("brew.middle-earth.white_wine.of", "%s White Wine");
            put("brew.middle-earth.white_wine.base", "White Grape Must");
            put("brew.middle-earth.dorwinion_wine", "Dorwinion-style Wine");
            put("brew.middle-earth.dorwinion_vintage", "Dorwinion Wine");
            put("tooltip.middle-earth.grown_in", "Grown in %s");
            put("region.middle-earth.lindon", "Lindon");
            put("region.middle-earth.lindon.land", "Lindon");
            put("region.middle-earth.ered_luin", "Ered Luin");
            put("region.middle-earth.ered_luin.land", "Ered Luin");
            put("region.middle-earth.shire", "Shire");
            put("region.middle-earth.shire.land", "the Shire");
            put("region.middle-earth.arthedain", "Arthedain");
            put("region.middle-earth.arthedain.land", "Arthedain");
            put("region.middle-earth.cardolan", "Cardolan");
            put("region.middle-earth.cardolan.land", "Cardolan");
            put("region.middle-earth.minhiriath", "Minhiriath");
            put("region.middle-earth.minhiriath.land", "Minhiriath");
            put("region.middle-earth.rhudaur", "Rhudaur");
            put("region.middle-earth.rhudaur.land", "Rhudaur");
            put("region.middle-earth.angmar", "Angmar");
            put("region.middle-earth.angmar.land", "Angmar");
            put("region.middle-earth.forodwaith", "Forodwaith");
            put("region.middle-earth.forodwaith.land", "Forodwaith");
            put("region.middle-earth.eregion", "Eregion");
            put("region.middle-earth.eregion.land", "Eregion");
            put("region.middle-earth.enedwaith", "Enedwaith");
            put("region.middle-earth.enedwaith.land", "Enedwaith");
            put("region.middle-earth.dunland", "Dunlendish");
            put("region.middle-earth.dunland.land", "Dunland");
            put("region.middle-earth.druwaith_iaur", "Drúwaith Iaur");
            put("region.middle-earth.druwaith_iaur.land", "Drúwaith Iaur");
            put("region.middle-earth.isengard", "Isengard");
            put("region.middle-earth.isengard.land", "Isengard");
            put("region.middle-earth.fangorn", "Fangorn");
            put("region.middle-earth.fangorn.land", "Fangorn");
            put("region.middle-earth.rohan", "Rohirric");
            put("region.middle-earth.rohan.land", "Rohan");
            put("region.middle-earth.gondor", "Gondorian");
            put("region.middle-earth.gondor.land", "Gondor");
            put("region.middle-earth.anorien", "Anórien");
            put("region.middle-earth.anorien.land", "Anórien");
            put("region.middle-earth.ithilien", "Ithilien");
            put("region.middle-earth.ithilien.land", "Ithilien");
            put("region.middle-earth.lebennin", "Lebennin");
            put("region.middle-earth.lebennin.land", "Lebennin");
            put("region.middle-earth.lossarnach", "Lossarnach");
            put("region.middle-earth.lossarnach.land", "Lossarnach");
            put("region.middle-earth.belfalas", "Belfalas");
            put("region.middle-earth.belfalas.land", "Belfalas");
            put("region.middle-earth.lamedon", "Lamedon");
            put("region.middle-earth.lamedon.land", "Lamedon");
            put("region.middle-earth.morthond", "Morthond");
            put("region.middle-earth.morthond.land", "Morthond");
            put("region.middle-earth.anfalas", "Anfalas");
            put("region.middle-earth.anfalas.land", "Anfalas");
            put("region.middle-earth.tolfalas", "Tolfalas");
            put("region.middle-earth.tolfalas.land", "Tolfalas");
            put("region.middle-earth.ered_nimrais", "Ered Nimrais");
            put("region.middle-earth.ered_nimrais.land", "Ered Nimrais");
            put("region.middle-earth.harondor", "Harondor");
            put("region.middle-earth.harondor.land", "Harondor");
            put("region.middle-earth.harad", "Haradric");
            put("region.middle-earth.harad.land", "Harad");
            put("region.middle-earth.umbar", "Umbar");
            put("region.middle-earth.umbar.land", "Umbar");
            put("region.middle-earth.khand", "Khandish");
            put("region.middle-earth.khand.land", "Khand");
            put("region.middle-earth.mordor", "Mordor");
            put("region.middle-earth.mordor.land", "Mordor");
            put("region.middle-earth.nurn", "Nurnen");
            put("region.middle-earth.nurn.land", "Nurn");
            put("region.middle-earth.brown_lands", "Brown Lands");
            put("region.middle-earth.brown_lands.land", "the Brown Lands");
            put("region.middle-earth.emyn_muil", "Emyn Muil");
            put("region.middle-earth.emyn_muil.land", "Emyn Muil");
            put("region.middle-earth.anduin_vales", "Anduin");
            put("region.middle-earth.anduin_vales.land", "the Vales of Anduin");
            put("region.middle-earth.lorien", "Lórien");
            put("region.middle-earth.lorien.land", "Lórien");
            put("region.middle-earth.misty_mountains", "Misty Mountain");
            put("region.middle-earth.misty_mountains.land", "the Misty Mountains");
            put("region.middle-earth.gundabad", "Gundabad");
            put("region.middle-earth.gundabad.land", "Gundabad");
            put("region.middle-earth.mirkwood", "Mirkwood");
            put("region.middle-earth.mirkwood.land", "Mirkwood");
            put("region.middle-earth.woodland_realm", "Woodland Realm");
            put("region.middle-earth.woodland_realm.land", "the Woodland Realm");
            put("region.middle-earth.dol_guldur", "Dol Guldur");
            put("region.middle-earth.dol_guldur.land", "Dol Guldur");
            put("region.middle-earth.dale", "Dalish");
            put("region.middle-earth.dale.land", "Dale");
            put("region.middle-earth.erebor", "Erebor");
            put("region.middle-earth.erebor.land", "Erebor");
            put("region.middle-earth.grey_mountains", "Grey Mountain");
            put("region.middle-earth.grey_mountains.land", "the Grey Mountains");
            put("region.middle-earth.iron_hills", "Iron Hills");
            put("region.middle-earth.iron_hills.land", "the Iron Hills");
            put("region.middle-earth.rhovanion", "Rhovanion");
            put("region.middle-earth.rhovanion.land", "Rhovanion");
            put("region.middle-earth.rhun", "Rhûnic");
            put("region.middle-earth.rhun.land", "Rhûn");
            put("region.middle-earth.rhudel", "Rhúdel");
            put("region.middle-earth.rhudel.land", "Rhúdel");
            put("region.middle-earth.dorwinion", "Dorwinion");
            put("region.middle-earth.dorwinion.land", "Dorwinion");
            put("region.middle-earth.tol_fuin", "Tol Fuin");
            put("region.middle-earth.tol_fuin.land", "Tol Fuin");
            put("region.middle-earth.tol_morwen", "Tol Morwen");
            put("region.middle-earth.tol_morwen.land", "Tol Morwen");
            put("region.middle-earth.himling", "Himling");
            put("region.middle-earth.himling.land", "Himling");
            put("tooltip.middle-earth.keg.wood.mulberry", "Mulberry staves");
            put("tooltip.middle-earth.keg.wood.walnut", "Walnut staves");
            put("brew.middle-earth.dorwinion_sparkling_wine", "Dorwinion Sparkling Wine");
            put("brew.middle-earth.dorwinion_sparkling_wine.still", "Dorwinion White Wine");
            put("brew.middle-earth.dorwinion_sparkling_wine.base", "White Grape Must");
            put("brew.middle-earth.dorwinion_style_sparkling_wine", "Dorwinion-style Sparkling Wine");
            put("brew.middle-earth.dorwinion_style_sparkling_wine.still", "Dorwinion-style White Wine");
            put("brew.middle-earth.dorwinion_style_sparkling_wine.base", "White Grape Must");
            put("tooltip.middle-earth.brew.vintage.young", "Young");
            put("tooltip.middle-earth.brew.vintage.fine", "Fine");
            put("tooltip.middle-earth.brew.vintage.great", "Great Vintage");
            put("tooltip.middle-earth.brew.grade.young", "Young");
            put("tooltip.middle-earth.brew.grade.fine", "Fine");
            put("tooltip.middle-earth.brew.grade.aged", "Aged");
            put("brew.middle-earth.blackberry_cider", "Blackberry Cider");
            put("brew.middle-earth.blackberry_cider.base", "Blackberry Cider Must");
            put("brew.middle-earth.blueberry_cider", "Blueberry Cider");
            put("brew.middle-earth.blueberry_cider.base", "Blueberry Cider Must");
            put("brew.middle-earth.raspberry_cider", "Raspberry Cider");
            put("brew.middle-earth.raspberry_cider.base", "Raspberry Cider Must");
            put("brew.middle-earth.strawberry_cider", "Strawberry Cider");
            put("brew.middle-earth.strawberry_cider.base", "Strawberry Cider Must");
            put("brew.middle-earth.cherry_cider", "Cherry Cider");
            put("brew.middle-earth.cherry_cider.base", "Cherry Cider Must");
            put("brew.middle-earth.plum_cider", "Plum Cider");
            put("brew.middle-earth.plum_cider.base", "Plum Cider Must");
            put("brew.middle-earth.perry", "Perry");
            put("brew.middle-earth.perry.base", "Perry Must");
            put("brew.middle-earth.mulled_wine.from.red_wine", "Mulled Wine");
            put("brew.middle-earth.mulled_wine.from.dorwinion_wine", "Dorwinion-style Mulled Wine");
            put("brew.middle-earth.mulled_wine.from.dorwinion_vintage", "Dorwinion Mulled Wine");
            put("brew.middle-earth.mulled_wine.from.blackberry_wine", "Blackberry Mulled Wine");
            put("brew.middle-earth.mulled_wine.from.blueberry_wine", "Blueberry Mulled Wine");
            put("brew.middle-earth.mulled_wine.from.raspberry_wine", "Raspberry Mulled Wine");
            put("brew.middle-earth.mulled_wine.from.rose_hip_wine", "Rose Hip Mulled Wine");
            put("brew.middle-earth.spiced_mead.from.mead", "Spiced Mead");
            put("brew.middle-earth.spiced_mead.from.beorns_mead", "Beorning Spiced Mead");
            put("brew.middle-earth.athelas_mead.from.mead", "Athelas Mead");
            put("brew.middle-earth.hot_cider.from.cider", "Hot Cider");
            put("brew.middle-earth.dorwinion_spiced_wine.from.dorwinion_vintage", "Dorwinion Spiced Wine");
            put("effect.middle-earth.heady", "Heady");
            put("effect.middle-earth.drowsy", "Drowsy");
            put("brew.middle-earth.dorwinion_wine.base", "Dorwinion Must");
            put("brew.middle-earth.orc_draught", "Orc Grog");
            put("brew.middle-earth.orc_draught.base", "Orc Mash");
            put("brew.middle-earth.miruvor", "Miruvor");
            put("brew.middle-earth.miruvor.base", "Miruvor Steep");
            put("brew.middle-earth.athelas_tincture", "Athelas Tincture");
            put("brew.middle-earth.athelas_tincture.base", "Athelas Tincture");
            put("brew.middle-earth.lavender_tea", "Lavender Tea");
            put("brew.middle-earth.lavender_tea.base", "Lavender Tea");
            put("brew.middle-earth.elanor_tea", "Elanor Tea");
            put("brew.middle-earth.elanor_tea.base", "Elanor Tea");
            put("brew.middle-earth.niphredil_draught", "Niphredil Draught");
            put("brew.middle-earth.niphredil_draught.base", "Niphredil Draught");
            put("brew.middle-earth.simbelmyne_tea", "Simbelmynë Tea");
            put("brew.middle-earth.simbelmyne_tea.base", "Simbelmynë Tea");
            put("brew.middle-earth.dandelion_tea", "Dandelion Tea");
            put("brew.middle-earth.dandelion_tea.base", "Dandelion Tea");
            put("brew.middle-earth.ginger_tea", "Ginger Tea");
            put("brew.middle-earth.ginger_tea.base", "Ginger Tea");
            put("brew.middle-earth.hot_chocolate", "Hot Chocolate");
            put("brew.middle-earth.hot_chocolate.base", "Hot Chocolate");
            put("block.middle-earth.tea_bush", "Tea Bush");
            put("block.middle-earth.coffee_bush", "Coffee Bush");
            put("brew.middle-earth.coffee", "Coffee");
            put("brew.middle-earth.coffee.base", "Coffee");
            put("brew.middle-earth.milky_coffee", "Milky Coffee");
            put("brew.middle-earth.milky_coffee.base", "Milky Coffee");
            put("brew.middle-earth.honeyed_coffee", "Honeyed Coffee");
            put("brew.middle-earth.honeyed_coffee.base", "Honeyed Coffee");
            put("brew.middle-earth.green_tea", "Green Tea");
            put("brew.middle-earth.green_tea.base", "Green Tea");
            put("brew.middle-earth.honeyed_green_tea", "Honeyed Green Tea");
            put("brew.middle-earth.honeyed_green_tea.base", "Honeyed Green Tea");
            put("brew.middle-earth.black_tea", "Black Tea");
            put("brew.middle-earth.black_tea.base", "Black Tea");
            put("brew.middle-earth.milky_black_tea", "Milky Black Tea");
            put("brew.middle-earth.milky_black_tea.base", "Milky Black Tea");
            put("brew.middle-earth.mulled_wine", "Mulled Wine");
            put("brew.middle-earth.mulled_wine.base", "Mulled Wine");
            put("brew.middle-earth.spiced_mead", "Spiced Mead");
            put("brew.middle-earth.spiced_mead.base", "Spiced Mead");
            put("brew.middle-earth.hot_cider", "Hot Cider");
            put("brew.middle-earth.hot_cider.base", "Hot Cider");
            put("brew.middle-earth.athelas_mead", "Athelas-infused Mead");
            put("brew.middle-earth.athelas_mead.base", "Athelas-infused Mead");
            put("item.middle-earth.bottle_of", "Bottle of %s");
            put("rei.middle-earth.category.crockpot", "Crockpot");
            put("rei.middle-earth.category.roasting_spit", "Roasting Spit");
            put("rei.middle-earth.category.butchering", "Butchering");
            put("rei.middle-earth.category.keg", "Keg");
            put("rei.middle-earth.category.drying_rack", "Drying Rack");
            put("rei.middle-earth.drying", "%s min in open air, four times faster over a fire. Rain stops it.");
            put("rei.middle-earth.drying.smoked", "When most of the drying happens in smoke from a fire below.");
            put("rei.middle-earth.crockpot.dish", "Up to %s servings, into a bowl or onto a plate");
            put("rei.middle-earth.crockpot.dish_full", "A full pot: %s servings, into a bowl or onto a plate");
            put("rei.middle-earth.crockpot.base", "Up to %s servings, bottled for a keg");
            put("rei.middle-earth.crockpot.base_full", "A full pot: %s servings, bottled for a keg");
            put("rei.middle-earth.crockpot.hot", "Up to %s servings, into a cup, tankard or bottle");
            put("rei.middle-earth.crockpot.hot_full", "A full pot: %s servings, into a cup, tankard or bottle");
            put("rei.middle-earth.roasting_spit.time", "%s s left alone, %s s turned by hand");
            put("rei.middle-earth.butchering", "Any dagger; it stays in the grid");
            put("rei.middle-earth.keg", "Ferments about %s min, then ages");
            put("message.middle-earth.cooking_pot.other_liquid", "The pot holds another liquid");
            put("hud.middle-earth.cooking_pot.liquid", "%s: %s servings");
            put("message.middle-earth.keg.hot", "Hot drinks and juices are served from the pot, not kegged");
            put(of(LangCategory.ITEM, "mutton_leg"), "Leg of Mutton");
            put("message.middle-earth.roasting_spit.fuel_full", "The fire bed is full");
            put("message.middle-earth.roasting_spit.taken", "Something is already roasting");
            put("message.middle-earth.roasting_spit.seasoned", "This roast is already seasoned");
            put("message.middle-earth.roasting_spit.seasoned_late", "Season a roast before it finishes");
            put("message.middle-earth.drying_rack.full", "The rack is full");
            put("tooltip.middle-earth.seasoned_with", "Seasoned with %s");
            put("hud.middle-earth.roasting_spit.burning", "Burning");
            put("hud.middle-earth.roasting_spit.no_fuel", "No Fuel: Add fuel");
            put("hud.middle-earth.roasting_spit.set_roast", "Set a roast on the spit");
            put("hud.middle-earth.roasting_spit.cold", "Cold: Add fuel");
            put("hud.middle-earth.roasting_spit.cold_done", "Cold: %s portions");
            put("hud.middle-earth.roasting_spit.warming", "Warming");
            put("hud.middle-earth.roasting_spit.roasting", "Roasting: Hold use on the crank to hurry it");
            put("hud.middle-earth.roasting_spit.turning", "Turning");
            put("hud.middle-earth.roasting_spit.warm", "Warm: %s portions to carve");
            put("hud.middle-earth.forge.heating", "Heating");
            put("hud.middle-earth.forge.no_fuel", "No Fuel: Add fuel");
            put("hud.middle-earth.forge.burning", "Burning");
            put("message.middle-earth.forge.full", "No room");
            put("message.middle-earth.forge.fuel_full", "Fuelbox full");
            put(of(LangCategory.BLOCK, "coal_forge"), "Forge Hearth");
            put("hud.middle-earth.crucible.take", "%s: Take the cast with tongs");
            put(of(LangCategory.BLOCK, "crucible"), "Crucible");
            put(of(LangCategory.BLOCK, "casting_bench"), "Casting Bench");
            put(of(LangCategory.BLOCK, "large_forge"), "Large Forge");
            put("message.middle-earth.large_forge.no_room", "No room: The Large Forge needs 3 wide, 3 high and 2 deep");
            put("message.middle-earth.casting_bench.full", "The moulds still hold a cast");
            put("message.middle-earth.casting_bench.liquid", "The metal is still liquid");
            put("message.middle-earth.casting_bench.no_metal", "The crucible is empty");
            put("message.middle-earth.crucible.other_metal", "That crucible holds another metal");
            put("message.middle-earth.crucible.vessel_full", "That crucible is full");
            put("message.middle-earth.casting_bench.cold", "The metal has set in the crucible: Melt it again");
            put("message.middle-earth.casting_bench.short", "Not enough metal: These moulds take %s ingots");
            put("message.middle-earth.casting_bench.no_mould", "That metal can't be cast in this mould");
            put("hud.middle-earth.casting_bench.mould", "%s (%s benches): Pour %s ingots");
            put("hud.middle-earth.casting_bench.take", "%s: Take the cast");
            put("hud.middle-earth.casting_bench.take_hot", "%s, hot: Take the cast with tongs");
            put(of(LangCategory.BLOCK, "foundry"), "Foundry");
            put(of(LangCategory.BLOCK, "dwarven_foundry"), "Dwarven Foundry");
            put(of(LangCategory.BLOCK, "elven_foundry"), "Elven Foundry");
            put(of(LangCategory.BLOCK, "orcish_foundry"), "Orcish Foundry");
            put(of(LangCategory.BLOCK, "foundry_piece"), "Foundry Piece");
            put("item.middle-earth.unfinished_piece.of", "Unfinished %s");
            put(of(LangCategory.KEY, "cancel_bounds"), "Cancel Builder's Tool Bounds");
            put(of(LangCategory.KEY, "map_teleport"), "Map Teleport");
            put(of(LangCategory.KEY, "map_fullscreen_toggle"), "Toggle Map Fullscreen");
            put(of(LangCategory.KEY, "cancel_bounds"), "Cancel Builder's Tool Bounds");

            put("modmenu.nameTranslation." + MiddleEarth.MOD_ID, "Middle-earth");
            put("modmenu.descriptionTranslation." + MiddleEarth.MOD_ID, "Join the legendary world of Tolkien's universe from The Lord of The Rings to the Hobbit and more!");
            put("modmenu.summaryTranslation." + MiddleEarth.MOD_ID, "Join the legendary world of Tolkien's universe from The Lord of The Rings to the Hobbit and more!");

            put(of(LangCategory.EMI, "forge"), "Forge");
            put(of(LangCategory.EMI, "anvil_shaping"), "Shaping Anvil");
            put(of(LangCategory.EMI, "artisan_table"), "Artisan Table");

            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "anvil_items"), "Anvil Items");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "bones"), "Bones");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "cloaks"), "Cloaks");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "cooked_poultry"), "Cooked Poultry");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "dyeable"), "Dyeable");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "feathers"), "Feathers");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "glowy"), "Glowing Items");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "ingot_shaping"), "Ingot Shaping");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "lead_ores"), "Lead Ores");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "mithril_ores"), "Mithril Ores");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "mod_planks"), "Middle-earth Planks");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "mod_stripped_logs"), "Middle-earth Stripped Logs");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "mushroom_stew_ingredient"), "Mushroom Stew Ingredient");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "nugget_shaping"), "Nugget Shaping");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "raw_poultry"), "Raw Poultry");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "eggs"), "Eggs");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "shard"), "Shard");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "shingles"), "Shingles");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "silver_ores"), "Silver Ores");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "thatchy"), "Thatch");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "tin"), "Tin");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "zinc"), "Zinc");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "tin_ores"), "Tin Ores");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "warg_food"), "Warg Food");
            put(of(LangCategory.TAG, "item." + MiddleEarth.MOD_ID, "worm"), "Worm");

            put(of(LangCategory.PAINTING, "author.boenndal"), "Boenndal");
            put(of(LangCategory.PAINTING, "author.scosher"), "Scosher");

            put(of(LangCategory.PAINTING, "dwarf_portrait.title"), "Dwarf Portrait");
            put(of(LangCategory.PAINTING, "elf_portrait.title"), "Elf Portrait");
            put(of(LangCategory.PAINTING, "hobbit_portrait.title"), "Hobbit Portrait");
            put(of(LangCategory.PAINTING, "human_portrait.title"), "Human Portrait");
            put(of(LangCategory.PAINTING, "orc_portrait.title"), "Orc Portrait");
            put(of(LangCategory.PAINTING, "note_board.title"), "Note Board");
            put(of(LangCategory.PAINTING, "pan_board.title"), "Pan Board");
            put(of(LangCategory.PAINTING, "rohirric_tapestry.title"), "Rohirric Tapestry");
            put(of(LangCategory.PAINTING, "small_mirror.title"), "Small Mirror");
            put(of(LangCategory.PAINTING, "tall_mirror.title"), "Tall Mirror");
            put(of(LangCategory.PAINTING, "prancing_pony.title"), "Prancing Pony");
            put(of(LangCategory.PAINTING, "tool_board.title"), "Tool Board");
            put(of(LangCategory.PAINTING, "gondorian_tapestry.title"), "Gondorian Tapestry");
            put(of(LangCategory.PAINTING, "dwarven_plaque.title"), "Dwarven Plaque");

            put(of(LangCategory.NPC_DATA, "npc"), "NPC");

            put(of(LangCategory.INSCRIPTION, "linking_dash"), "-");
            put(of(LangCategory.INSCRIPTION, "level"), "%d Level");
            put(of(LangCategory.INSCRIPTION, "levels"), "%d Levels");

            put("attribute.name.powdered_snow_immunity", "Powdered Snow Immunity");
            put("attribute.name.climbing_strength", "Climbing Strength");
            put("attribute.name.detection_range", "Detection Range");
            put("attribute.name.width_scale", "Width Scale");

            put("attribute.modifiers." + RacePools.RaceAttributes.TOTAL_DAMAGE_MODIFIER.getPath(), "Add Total Damage Multiplied");
            put("attribute.modifiers.creative_mode_block_range", "Creative Mode Block Range");
            put("attribute.modifiers.creative_mode_entity_range", "Creative Mode Entity Range");

            // TODO: make config translatable keys auto-generate
            // pairs

            // client config
            put(of(LangCategory.CONFIG, "client.section.title"), "Client Configs");
            put(of(LangCategory.CONFIG, "client.comment.title.line_1"), "This file stores client configuration options for the Middle-earth mod.");
            put(of(LangCategory.CONFIG, "client.comment.gui"), "GUI configurations");
            put(of(LangCategory.CONFIG, "client.description.gui.line_1"), "Should you see the map overlay button in the middle-earth map gui?");
            put(of(LangCategory.CONFIG, "client.comment.npc"), "NPC simplified model");
            put(of(LangCategory.CONFIG, "client.description.npc.line_1"), "Should you see the experimental npc visuals, or use the simplified version.");
            put(of(LangCategory.CONFIG, "client.comment.lod"), "LOD distance for NPCs");
            put(of(LangCategory.CONFIG, "client.description.lod.line_1"), "Distance of rendering armor on NPCs");
            put(of(LangCategory.CONFIG, "client.description.lod.line_2"), "Distance of rendering NPCs features (long hair, ears, etc.)");
            put(of(LangCategory.CONFIG, "client.comment.glint"), "Glint config");
            put(of(LangCategory.CONFIG, "client.description.glint.line_1"), "Should glint be disabled in middle-earth");

            // server config / common config
            put(of(LangCategory.CONFIG, "server.section.title"), "Server Configs");
            put(of(LangCategory.CONFIG, "server.comment.title.line_1"), "This file stores server/host configuration options for the Middle-earth mod.");
            put(of(LangCategory.CONFIG, "server.comment.world"), "World configurations");
            put(of(LangCategory.CONFIG, "server.description.world.line_1"), "Should players respawn at their selected spawn location in Middle-earth if they die without having a bed assigned?");
            put(of(LangCategory.CONFIG, "server.description.world.line_2"), "Should players be able to return to the overworld by reusing the starlight phial?");
            put(of(LangCategory.CONFIG, "server.description.world.line_3"), "Should procedural structures (such as Orthanc) generate in Middle-earth?");
            put(of(LangCategory.CONFIG, "server.description.world.line_4"), "Maximum amount of non-persistent entity per type in Middle-earth");
            put(of(LangCategory.CONFIG, "server.comment.player"), "PlayerFactionData configurations");
            put(of(LangCategory.CONFIG, "server.description.player.line_1"), "Should players be allowed to change factions when they use the starlight phial?");
            put(of(LangCategory.CONFIG, "server.description.player.line_2"), "Should players keep their race when returning to the Overworld");
            put(of(LangCategory.CONFIG, "server.description.player.line_3"), "Amount of time before teleporting");
            put(of(LangCategory.CONFIG, "server.comment.mount"), "Mount configurations");
            put(of(LangCategory.CONFIG, "server.description.mount.line_1"), "Should players and NPCs be allowed to ride broadhoof goats?");
            put(of(LangCategory.CONFIG, "server.comment.food"), "Food configurations");
            put(of(LangCategory.CONFIG, "server.description.food.line_1"), "Should players be allowed to craft golden apples and golden carrots in Middle-earth?");
            put(of(LangCategory.CONFIG, "server.comment.golem"), "Golem configurations");
            put(of(LangCategory.CONFIG, "server.description.golem.line_1"), "Should players be allowed to place golems with block patterns in Middle-earth?");
            put(of(LangCategory.CONFIG, "server.comment.enchant"), "Enchants configurations");
            put(of(LangCategory.CONFIG, "server.description.enchant.line_1"), "What is the maximum level a sharpness can have in an anvil output");
            put(of(LangCategory.CONFIG, "server.description.enchant.line_2"), "What is the maximum level a power can have in an anvil output");
            putAll(WorldTranslations.ENTRIES);
        }
    };

    public static String of(LangCategory langCategory, String otherPrefix, String value) {
        return MiddleEarth.rawTranslationKey(langCategory.Prefix + "." + otherPrefix, value);
    }
    public static String of(LangCategory langCategory, String value) {
        return of(langCategory, MiddleEarth.MOD_ID, value);
    }
    public static String ofRaw(LangCategory langCategory, String value) {
        return MiddleEarth.rawTranslationKey(langCategory, value);
    }
}
