package net.sevenstars.middleearth.features.regions;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static net.sevenstars.middleearth.resources.datas.common.DispositionType.*;
import static net.sevenstars.middleearth.world.biomes.BiomeKeyRegistryME.*;

// The English name & subtitle only go into the generated en_us file
public record Region(String id, DispositionType disposition, String englishName, String englishSubtitle, List<RegistryKey<Biome>> biomes) {
    // Rivers, ponds, oceans & caves have no region, so passing through one doesn't count as leaving
    public static final List<Region> ALL = List.of(
            // ERIADOR
            new Region("shire", GOOD, "The Shire", "Home of the Hobbits",
                    SHIRE, SHIRE_EDGE, SHIRE_FOREST, SHIRE_HILLS, SHIRE_WOODS),
            new Region("white_downs", GOOD, "The White Downs", "Home of the Free Fair",
                    THE_WHITE_DOWNS),
            new Region("old_forest", NEUTRAL, "The Old Forest", "Where the trees whisper",
                    THE_OLD_FOREST),
            new Region("barrow_downs", NEUTRAL, "The Barrow-downs", "Tyrn Gorthad",
                    BARROW_DOWNS),
            new Region("arthedain", GOOD, "Arthedain", "Realm of the Edain",
                    OLD_ARTHEDAIN, OLD_ARTHEDAIN_FOREST, OLD_ARTHEDAIN_MEADOW, OLD_ARTHEDAIN_FOOTHILL),
            new Region("cardolan", GOOD, "Cardolan", "Fallen land of the Dúnedain",
                    OLD_CARDOLAN, OLD_CARDOLAN_FOREST, OLD_CARDOLAN_HILL),
            new Region("rhudaur", NEUTRAL, "Rhudaur", "Once in league with Angmar",
                    OLD_RHUDAUR, OLD_RHUDAUR_FOREST, OLD_RHUDAUR_HILL),
            new Region("angmar", EVIL, "Angmar", "Realm of the Witch-king",
                    OLD_ANGMAR, OLD_ANGMAR_FOREST, OLD_ANGMAR_COLD_HILL, OLD_ANGMAR_FROZEN_HILL),
            new Region("hills_of_evendim", GOOD, "Hills of Evendim", "Emyn Uial",
                    HILLS_OF_EVENDIM),
            new Region("north_downs", GOOD, "The North Downs", "By Norbury of the Kings",
                    NORTH_DOWNS),
            new Region("angle", NEUTRAL, "The Angle", "Between Hoarwell and Loudwater",
                    THE_ANGLE),
            new Region("trollshaws", NEUTRAL, "The Trollshaws", "The Trolls' Wood",
                    TROLLSHAWS),
            new Region("high_moor", NEUTRAL, "The High Moor", "At the feet of the Misty Mountains",
                    HIGH_MOOR, HIGH_MOOR_VALE, HIGH_MOOR_HILLS),
            new Region("eregion", GOOD, "Eregion", "Hollin, Land of Holly",
                    EREGION, EREGION_FOREST, EREGION_GLADE),
            new Region("minhiriath", NEUTRAL, "Minhiriath", "Between the Rivers",
                    MINHIRIATH, MINHIRIATH_WHEAT_FIELD),
            new Region("enedwaith", NEUTRAL, "Enedwaith", "The Middle Region",
                    ENEDWAITH, ENEDWAITH_FIELD, ENEDWAITH_WHEAT_FIELD),
            new Region("dunland", EVIL, "Dunland", "Land of the Dunlendings",
                    DUNLAND, DUNLAND_FOOTHILLS, DUNLAND_HILLS, NORTHERN_DUNLAND_GLADE),
            new Region("lindon", GOOD, "Lindon", "Land of the Grey Havens",
                    LINDON, LINDON_FOREST, LINDON_HIDDEN_BLOSSOM, LINDON_MEADOW, LINDON_SHORES, LINDON_SHORES_CLIFFS),
            new Region("blue_mountains", GOOD, "The Blue Mountains", "Ered Luin",
                    BLUE_MOUNTAINS, BLUE_MOUNTAINS_FOOTHILLS, BLUE_MOUNTAINS_BASE, BLUE_MOUNTAINS_HIGH_LANDS,
                    BLUE_MOUNTAINS_PEAKS, BLUE_MOUNTAINS_WOODS),
            new Region("western_isles", GOOD, "The Western Isles", "Remnants of Beleriand",
                    BELERIAND_ISLAND),
            new Region("forodwaith", NEUTRAL, "Forodwaith", "The Northern Waste",
                    FORODWAITH, NORTHERN_WASTELANDS),
            new Region("forochel", NEUTRAL, "Forochel", "Land of the Snowmen",
                    SOUTHERN_FOROCHEL),

            // MISTY MOUNTAINS & VALES OF ANDUIN
            new Region("misty_mountains", NEUTRAL, "The Misty Mountains", "Hithaeglir",
                    MISTY_MOUNTAINS, MISTY_MOUNTAINS_BASE, MISTY_MOUNTAINS_PEAKS),
            new Region("caradhras", NEUTRAL, "Caradhras", "Redhorn the Cruel",
                    CARADHRAS, CARADHRAS_BASE, CARADHRAS_PEAKS),
            new Region("celebdil", NEUTRAL, "Celebdil", "The Silvertine",
                    CELEBDIL, CELEBDIL_BASE, CELEBDIL_PEAKS),
            new Region("fanuidhol", NEUTRAL, "Fanuidhol", "Cloudyhead",
                    FANUIDHOL, FANUIDHOL_BASE, FANUIDHOL_PEAKS),
            new Region("gundabad", EVIL, "Gundabad", "Where Durin awoke",
                    MOUNT_GUNDABAD, MOUNT_GUNDABAD_BASE, MOUNT_GUNDABAD_PEAKS, GUNDABAD_PLAINS, GUNDABAD_WOODS),
            new Region("vales_of_anduin", GOOD, "Vales of Anduin", "Land of the Great River",
                    ANDUIN_VALES, ANDUIN_VALES_FOREST, DARK_ANDUIN_VALES),
            new Region("lothlorien", GOOD, "Lothlórien", "The Golden Wood",
                    LOTHLORIEN, LOTHLORIEN_GLADE, LOTHLORIEN_BLOSSOM, LORIEN_EDGE),
            new Region("fangorn_forest", GOOD, "Fangorn Forest", "The Entwood",
                    FANGORN, FANGORN_FOOTHILLS),

            // RHOVANION
            new Region("mirkwood", NEUTRAL, "Mirkwood", "Once Greenwood the Great",
                    MIRKWOOD, MIRKWOOD_EDGE, MIRKWOOD_FOOTHILLS, MIRKWOOD_SWAMP, MIRKWOOD_MARSHES,
                    NORTHERN_MIRKWOOD_MARSHES, NORTHERN_MIRKWOOD_SWAMP, DARK_MIRKWOOD, DARK_MIRKWOOD_EDGE, WEBBED_WOODS,
                    WEBBED_DARK_WOODS),
            new Region("mountains_of_mirkwood", NEUTRAL, "Mountains of Mirkwood", "Emyn Duir",
                    MIRKWOOD_MOUNTAINS, MIRKWOOD_MOUNTAINS_BASE, MIRKWOOD_MOUNTAINS_PEAKS),
            new Region("dol_guldur", EVIL, "Dol Guldur", "Hill of Sorcery",
                    DOL_GULDUR, DOL_GULDUR_HILL),
            new Region("woodland_realm", GOOD, "The Woodland Realm", "Realm of the Elvenking",
                    WOODLAND_REALM, WOODLAND_FOOTHILLS, WOODLAND_GLADE, WOODLAND_HILLS, AUTUMN_WOODLAND),
            new Region("east_bight", GOOD, "The East Bight", "Clearing of the Northmen",
                    EAST_BIGHT),
            new Region("long_lake", GOOD, "The Long Lake", "Waters of Esgaroth",
                    LONG_LAKE, LONG_LAKE_SHORES),
            new Region("long_marshes", NEUTRAL, "The Long Marshes", "Fens of the Forest River",
                    LONG_MARSHES),
            new Region("dale", GOOD, "Dale", "Realm of the Bardings",
                    DALE, DALE_CITY, DALE_FOREST, DALE_MEADOW, DALE_RIVERSIDE),
            new Region("lonely_mountain", GOOD, "The Lonely Mountain", "Erebor",
                    LONELY_MOUNTAIN, LONELY_MOUNTAIN_FOOTHILLS, LONELY_MOUNTAIN_BASE, LONELY_MOUNTAIN_PEAKS,
                    LONELY_MOUNTAIN_TAIGA),
            new Region("desolation_of_the_dragon", NEUTRAL, "Desolation of the Dragon", "Burned by Smaug",
                    DESOLATED_LANDS),
            new Region("iron_hills", GOOD, "The Iron Hills", "Home of the Longbeards",
                    IRON_HILLS, IRON_HILLS_PLAINS, IRON_FOOTHILLS, IRON_HILLS_BASE, IRON_HILLS_PEAKS),
            new Region("grey_mountains", NEUTRAL, "The Grey Mountains", "Ered Mithrin",
                    GREY_MOUNTAINS, GREY_MOUNTAINS_BASE, GREY_MOUNTAINS_PEAKS, GREY_PLAINS, GREY_FOREST, GREY_ASHEN_WOODS),
            new Region("withered_heath", EVIL, "The Withered Heath", "Breeding-ground of dragons",
                    WITHERED_HEATH),
            new Region("rhovanion", NEUTRAL, "Rhovanion", "Wilderland",
                    EASTERN_RHOVANION, EASTERN_RHOVANION_FOREST, NORTHERN_RHOVANION_FOREST, NORTHERN_RHOVANION_HILLS,
                    SOUTHEAST_RHOVANION, SOUTHEAST_RHOVANION_FIELD),
            new Region("brown_lands", EVIL, "The Brown Lands", "Lost gardens of the Entwives",
                    BROWN_LANDS),
            new Region("dorwinion", NEUTRAL, "Dorwinion", "Land of Vineyards",
                    DORWINION, DORWINION_HILLS, DORWINION_LAVENDER_FIELD),
            new Region("rhun", EVIL, "Rhûn", "The East",
                    RHUN, RHUN_FIELD, RHUN_FOREST, RHUN_HIDDEN_BLOSSOM),
            new Region("sea_of_rhun", EVIL, "Sea of Rhûn", "The Inland Sea",
                    SEA_OF_RHUN),

            // ROHAN & ISENGARD
            new Region("rohan", GOOD, "Rohan", "The Riddermark",
                    ROHAN, ROHAN_FIELD, ROHAN_FOREST),
            new Region("wold", GOOD, "The Wold", "Uplands of the Riddermark",
                    THE_WOLD, THE_WOLD_WHEAT_FIELD),
            new Region("isengard", EVIL, "Isengard", "The Iron Fortress",
                    ISENGARD, ISENGARD_HILL),
            new Region("nan_curunir", EVIL, "Nan Curunír", "The Wizard's Vale",
                    NAN_CURUNIR),
            new Region("white_mountains", NEUTRAL, "The White Mountains", "Ered Nimrais",
                    WHITE_MOUNTAINS, WHITE_MOUNTAINS_BASE, WHITE_MOUNTAINS_PEAKS),
            new Region("druwaith_iaur", NEUTRAL, "Drúwaith Iaur", "The Old Púkel-land",
                    DRUWAITH_IAUR),

            // GONDOR
            new Region("gondor", GOOD, "Gondor", "The South-kingdom",
                    GONDOR, GONDOR_FOREST, GONDOR_HILL),
            new Region("anorien", GOOD, "Anórien", "Sunlending",
                    ANORIEN, ANORIEN_RIVERSIDE, ANORIEN_FOOTHILLS),
            new Region("pelennor_fields", GOOD, "The Pelennor Fields", "Townlands of Minas Tirith",
                    PELENNOR_FIELDS, PELENNOR_WHEAT_FIELD),
            new Region("osgiliath", GOOD, "Osgiliath", "Citadel of the Stars",
                    OSGILIATH),
            new Region("ithilien", GOOD, "Ithilien", "Land of the Moon",
                    ITHILIEN, ITHILIEN_GLADE, ITHILIEN_WASTES, ITHILIEN_WASTES_GLADE),
            new Region("lossarnach", GOOD, "Lossarnach", "Flowery Arnach",
                    LOSSARNACH, LOSSARNACH_CHERRY_BLOSSOM, LOSSARNACH_VALLEY, LOSSARNACH_VALLEY_RED,
                    LOSSARNACH_VALLEY_ORANGE, LOSSARNACH_VALLEY_YELLOW, LOSSARNACH_VALLEY_GREEN),
            new Region("lebennin", GOOD, "Lebennin", "Land of Five Streams",
                    LEBENNIN, LEBENNIN_HILLS, LEBENNIN_SHORES),
            new Region("belfalas", GOOD, "Belfalas", "Land of the Prince",
                    BELFALAS, BELFALAS_FOREST, BELFALAS_HILLS, BELFALAS_BEACH),
            new Region("lamedon", GOOD, "Lamedon", "Beneath the White Mountains",
                    LAMEDON, LAMEDON_HILLS),
            new Region("blackroot_vale", GOOD, "Blackroot Vale", "Vale of the Morthond",
                    BLACKROOT_VALE, BLACKROOT_FOREST),
            new Region("ethir_anduin", GOOD, "Ethir Anduin", "Mouths of the Great River",
                    ETHIR_ANDUIN, ETHIR_ANDUIN_RIVER_DELTA),
            new Region("tolfalas", GOOD, "Tolfalas", "Isle of the Bay of Belfalas",
                    TOLFALAS),
            new Region("harondor", NEUTRAL, "Harondor", "South Gondor",
                    HARONDOR),

            // BORDERS OF MORDOR
            new Region("emyn_muil", NEUTRAL, "Emyn Muil", "The Drear Hills",
                    EMYN_MUIL, EMYN_MUIL_CLIFFS, EMYN_MUIL_PEAKS, EMYN_MUIL_POND),
            new Region("sarn_gebir", NEUTRAL, "Sarn Gebir", "Rapids of the Great River",
                    SARN_GEBIR_SHORES, SARN_GEBIR_WILDLANDS),
            new Region("nen_hithoel", NEUTRAL, "Nen Hithoel", "The Mist-cool Water",
                    NEN_HITHOEL, NEN_HITHOEL_RAPIDS, NEN_HITHOEL_SHORES, NEN_HITHOEL_FOREST),
            new Region("nindalf", NEUTRAL, "Nindalf", "The Wetwang",
                    NINDALF),
            new Region("dead_marshes", EVIL, "The Dead Marshes", "Mere of Dead Faces",
                    DEAD_MARSHES, DEAD_MARSHES_WATER),
            new Region("dagorlad", EVIL, "Dagorlad", "The Battle Plain",
                    DAGORLAD),

            // MORDOR
            new Region("mordor", EVIL, "Mordor", "The Land of Shadow",
                    MORDOR, MORDOR_ASHEN_FOREST, MORDOR_HILL, MORDOR_WASTES, TOROGWAITH),
            new Region("gorgoroth", EVIL, "Gorgoroth", "Valley of Terror",
                    GORGOROTH, GORGOROTH_ASHEN_WOODS, GORGOROTH_DELTA),
            new Region("mount_doom", EVIL, "Mount Doom", "Orodruin",
                    MOUNT_DOOM, MOUNT_DOOM_PIT),
            new Region("udun", EVIL, "Udûn", "The Dark Pit",
                    UDUN),
            new Region("morgul_vale", EVIL, "Morgul Vale", "Imlad Morgul",
                    MORGUL_VALE, MORGUL_FOREST),
            new Region("ephel_duath", EVIL, "Ephel Dúath", "Mountains of Shadow",
                    EPHEL_DUATH, EPHEL_DUATH_BASE, EPHEL_DUATH_PEAKS),
            new Region("ered_lithui", EVIL, "Ered Lithui", "The Ash Mountains",
                    ERED_LITHUI, ERED_LITHUI_BASE, ERED_LITHUI_PEAKS),
            new Region("nurn", EVIL, "Núrn", "Slave-fields of Mordor",
                    NURN, NURN_FOREST, NURN_HILL, NURN_EDGE, NURN_EDGE_WOODS, EASTERN_NURN),
            new Region("sea_of_nurnen", EVIL, "Sea of Núrnen", "The Sad Water",
                    NURN_SEA),

            // THE SOUTH
            new Region("harad", EVIL, "Harad", "The Sunlands",
                    HARAD, HARAD_DESERT, HARAD_WOODS),
            new Region("umbar", EVIL, "Umbar", "Haven of the Corsairs",
                    UMBAR, UMBAR_WOODS, CORSAIR_COASTS)
    );

    // Throws if two regions list the same biome
    private static final Map<RegistryKey<Biome>, Region> BY_BIOME = ALL.stream()
            .flatMap(region -> region.biomes.stream().map(biome -> Map.entry(biome, region)))
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));

    @SafeVarargs
    private Region(String id, DispositionType disposition, String englishName, String englishSubtitle, RegistryKey<Biome>... biomes) {
        this(id, disposition, englishName, englishSubtitle, List.of(biomes));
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

    public TagKey<Biome> tag() {
        return TagKey.of(RegistryKeys.BIOME, MiddleEarth.id("region/" + id));
    }
}
