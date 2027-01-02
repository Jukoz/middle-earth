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

public record Region(String id, DispositionType disposition, List<RegistryKey<Biome>> biomes) {
    public static final List<Region> ALL = List.of(
            // ERIADOR
            new Region("shire", GOOD, SHIRE, SHIRE_EDGE, SHIRE_FOREST, SHIRE_HILLS, SHIRE_WOODS),
            new Region("white_downs", GOOD, THE_WHITE_DOWNS),
            new Region("old_forest", NEUTRAL, THE_OLD_FOREST),
            new Region("barrow_downs", NEUTRAL, BARROW_DOWNS),
            new Region("arthedain", GOOD, OLD_ARTHEDAIN, OLD_ARTHEDAIN_FOREST, OLD_ARTHEDAIN_MEADOW, OLD_ARTHEDAIN_FOOTHILL),
            new Region("cardolan", GOOD, OLD_CARDOLAN, OLD_CARDOLAN_FOREST, OLD_CARDOLAN_HILL),
            new Region("rhudaur", NEUTRAL, OLD_RHUDAUR, OLD_RHUDAUR_FOREST, OLD_RHUDAUR_HILL),
            new Region("angmar", EVIL, OLD_ANGMAR, OLD_ANGMAR_FOREST, OLD_ANGMAR_COLD_HILL, OLD_ANGMAR_FROZEN_HILL),
            new Region("hills_of_evendim", GOOD, HILLS_OF_EVENDIM),
            new Region("north_downs", GOOD, NORTH_DOWNS),
            new Region("angle", NEUTRAL, THE_ANGLE),
            new Region("trollshaws", NEUTRAL, TROLLSHAWS),
            new Region("high_moor", NEUTRAL, HIGH_MOOR, HIGH_MOOR_VALE, HIGH_MOOR_HILLS),
            new Region("eregion", GOOD, EREGION, EREGION_FOREST, EREGION_GLADE),
            new Region("minhiriath", NEUTRAL, MINHIRIATH, MINHIRIATH_WHEAT_FIELD),
            new Region("enedwaith", NEUTRAL, ENEDWAITH, ENEDWAITH_FIELD, ENEDWAITH_WHEAT_FIELD),
            new Region("dunland", EVIL, DUNLAND, DUNLAND_FOOTHILLS, DUNLAND_HILLS, NORTHERN_DUNLAND_GLADE),
            new Region("lindon", GOOD,
                    LINDON, LINDON_FOREST, LINDON_HIDDEN_BLOSSOM, LINDON_MEADOW, LINDON_SHORES, LINDON_SHORES_CLIFFS),
            new Region("blue_mountains", GOOD,
                    BLUE_MOUNTAINS, BLUE_MOUNTAINS_FOOTHILLS, BLUE_MOUNTAINS_BASE, BLUE_MOUNTAINS_HIGH_LANDS,
                    BLUE_MOUNTAINS_PEAKS, BLUE_MOUNTAINS_WOODS),
            new Region("western_isles", GOOD, BELERIAND_ISLAND),
            new Region("forodwaith", NEUTRAL, FORODWAITH, NORTHERN_WASTELANDS),
            new Region("forochel", NEUTRAL, SOUTHERN_FOROCHEL),

            // MISTY MOUNTAINS & VALES OF ANDUIN
            new Region("misty_mountains", NEUTRAL, MISTY_MOUNTAINS, MISTY_MOUNTAINS_BASE, MISTY_MOUNTAINS_PEAKS),
            new Region("caradhras", NEUTRAL, CARADHRAS, CARADHRAS_BASE, CARADHRAS_PEAKS),
            new Region("celebdil", NEUTRAL, CELEBDIL, CELEBDIL_BASE, CELEBDIL_PEAKS),
            new Region("fanuidhol", NEUTRAL, FANUIDHOL, FANUIDHOL_BASE, FANUIDHOL_PEAKS),
            new Region("gundabad", EVIL,
                    MOUNT_GUNDABAD, MOUNT_GUNDABAD_BASE, MOUNT_GUNDABAD_PEAKS, GUNDABAD_PLAINS, GUNDABAD_WOODS),
            new Region("vales_of_anduin", GOOD, ANDUIN_VALES, ANDUIN_VALES_FOREST, DARK_ANDUIN_VALES),
            new Region("lothlorien", GOOD, LOTHLORIEN, LOTHLORIEN_GLADE, LOTHLORIEN_BLOSSOM, LORIEN_EDGE),
            new Region("fangorn_forest", GOOD, FANGORN, FANGORN_FOOTHILLS),

            // RHOVANION
            new Region("mirkwood", NEUTRAL, MIRKWOOD, MIRKWOOD_EDGE, MIRKWOOD_FOOTHILLS, MIRKWOOD_MARSHES,
                    NORTHERN_MIRKWOOD_MARSHES, NORTHERN_MIRKWOOD_SWAMP, DARK_MIRKWOOD, DARK_MIRKWOOD_EDGE, WEBBED_WOODS,
                    WEBBED_DARK_WOODS),
            new Region("mountains_of_mirkwood", NEUTRAL, MIRKWOOD_MOUNTAINS, MIRKWOOD_MOUNTAINS_BASE, MIRKWOOD_MOUNTAINS_PEAKS),
            new Region("dol_guldur", EVIL, DOL_GULDUR, DOL_GULDUR_HILL),
            new Region("woodland_realm", GOOD,
                    WOODLAND_REALM, WOODLAND_FOOTHILLS, WOODLAND_GLADE, WOODLAND_HILLS, AUTUMN_WOODLAND),
            new Region("east_bight", GOOD, EAST_BIGHT),
            new Region("long_lake", GOOD, LONG_LAKE, LONG_LAKE_SHORES),
            new Region("long_marshes", NEUTRAL, LONG_MARSHES),
            new Region("dale", GOOD, DALE, DALE_CITY, DALE_FOREST, DALE_MEADOW, DALE_RIVERSIDE),
            new Region("lonely_mountain", GOOD,
                    LONELY_MOUNTAIN, LONELY_MOUNTAIN_FOOTHILLS, LONELY_MOUNTAIN_BASE, LONELY_MOUNTAIN_PEAKS,
                    LONELY_MOUNTAIN_TAIGA),
            new Region("desolation_of_the_dragon", NEUTRAL, DESOLATED_LANDS),
            new Region("iron_hills", GOOD, IRON_HILLS, IRON_HILLS_PLAINS, IRON_FOOTHILLS, IRON_HILLS_BASE, IRON_HILLS_PEAKS),
            new Region("grey_mountains", NEUTRAL,
                    GREY_MOUNTAINS, GREY_MOUNTAINS_BASE, GREY_MOUNTAINS_PEAKS, GREY_PLAINS, GREY_FOREST, GREY_ASHEN_WOODS),
            new Region("withered_heath", EVIL, WITHERED_HEATH),
            new Region("rhovanion", NEUTRAL,
                    EASTERN_RHOVANION, EASTERN_RHOVANION_FOREST, SOUTHEAST_RHOVANION, SOUTHEAST_RHOVANION_FIELD),
            new Region("brown_lands", EVIL, BROWN_LANDS),
            new Region("dorwinion", NEUTRAL, DORWINION, DORWINION_HILLS, DORWINION_LAVENDER_FIELD),
            new Region("rhun", EVIL, RHUN, RHUN_FIELD, RHUN_FOREST, RHUN_HIDDEN_BLOSSOM),
            new Region("sea_of_rhun", EVIL, SEA_OF_RHUN),

            // ROHAN & ISENGARD
            new Region("rohan", GOOD, ROHAN, ROHAN_FIELD, ROHAN_FOREST),
            new Region("wold", GOOD, THE_WOLD, THE_WOLD_WHEAT_FIELD),
            new Region("isengard", EVIL, ISENGARD, ISENGARD_HILL),
            new Region("nan_curunir", EVIL, NAN_CURUNIR),
            new Region("white_mountains", NEUTRAL, WHITE_MOUNTAINS, WHITE_MOUNTAINS_BASE, WHITE_MOUNTAINS_PEAKS),
            new Region("druwaith_iaur", NEUTRAL, DRUWAITH_IAUR),

            // GONDOR
            new Region("gondor", GOOD, GONDOR),
            new Region("anorien", GOOD, ANORIEN, ANORIEN_RIVERSIDE, ANORIEN_FOOTHILLS),
            new Region("pelennor_fields", GOOD, PELENNOR_FIELDS, PELENNOR_WHEAT_FIELD),
            new Region("osgiliath", GOOD, OSGILIATH),
            new Region("ithilien", GOOD, ITHILIEN, ITHILIEN_GLADE, ITHILIEN_WASTES, ITHILIEN_WASTES_GLADE),
            new Region("lossarnach", GOOD, LOSSARNACH, LOSSARNACH_CHERRY_BLOSSOM, LOSSARNACH_VALLEY, LOSSARNACH_VALLEY_RED,
                    LOSSARNACH_VALLEY_ORANGE, LOSSARNACH_VALLEY_YELLOW, LOSSARNACH_VALLEY_GREEN),
            new Region("lebennin", GOOD, LEBENNIN, LEBENNIN_HILLS, LEBENNIN_SHORES),
            new Region("belfalas", GOOD, BELFALAS, BELFALAS_FOREST, BELFALAS_HILLS, BELFALAS_BEACH),
            new Region("lamedon", GOOD, LAMEDON, LAMEDON_HILLS),
            new Region("blackroot_vale", GOOD, BLACKROOT_VALE, BLACKROOT_FOREST),
            new Region("ethir_anduin", GOOD, ETHIR_ANDUIN, ETHIR_ANDUIN_RIVER_DELTA),
            new Region("tolfalas", GOOD, TOLFALAS),
            new Region("harondor", NEUTRAL, HARONDOR),

            // BORDERS OF MORDOR
            new Region("emyn_muil", NEUTRAL, EMYN_MUIL, EMYN_MUIL_CLIFFS, EMYN_MUIL_PEAKS, EMYN_MUIL_POND),
            new Region("sarn_gebir", NEUTRAL, SARN_GEBIR_SHORES, SARN_GEBIR_WILDLANDS),
            new Region("nen_hithoel", NEUTRAL, NEN_HITHOEL, NEN_HITHOEL_RAPIDS, NEN_HITHOEL_SHORES, NEN_HITHOEL_FOREST),
            new Region("nindalf", NEUTRAL, NINDALF),
            new Region("dead_marshes", EVIL, DEAD_MARSHES, DEAD_MARSHES_WATER),
            new Region("dagorlad", EVIL, DAGORLAD),

            // MORDOR
            new Region("mordor", EVIL, MORDOR, MORDOR_WASTES, TOROGWAITH),
            new Region("gorgoroth", EVIL, GORGOROTH, GORGOROTH_ASHEN_WOODS, GORGOROTH_DELTA),
            new Region("mount_doom", EVIL, MOUNT_DOOM, MOUNT_DOOM_PIT),
            new Region("udun", EVIL, UDUN),
            new Region("morgul_vale", EVIL, MORGUL_VALE, MORGUL_FOREST),
            new Region("ephel_duath", EVIL, EPHEL_DUATH, EPHEL_DUATH_BASE, EPHEL_DUATH_PEAKS),
            new Region("ered_lithui", EVIL, ERED_LITHUI, ERED_LITHUI_BASE, ERED_LITHUI_PEAKS),
            new Region("nurn", EVIL, NURN, NURN_FOREST, NURN_HILL, NURN_EDGE, NURN_EDGE_WOODS, EASTERN_NURN),
            new Region("sea_of_nurnen", EVIL, NURN_SEA),

            // THE SOUTH
            new Region("harad", EVIL, HARAD, HARAD_DESERT, HARAD_WOODS),
            new Region("umbar", EVIL, UMBAR, UMBAR_WOODS, CORSAIR_COASTS)
    );

    // Throws if two regions list the same biome
    private static final Map<RegistryKey<Biome>, Region> BY_BIOME = ALL.stream()
            .flatMap(region -> region.biomes.stream().map(biome -> Map.entry(biome, region)))
            .collect(Collectors.toUnmodifiableMap(Map.Entry::getKey, Map.Entry::getValue));

    @SafeVarargs
    private Region(String id, DispositionType disposition, RegistryKey<Biome>... biomes) {
        this(id, disposition, List.of(biomes));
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
