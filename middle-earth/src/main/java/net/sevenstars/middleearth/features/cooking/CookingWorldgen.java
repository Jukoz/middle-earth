package net.sevenstars.middleearth.features.cooking;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.GenerationStep;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.Arrays;

/**
 * The wild plants of cooking and brewing (grape, hop and bean vines, barley, lembas grain, ginger, herbs, berry, tea and coffee bushes,
 * field mushrooms) and rock salt veins, added to the ME biomes at load so the shared biome files stay untouched.
 * The features themselves are plain JSON under worldgen/configured_feature and worldgen/placed_feature.
 */
public class CookingWorldgen {
    private static final String[] RED_GRAPES = {"gondor", "gondor_hill", "ithilien", "ithilien_glade", "lebennin", "lossarnach",
        "belfalas", "dorwinion", "dorwinion_hills", "lindon", "lindon_meadow"};
    private static final String[] WHITE_GRAPES = {"gondor", "gondor_hill", "lebennin", "lossarnach", "belfalas",
        "dorwinion", "dorwinion_hills", "lindon", "lindon_meadow"};
    // hedges, thickets and woodland edges wherever ale is brewed: hobbits, Bree, Rohan, Gondor, Dale and the Lake, Dunland,
    // the Vales of Anduin, the Easterlings and the Dwarves of the Blue Mountains, Iron Hills and Erebor
    private static final String[] HOPS = {"shire", "shire_woods", "shire_forest", "shire_edge", "shire_hills", "old_arthedain",
        "old_arthedain_forest", "old_arthedain_meadow", "old_cardolan", "old_cardolan_forest", "the_angle", "minhiriath", "enedwaith",
        "rohan", "rohan_forest", "anorien", "anorien_riverside", "gondor_forest", "lossarnach", "lebennin", "dale", "dale_forest",
        "dale_meadow", "dale_riverside", "long_lake_shores", "anduin_vales", "anduin_vales_forest", "eastern_rhovanion_forest",
        "northern_rhovanion_forest", "dunland", "dunland_foothills", "northern_dunland_glade", "eregion_forest", "rhun_forest",
        "blue_mountains_foothills", "blue_mountains_woods", "iron_hills_frontier", "iron_foothills", "lonely_mountain_foothills"};
    private static final String[] BEANS = {"shire", "shire_hills", "old_cardolan", "minhiriath", "gondor", "lossarnach", "lebennin",
        "anorien", "dale_meadow", "rohan_field"};
    private static final String[] GINGER = {"harad_woods", "umbar_woods", "ithilien", "ithilien_glade", "belfalas_forest"};
    // the pot-herbs of Ithilien, spread to the warm hills and meadows where they would thrive
    private static final String[] THYME = {"ithilien", "ithilien_glade", "gondor_hill", "lossarnach", "lebennin_hills", "lamedon_hills",
        "anorien_foothills", "dorwinion_hills", "the_white_downs", "north_downs", "barrow_downs"};
    private static final String[] SAGE = {"ithilien", "ithilien_glade", "gondor_hill", "lossarnach", "lamedon", "dorwinion_hills", "harondor"};
    private static final String[] MARJORAM = {"ithilien", "ithilien_glade", "gondor", "lebennin", "lossarnach", "belfalas_hills", "dorwinion"};
    // the healing herbs: yarrow on open meadows, comfrey on damp ground by rivers, feverfew on Gondor's warm hills,
    // chamomile in the fields of the Shire, the Mark and Ithilien
    private static final String[] YARROW = {"shire", "shire_edge", "shire_hills", "old_arthedain_meadow", "old_cardolan", "rohan",
        "rohan_field", "anorien", "dale_meadow"};
    private static final String[] COMFREY = {"shire", "shire_woods", "anduin_vales", "anorien_riverside", "dale_riverside",
        "long_lake_shores", "lossarnach_valley"};
    private static final String[] FEVERFEW = {"gondor", "gondor_hill", "ithilien", "lebennin", "lebennin_hills", "lossarnach", "belfalas_hills"};
    private static final String[] CHAMOMILE = {"shire", "shire_edge", "rohan_field", "ithilien", "ithilien_glade", "anorien",
        "pelennor_fields"};
    // mint wants wet feet: stream banks and riversides in the Shire, Gondor and Ithilien
    private static final String[] MINT = {"shire", "shire_woods", "anorien_riverside", "gondor", "ithilien", "ithilien_glade", "lebennin_shores",
        "lossarnach_valley"};
    private static final String[] PARSLEY = {"ithilien", "ithilien_glade", "gondor", "lebennin", "lossarnach_valley", "anorien_riverside"};
    // a hardy grain, wild on open grassland, fields and low hills across most of the temperate lands, Nurn's fields included
    private static final String[] BARLEY = {"shire", "shire_edge", "shire_hills", "the_wold", "the_wold_wheat_field", "enedwaith",
            "enedwaith_field", "enedwaith_wheat_field", "minhiriath", "minhiriath_wheat_field", "rohan", "rohan_field", "anorien",
            "anorien_riverside", "anorien_foothills", "pelennor_fields", "pelennor_wheat_field", "gondor", "gondor_hill", "lossarnach",
            "lossarnach_valley", "lebennin", "lebennin_hills", "lamedon", "lamedon_hills", "belfalas", "belfalas_hills", "ithilien",
            "harondor", "dale", "dale_meadow", "dale_riverside", "long_lake_shores", "anduin_vales", "the_angle", "old_cardolan",
            "old_cardolan_hill", "old_arthedain", "old_arthedain_meadow", "old_rhudaur", "eregion", "dunland", "dunland_hills",
            "northern_dunland_glade", "druwaith_iaur", "high_moor_vale", "hills_of_evendim", "north_downs", "the_white_downs",
            "barrow_downs", "lindon", "lindon_meadow", "blue_mountains_foothills", "iron_hills_frontier", "iron_foothills",
            "lonely_mountain_foothills", "eastern_rhovanion", "southeast_rhovanion", "southeast_rhovanion_field", "rhun", "rhun_field",
            "dorwinion", "dorwinion_hills", "gundabad_plains", "nurn", "nurn_hill"};
    private static final String[] RASPBERRY = {"shire_woods", "shire_forest", "old_arthedain_forest", "old_cardolan_forest", "trollshaws",
            "eregion_forest", "lindon_forest", "blue_mountains_woods", "anduin_vales_forest", "mirkwood_edge", "woodland_glade", "dale_forest", "rohan_forest"};
    // hedgerows and woodland edges of the Shire, Bree-land, Eriador and Gondor
    private static final String[] BLACKBERRY = {"shire", "shire_edge", "shire_hills", "old_arthedain", "old_arthedain_meadow", "old_cardolan",
            "old_rhudaur", "eregion", "gondor", "gondor_hill", "gondor_forest", "anduin_vales"};
    // cool pine woods and moors
    private static final String[] BLUEBERRY = {"north_downs", "misty_mountains_base", "high_moor", "high_moor_hills", "old_rhudaur_hill",
            "old_angmar_forest", "mirkwood", "northern_rhovanion_forest", "northern_rhovanion_hills", "grey_mountains_base",
            "eastern_rhovanion_forest", "woodland_foothills"};
    // Yavanna's corn, wild only in the glades and meadows of the Elves
    private static final String[] LEMBAS_GRAIN = {"lothlorien_glade", "lothlorien_blossom", "woodland_glade", "lindon_meadow", "eregion_glade"};
    private static final String[] CARAWAY = {"shire", "shire_edge", "dale_meadow", "rohan_field", "anorien", "enedwaith_field"};
    private static final String[] FIELD_MUSHROOM = {"shire", "shire_edge", "the_angle", "old_arthedain_meadow", "anduin_vales", "dale_meadow",
            "lindon_meadow", "enedwaith"};
    private static final String[] WHITE_SALT = {"ocean", "ocean_coast", "lindon_shores", "lindon_shores_cliffs", "belfalas_beach",
        "lebennin_shores", "beleriand_island", "tolfalas", "ethir_anduin", "western_shores", "northern_shingle"};
    private static final String[] PINK_SALT = {"harad", "harad_desert", "harad_great_dunes", "harad_stone_badlands", "harad_oasis", "harondor", "umbar", "corsair_coasts", "nurn", "eastern_nurn",
        "nurn_sea", "rhun", "rhun_field", "sea_of_rhun"};

    // tea on mild, moist hills from the East to Lindon; coffee only where no frost comes: the far south and Gondor's warm coast
    private static final String[] TEA = {"rhun_forest", "rhun_hidden_blossom", "rhun_field", "dorwinion", "dorwinion_hills", "dorwinion_lavender_field",
        "southeast_rhovanion", "southeast_rhovanion_field", "ithilien", "ithilien_glade", "lossarnach", "lossarnach_cherry_blossom", "lebennin_hills",
        "belfalas_hills", "lamedon", "lamedon_hills", "lindon", "lindon_forest", "lindon_hidden_blossom", "lindon_meadow", "eregion", "eregion_forest", "eregion_glade"};
    private static final String[] COFFEE = {"harad_woods", "harad_oasis", "oasis", "umbar", "umbar_woods", "mangrove_pond", "harondor", "khand_scrub",
        "belfalas_forest", "lebennin", "tolfalas", "ithilien_wastes", "ithilien_wastes_glade"};

    public static void register() {
        add(RED_GRAPES, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_red_grapes");
        add(WHITE_GRAPES, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_white_grapes");
        add(HOPS, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_hops");
        add(BEANS, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_beans");
        add(GINGER, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_ginger");
        net.fabricmc.fabric.api.registry.CompostingChanceRegistry.INSTANCE.add(CookingBlocks.WILD_GINGER, 0.5F);   // as the other wild crops
        add(THYME, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_thyme");
        add(SAGE, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_sage");
        add(YARROW, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_yarrow");
        add(COMFREY, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_comfrey");
        add(FEVERFEW, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_feverfew");
        add(CHAMOMILE, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_chamomile");
        add(MINT, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_mint");
        add(MARJORAM, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_marjoram");
        add(PARSLEY, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_parsley");
        add(BARLEY, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_barley");
        add(RASPBERRY, GenerationStep.Feature.VEGETAL_DECORATION, "patch_raspberry_bush");
        add(BLACKBERRY, GenerationStep.Feature.VEGETAL_DECORATION, "patch_blackberry_bush");
        add(BLUEBERRY, GenerationStep.Feature.VEGETAL_DECORATION, "patch_blueberry_bush");
        add(FIELD_MUSHROOM, GenerationStep.Feature.VEGETAL_DECORATION, "patch_field_mushroom");
        add(LEMBAS_GRAIN, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_lembas_grain");
        add(CARAWAY, GenerationStep.Feature.VEGETAL_DECORATION, "patch_wild_caraway");
        add(WHITE_SALT, GenerationStep.Feature.UNDERGROUND_ORES, "ore_white_rock_salt");
        add(PINK_SALT, GenerationStep.Feature.UNDERGROUND_ORES, "ore_pink_rock_salt");
        add(TEA, GenerationStep.Feature.VEGETAL_DECORATION, "patch_tea_bush");
        add(COFFEE, GenerationStep.Feature.VEGETAL_DECORATION, "patch_coffee_bush");
    }

    @SuppressWarnings("unchecked")
    private static void add(String[] biomes, GenerationStep.Feature step, String feature) {
        RegistryKey<Biome>[] keys = Arrays.stream(biomes).map(b -> RegistryKey.of(RegistryKeys.BIOME, MiddleEarth.id(b))).toArray(RegistryKey[]::new);
        BiomeModifications.addFeature(BiomeSelectors.includeByKey(keys), step, RegistryKey.of(RegistryKeys.PLACED_FEATURE, MiddleEarth.id(feature)));
    }
}
