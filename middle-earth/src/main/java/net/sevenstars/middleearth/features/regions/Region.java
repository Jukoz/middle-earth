package net.sevenstars.middleearth.features.regions;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.sevenstars.middleearth.world.biomes.BiomeKeyRegistryME.*;

// The English name & subtitle only go into the generated en_us file
public record Region(String id, String englishName, String englishSubtitle) {
    public static final List<Region> ALL = new ArrayList<>();
    private static final Map<RegistryKey<Biome>, Region> BY_BIOME = new HashMap<>();

    // Rivers, ponds, oceans & caves have no region, so passing through one doesn't count as leaving
    static {
        // ERIADOR
        add("shire", "The Shire", "Home of the Hobbits",
                SHIRE, SHIRE_EDGE, SHIRE_FOREST, SHIRE_HILLS, SHIRE_WOODS);
        add("white_downs", "The White Downs", "Home of the Free Fair",
                THE_WHITE_DOWNS);
        add("old_forest", "The Old Forest", "Where the trees whisper",
                THE_OLD_FOREST);
        add("barrow_downs", "The Barrow-downs", "Tyrn Gorthad",
                BARROW_DOWNS);
        add("arthedain", "Arthedain", "Realm of the Edain",
                OLD_ARTHEDAIN, OLD_ARTHEDAIN_FOREST, OLD_ARTHEDAIN_MEADOW, OLD_ARTHEDAIN_FOOTHILL);
        add("cardolan", "Cardolan", "Fallen land of the Dúnedain",
                OLD_CARDOLAN, OLD_CARDOLAN_FOREST, OLD_CARDOLAN_HILL);
        add("rhudaur", "Rhudaur", "Once in league with Angmar",
                OLD_RHUDAUR, OLD_RHUDAUR_FOREST, OLD_RHUDAUR_HILL);
        add("angmar", "Angmar", "Realm of the Witch-king",
                OLD_ANGMAR, OLD_ANGMAR_FOREST, OLD_ANGMAR_COLD_HILL, OLD_ANGMAR_FROZEN_HILL);
        add("hills_of_evendim", "Hills of Evendim", "Emyn Uial",
                HILLS_OF_EVENDIM);
        add("north_downs", "The North Downs", "By Norbury of the Kings",
                NORTH_DOWNS);
        add("angle", "The Angle", "Between Hoarwell and Loudwater",
                THE_ANGLE);
        add("trollshaws", "The Trollshaws", "The Trolls' Wood",
                TROLLSHAWS);
        add("high_moor", "The High Moor", "At the feet of the Misty Mountains",
                HIGH_MOOR, HIGH_MOOR_VALE, HIGH_MOOR_HILLS);
        add("eregion", "Eregion", "Hollin, Land of Holly",
                EREGION, EREGION_FOREST, EREGION_GLADE);
        add("minhiriath", "Minhiriath", "Between the Rivers",
                MINHIRIATH, MINHIRIATH_WHEAT_FIELD);
        add("enedwaith", "Enedwaith", "The Middle Region",
                ENEDWAITH, ENEDWAITH_FIELD, ENEDWAITH_WHEAT_FIELD);
        add("dunland", "Dunland", "Land of the Dunlendings",
                DUNLAND, DUNLAND_FOOTHILLS, DUNLAND_HILLS, NORTHERN_DUNLAND_GLADE);
        add("lindon", "Lindon", "Land of the Grey Havens",
                LINDON, LINDON_FOREST, LINDON_HIDDEN_BLOSSOM, LINDON_MEADOW, LINDON_SHORES, LINDON_SHORES_CLIFFS);
        add("blue_mountains", "The Blue Mountains", "Ered Luin",
                BLUE_MOUNTAINS, BLUE_MOUNTAINS_FOOTHILLS, BLUE_MOUNTAINS_BASE, BLUE_MOUNTAINS_HIGH_LANDS,
                BLUE_MOUNTAINS_PEAKS, BLUE_MOUNTAINS_WOODS);
        add("western_isles", "The Western Isles", "Remnants of Beleriand",
                BELERIAND_ISLAND);
        add("forodwaith", "Forodwaith", "The Northern Waste",
                FORODWAITH, NORTHERN_WASTELANDS);
        add("forochel", "Forochel", "Land of the Snowmen",
                SOUTHERN_FOROCHEL);

        // MISTY MOUNTAINS & VALES OF ANDUIN
        add("misty_mountains", "The Misty Mountains", "Hithaeglir",
                MISTY_MOUNTAINS, MISTY_MOUNTAINS_BASE, MISTY_MOUNTAINS_PEAKS);
        add("caradhras", "Caradhras", "Redhorn the Cruel",
                CARADHRAS, CARADHRAS_BASE, CARADHRAS_PEAKS);
        add("celebdil", "Celebdil", "The Silvertine",
                CELEBDIL, CELEBDIL_BASE, CELEBDIL_PEAKS);
        add("fanuidhol", "Fanuidhol", "Cloudyhead",
                FANUIDHOL, FANUIDHOL_BASE, FANUIDHOL_PEAKS);
        add("gundabad", "Gundabad", "Where Durin awoke",
                MOUNT_GUNDABAD, MOUNT_GUNDABAD_BASE, MOUNT_GUNDABAD_PEAKS, GUNDABAD_PLAINS, GUNDABAD_WOODS);
        add("vales_of_anduin", "Vales of Anduin", "Land of the Great River",
                ANDUIN_VALES, ANDUIN_VALES_FOREST, DARK_ANDUIN_VALES);
        add("lothlorien", "Lothlórien", "The Golden Wood",
                LOTHLORIEN, LOTHLORIEN_GLADE, LOTHLORIEN_BLOSSOM, LORIEN_EDGE);
        add("fangorn_forest", "Fangorn Forest", "The Entwood",
                FANGORN, FANGORN_FOOTHILLS);

        // RHOVANION
        add("mirkwood", "Mirkwood", "Once Greenwood the Great",
                MIRKWOOD, MIRKWOOD_EDGE, MIRKWOOD_FOOTHILLS, MIRKWOOD_SWAMP, MIRKWOOD_MARSHES,
                NORTHERN_MIRKWOOD_MARSHES, NORTHERN_MIRKWOOD_SWAMP, DARK_MIRKWOOD, DARK_MIRKWOOD_EDGE, WEBBED_WOODS,
                WEBBED_DARK_WOODS);
        add("mountains_of_mirkwood", "Mountains of Mirkwood", "Emyn Duir",
                MIRKWOOD_MOUNTAINS, MIRKWOOD_MOUNTAINS_BASE, MIRKWOOD_MOUNTAINS_PEAKS);
        add("dol_guldur", "Dol Guldur", "Hill of Sorcery",
                DOL_GULDUR, DOL_GULDUR_HILL);
        add("woodland_realm", "The Woodland Realm", "Realm of the Elvenking",
                WOODLAND_REALM, WOODLAND_FOOTHILLS, WOODLAND_GLADE, WOODLAND_HILLS, AUTUMN_WOODLAND);
        add("east_bight", "The East Bight", "Clearing of the Northmen",
                EAST_BIGHT);
        add("long_lake", "The Long Lake", "Waters of Esgaroth",
                LONG_LAKE, LONG_LAKE_SHORES);
        add("long_marshes", "The Long Marshes", "Fens of the Forest River",
                LONG_MARSHES);
        add("dale", "Dale", "Realm of the Bardings",
                DALE, DALE_CITY, DALE_FOREST, DALE_MEADOW, DALE_RIVERSIDE);
        add("lonely_mountain", "The Lonely Mountain", "Erebor",
                LONELY_MOUNTAIN, LONELY_MOUNTAIN_FOOTHILLS, LONELY_MOUNTAIN_BASE, LONELY_MOUNTAIN_PEAKS,
                LONELY_MOUNTAIN_TAIGA);
        add("desolation_of_the_dragon", "Desolation of the Dragon", "Burned by Smaug",
                DESOLATED_LANDS);
        add("iron_hills", "The Iron Hills", "Home of the Longbeards",
                IRON_HILLS, IRON_HILLS_PLAINS, IRON_FOOTHILLS, IRON_HILLS_BASE, IRON_HILLS_PEAKS);
        add("grey_mountains", "The Grey Mountains", "Ered Mithrin",
                GREY_MOUNTAINS, GREY_MOUNTAINS_BASE, GREY_MOUNTAINS_PEAKS, GREY_PLAINS, GREY_FOREST, GREY_ASHEN_WOODS);
        add("withered_heath", "The Withered Heath", "Breeding-ground of dragons",
                WITHERED_HEATH);
        add("rhovanion", "Rhovanion", "Wilderland",
                EASTERN_RHOVANION, EASTERN_RHOVANION_FOREST, NORTHERN_RHOVANION_FOREST, NORTHERN_RHOVANION_HILLS,
                SOUTHEAST_RHOVANION, SOUTHEAST_RHOVANION_FIELD);
        add("brown_lands", "The Brown Lands", "Lost gardens of the Entwives",
                BROWN_LANDS);
        add("dorwinion", "Dorwinion", "Land of Vineyards",
                DORWINION, DORWINION_HILLS, DORWINION_LAVENDER_FIELD);
        add("rhun", "Rhûn", "The East",
                RHUN, RHUN_FIELD, RHUN_FOREST, RHUN_HIDDEN_BLOSSOM);
        add("sea_of_rhun", "Sea of Rhûn", "The Inland Sea",
                SEA_OF_RHUN);

        // ROHAN & ISENGARD
        add("rohan", "Rohan", "The Riddermark",
                ROHAN, ROHAN_FIELD, ROHAN_FOREST);
        add("wold", "The Wold", "Uplands of the Riddermark",
                THE_WOLD, THE_WOLD_WHEAT_FIELD);
        add("isengard", "Isengard", "The Iron Fortress",
                ISENGARD, ISENGARD_HILL);
        add("nan_curunir", "Nan Curunír", "The Wizard's Vale",
                NAN_CURUNIR);
        add("white_mountains", "The White Mountains", "Ered Nimrais",
                WHITE_MOUNTAINS, WHITE_MOUNTAINS_BASE, WHITE_MOUNTAINS_PEAKS);
        add("druwaith_iaur", "Drúwaith Iaur", "The Old Púkel-land",
                DRUWAITH_IAUR);

        // GONDOR
        add("gondor", "Gondor", "The South-kingdom",
                GONDOR, GONDOR_FOREST, GONDOR_HILL);
        add("anorien", "Anórien", "Sunlending",
                ANORIEN, ANORIEN_RIVERSIDE, ANORIEN_FOOTHILLS);
        add("pelennor_fields", "The Pelennor Fields", "Townlands of Minas Tirith",
                PELENNOR_FIELDS, PELENNOR_WHEAT_FIELD);
        add("osgiliath", "Osgiliath", "Citadel of the Stars",
                OSGILIATH);
        add("ithilien", "Ithilien", "Land of the Moon",
                ITHILIEN, ITHILIEN_GLADE, ITHILIEN_WASTES, ITHILIEN_WASTES_GLADE);
        add("lossarnach", "Lossarnach", "Flowery Arnach",
                LOSSARNACH, LOSSARNACH_CHERRY_BLOSSOM, LOSSARNACH_VALLEY, LOSSARNACH_VALLEY_RED,
                LOSSARNACH_VALLEY_ORANGE, LOSSARNACH_VALLEY_YELLOW, LOSSARNACH_VALLEY_GREEN);
        add("lebennin", "Lebennin", "Land of Five Streams",
                LEBENNIN, LEBENNIN_HILLS, LEBENNIN_SHORES);
        add("belfalas", "Belfalas", "Land of the Prince",
                BELFALAS, BELFALAS_FOREST, BELFALAS_HILLS, BELFALAS_BEACH);
        add("lamedon", "Lamedon", "Beneath the White Mountains",
                LAMEDON, LAMEDON_HILLS);
        add("blackroot_vale", "Blackroot Vale", "Vale of the Morthond",
                BLACKROOT_VALE, BLACKROOT_FOREST);
        add("ethir_anduin", "Ethir Anduin", "Mouths of the Great River",
                ETHIR_ANDUIN, ETHIR_ANDUIN_RIVER_DELTA);
        add("tolfalas", "Tolfalas", "Isle of the Bay of Belfalas",
                TOLFALAS);
        add("harondor", "Harondor", "South Gondor",
                HARONDOR);

        // BORDERS OF MORDOR
        add("emyn_muil", "Emyn Muil", "The Drear Hills",
                EMYN_MUIL, EMYN_MUIL_CLIFFS, EMYN_MUIL_PEAKS, EMYN_MUIL_POND);
        add("sarn_gebir", "Sarn Gebir", "Rapids of the Great River",
                SARN_GEBIR_SHORES, SARN_GEBIR_WILDLANDS);
        add("nen_hithoel", "Nen Hithoel", "The Mist-cool Water",
                NEN_HITHOEL, NEN_HITHOEL_RAPIDS, NEN_HITHOEL_SHORES, NEN_HITHOEL_FOREST);
        add("nindalf", "Nindalf", "The Wetwang",
                NINDALF);
        add("dead_marshes", "The Dead Marshes", "Mere of Dead Faces",
                DEAD_MARSHES, DEAD_MARSHES_WATER);
        add("dagorlad", "Dagorlad", "The Battle Plain",
                DAGORLAD);

        // MORDOR
        add("mordor", "Mordor", "The Land of Shadow",
                MORDOR, MORDOR_ASHEN_FOREST, MORDOR_HILL, MORDOR_WASTES, TOROGWAITH);
        add("gorgoroth", "Gorgoroth", "Valley of Terror",
                GORGOROTH, GORGOROTH_ASHEN_WOODS, GORGOROTH_DELTA);
        add("mount_doom", "Mount Doom", "Orodruin",
                MOUNT_DOOM, MOUNT_DOOM_PIT);
        add("udun", "Udûn", "The Dark Pit",
                UDUN);
        add("morgul_vale", "Morgul Vale", "Imlad Morgul",
                MORGUL_VALE, MORGUL_FOREST);
        add("ephel_duath", "Ephel Dúath", "Mountains of Shadow",
                EPHEL_DUATH, EPHEL_DUATH_BASE, EPHEL_DUATH_PEAKS);
        add("ered_lithui", "Ered Lithui", "The Ash Mountains",
                ERED_LITHUI, ERED_LITHUI_BASE, ERED_LITHUI_PEAKS);
        add("nurn", "Núrn", "Slave-fields of Mordor",
                NURN, NURN_FOREST, NURN_HILL, NURN_EDGE, NURN_EDGE_WOODS, EASTERN_NURN);
        add("sea_of_nurnen", "Sea of Núrnen", "The Sad Water",
                NURN_SEA);

        // THE SOUTH
        add("harad", "Harad", "The Sunlands",
                HARAD, HARAD_DESERT, HARAD_WOODS);
        add("umbar", "Umbar", "Haven of the Corsairs",
                UMBAR, UMBAR_WOODS, CORSAIR_COASTS);
    }

    @SafeVarargs
    private static void add(String id, String englishName, String englishSubtitle, RegistryKey<Biome>... biomes) {
        Region region = new Region(id, englishName, englishSubtitle);
        ALL.add(region);
        for(RegistryKey<Biome> biome : biomes) {
            BY_BIOME.put(biome, region);
        }
    }

    @Nullable
    public static Region of(RegistryEntry<Biome> biome) {
        return biome.getKey().map(BY_BIOME::get).orElse(null);
    }

    public String nameKey() {
        return "region." + MiddleEarth.MOD_ID + "." + id;
    }

    public String subtitleKey() {
        return nameKey() + ".subtitle";
    }

    public Text name() {
        return Text.translatable(nameKey());
    }

    public Text subtitle() {
        return Text.translatable(subtitleKey());
    }
}
