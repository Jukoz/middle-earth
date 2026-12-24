package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * The lands grapes are grown in, which name the wine made from them ("Lebennin White Wine"). Every biome belongs to one
 * region; Gondor's fiefs are regions of their own under Gondor, so grapes from several fiefs make a Gondorian wine.
 * Water and cave biomes have no land of their own and take the region of the nearest land around them.
 */
public final class GrapeRegions {
    private static final Map<String, String> REGION = new HashMap<>();
    private static final Map<String, String> PARENT = new HashMap<>();

    private GrapeRegions() {}

    private static void region(String region, String... biomes) {
        for (String b : biomes) REGION.put(b, region);
    }

    private static void fief(String fief, String... biomes) {
        PARENT.put(fief, "gondor");
        region(fief, biomes);
    }

    static {
        region("lindon", "lindon", "lindon_forest", "lindon_hidden_blossom", "lindon_meadow", "lindon_shores", "lindon_shores_cliffs", "northern_shingle");
        region("ered_luin", "blue_mountains", "blue_mountains_base", "blue_mountains_foothills", "blue_mountains_high_lands", "blue_mountains_peaks", "blue_mountains_woods");
        region("shire", "shire", "shire_edge", "shire_forest", "shire_hills", "shire_woods", "the_white_downs");
        region("arthedain", "old_arthedain", "old_arthedain_forest", "old_arthedain_meadow", "old_arthedain_foothill", "north_downs", "hills_of_evendim", "lake_evendim");
        region("cardolan", "old_cardolan", "old_cardolan_forest", "old_cardolan_hill", "barrow_downs", "the_old_forest");
        region("minhiriath", "minhiriath", "minhiriath_wheat_field");
        region("rhudaur", "old_rhudaur", "old_rhudaur_forest", "old_rhudaur_hill", "trollshaws", "the_angle", "high_moor", "high_moor_hills", "high_moor_vale");
        region("angmar", "old_angmar", "old_angmar_forest", "old_angmar_cold_hill", "old_angmar_frozen_hill");
        region("forodwaith", "forodwaith", "southern_forochel", "tundra", "frozen_ocean", "frozen_pond");
        region("eregion", "eregion", "eregion_forest", "eregion_glade");
        region("enedwaith", "enedwaith", "enedwaith_field", "enedwaith_wheat_field");
        region("dunland", "dunland", "dunland_foothills", "dunland_hills", "northern_dunland_glade");
        region("druwaith_iaur", "druwaith_iaur");
        region("isengard", "isengard", "isengard_hill", "nan_curunir");
        region("fangorn", "fangorn", "fangorn_foothills");
        region("rohan", "rohan", "rohan_forest", "rohan_field", "the_wold", "the_wold_wheat_field");
        region("gondor", "gondor", "gondor_forest", "gondor_hill", "pelennor_fields", "pelennor_wheat_field", "osgiliath");
        fief("anorien", "anorien", "anorien_riverside", "anorien_foothills");
        fief("ithilien", "ithilien", "ithilien_glade", "ithilien_wastes", "ithilien_wastes_glade");
        fief("lebennin", "lebennin", "lebennin_hills", "lebennin_shores", "ethir_anduin", "ethir_anduin_river_delta");
        fief("lossarnach", "lossarnach", "lossarnach_cherry_blossom", "lossarnach_valley", "lossarnach_valley_red", "lossarnach_valley_orange",
            "lossarnach_valley_yellow", "lossarnach_valley_green");
        fief("belfalas", "belfalas", "belfalas_forest", "belfalas_hills", "belfalas_beach");
        fief("lamedon", "lamedon", "lamedon_hills");
        fief("morthond", "blackroot_vale", "blackroot_forest");
        fief("anfalas", "western_shores");
        fief("tolfalas", "tolfalas");
        fief("ered_nimrais", "white_mountains", "white_mountains_base", "white_mountains_peaks");
        region("harondor", "harondor");
        region("harad", "harad", "harad_desert", "harad_great_dunes", "harad_stone_badlands", "harad_oasis", "harad_woods", "oasis", "mangrove_pond", "torogwaith");
        region("umbar", "umbar", "umbar_woods", "corsair_coasts");
        region("khand", "khand", "khand_scrub", "khand_uplands", "khand_salt_flats", "khand_groves");
        region("mordor", "mordor", "mordor_hill", "mordor_wastes", "mordor_ashen_forest", "gorgoroth", "gorgoroth_ashen_woods", "gorgoroth_delta", "udun",
            "mount_doom", "mount_doom_pit", "ephel_duath", "ephel_duath_base", "ephel_duath_peaks", "ered_lithui", "ered_lithui_base", "ered_lithui_peaks",
            "morgul_vale", "morgul_forest", "morgul_river");
        region("nurn", "nurn", "nurn_forest", "nurn_hill", "nurn_edge", "nurn_edge_woods", "nurn_river", "nurn_sea", "eastern_nurn");
        region("brown_lands", "brown_lands", "desolated_lands", "dagorlad", "dead_marshes", "dead_marshes_water", "nindalf", "waste_pond");
        region("emyn_muil", "emyn_muil", "emyn_muil_cliffs", "emyn_muil_peaks", "emyn_muil_pond", "nen_hithoel", "nen_hithoel_rapids", "nen_hithoel_shores",
            "nen_hithoel_forest", "sarn_gebir_shores", "sarn_gebir_wildlands");
        region("anduin_vales", "anduin_vales", "anduin_vales_forest", "dark_anduin_vales", "great_river", "long_marshes");
        region("lorien", "lothlorien", "lothlorien_glade", "lothlorien_blossom", "lorien_edge");
        region("misty_mountains", "misty_mountains", "misty_mountains_base", "misty_mountains_peaks", "caradhras", "caradhras_base", "caradhras_peaks",
            "celebdil", "celebdil_base", "celebdil_peaks", "fanuidhol", "fanuidhol_base", "fanuidhol_peaks");
        region("gundabad", "gundabad_plains", "gundabad_woods", "mount_gundabad", "mount_gundabad_base", "mount_gundabad_peaks");
        region("mirkwood", "mirkwood", "mirkwood_edge", "mirkwood_foothills", "mirkwood_mountains", "mirkwood_mountains_base", "mirkwood_mountains_peaks",
            "mirkwood_swamp", "mirkwood_marshes", "mirkwood_river", "northern_mirkwood_marshes", "northern_mirkwood_swamp", "dark_mirkwood",
            "dark_mirkwood_edge", "webbed_woods", "webbed_dark_woods");
        region("woodland_realm", "woodland_realm", "woodland_foothills", "woodland_glade", "woodland_hills", "autumn_woodland");
        region("dol_guldur", "dol_guldur", "dol_guldur_hill");
        region("dale", "dale", "dale_forest", "dale_meadow", "dale_city", "dale_riverside", "long_lake", "long_lake_shores");
        region("erebor", "lonely_mountain", "lonely_mountain_foothills", "lonely_mountain_base", "lonely_mountain_peaks", "lonely_mountain_taiga");
        region("grey_mountains", "grey_mountains", "grey_mountains_base", "grey_mountains_peaks", "grey_plains", "grey_forest", "grey_ashen_woods",
            "withered_heath", "northern_wastelands");
        region("iron_hills", "iron_hills", "iron_hills_base", "iron_hills_peaks", "iron_foothills", "iron_hills_frontier");
        region("rhovanion", "eastern_rhovanion", "eastern_rhovanion_forest", "northern_rhovanion_forest", "northern_rhovanion_hills", "southeast_rhovanion",
            "southeast_rhovanion_field", "east_bight");
        region("rhun", "rhun", "rhun_field", "sea_of_rhun");
        region("rhudel", "rhun_forest", "rhun_hidden_blossom");
        region("dorwinion", "dorwinion", "dorwinion_hills", "dorwinion_lavender_field");
        region("tol_fuin", "tol_fuin_highlands", "taur_nu_fuin", "beleriand_island");
        region("tol_morwen", "tol_morwen");
        region("himling", "himling_slopes", "himling_crown");
    }

    /** The region of the land at {@code pos}: its own biome's, or for water and caves the nearest land biome's around it. */
    public static @Nullable String at(World world, BlockPos pos) {
        String own = of(world.getBiome(pos));
        if (own != null) return own;
        // rings outward on the surface, so a cave or a riverbank finds the land it lies in
        for (int r = 8; r <= 96; r += 8) {
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                int x = pos.getX() + (int) Math.round(Math.cos(a) * r), z = pos.getZ() + (int) Math.round(Math.sin(a) * r);
                int y = world.getTopY(Heightmap.Type.WORLD_SURFACE, x, z);
                String found = of(world.getBiome(new BlockPos(x, y, z)));
                if (found != null) return found;
            }
        }
        return null;
    }

    private static @Nullable String of(RegistryEntry<Biome> biome) {
        return biome.getKey().map(RegistryKey::getValue).filter(id -> id.getNamespace().equals(MiddleEarth.MOD_ID))
            .map(id -> REGION.get(id.getPath())).orElse(null);
    }

    /** The one region all of {@code regions} share: the same region, or Gondor for any mix of Gondor and its fiefs; else null. */
    public static @Nullable String common(Collection<String> regions) {
        if (regions.isEmpty() || regions.contains(null)) return null;
        if (regions.stream().distinct().count() == 1) return regions.iterator().next();
        return regions.stream().allMatch(r -> r.equals("gondor") || "gondor".equals(PARENT.get(r))) ? "gondor" : null;
    }

    /** The region's name as it stands before a wine ("Gondorian", "Lebennin"). */
    public static Text name(String region) {
        return Text.translatable("region." + MiddleEarth.MOD_ID + "." + region);
    }
}
