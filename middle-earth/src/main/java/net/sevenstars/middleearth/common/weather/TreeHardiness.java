package net.sevenstars.middleearth.common.weather;

import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;

import java.util.Map;

// Each tree's real cold limit as the coldest month's mean (°C) below which it doesn't grow wild, read from its log.
// Boreal trees (larch, spruce, fir, birch, aspen) go to the tree line; oaks and maples to cold-temperate winters;
// beech, chestnut and holly need milder ones; olive, fig and almond near-frostless; citrus, palms and spices none.
// Trees with no entry (mallorn, deadwood, mushrooms) are left to their biomes.
public final class TreeHardiness {
    private static final Map<String, Float> LIMITS = Map.ofEntries(
            Map.entry("larch", -40f), Map.entry("white_spruce", -40f), Map.entry("spruce", -35f), Map.entry("fir", -35f),
            Map.entry("birch", -35f), Map.entry("aspen", -35f), Map.entry("pine", -25f), Map.entry("delduwath_pine", -25f),
            Map.entry("thon_veleg", -20f), Map.entry("rowan", -22f), Map.entry("willow", -20f), Map.entry("poplar", -15f),
            Map.entry("oak", -14f), Map.entry("mirkwood", -12f), Map.entry("dark_oak", -10f), Map.entry("pale_oak", -10f),
            Map.entry("black_pine", -12f), Map.entry("ash", -12f), Map.entry("maple", -12f), Map.entry("silver_maple", -10f),
            Map.entry("linden", -12f), Map.entry("apple", -12f), Map.entry("plum", -12f), Map.entry("pear", -10f),
            Map.entry("cherry", -8f), Map.entry("apricot", -8f), Map.entry("beech", -6f), Map.entry("mulberry", -6f),
            Map.entry("walnut", -4f), Map.entry("chestnut", -2f), Map.entry("holly", 0f), Map.entry("white_lebethron", 0f),
            Map.entry("black_lebethron", 0f), Map.entry("almond", 2f), Map.entry("fig", 3f), Map.entry("pomegranate", 3f),
            Map.entry("olive", 4f), Map.entry("lemon", 9f), Map.entry("palm", 10f), Map.entry("white_palm", 10f),
            Map.entry("acacia", 12f), Map.entry("mangrove", 16f), Map.entry("jungle", 18f), Map.entry("cinnamon", 18f),
            Map.entry("clove", 18f), Map.entry("nutmeg", 18f));

    private TreeHardiness() {}

    /** NaN when the log isn't a known species */
    public static float limit(BlockState log) {
        String p = Registries.BLOCK.getId(log.getBlock()).getPath();
        if (p.startsWith("stripped_")) p = p.substring(9);
        if (p.endsWith("_log")) p = p.substring(0, p.length() - 4);
        else if (p.endsWith("_wood")) p = p.substring(0, p.length() - 5);
        Float f = LIMITS.get(p);
        return f == null ? Float.NaN : f;
    }

    public static boolean survives(BlockState log, double x, double y, double z) {
        float l = limit(log);
        return Float.isNaN(l) || Climate.coldestMonth(x, y, z) >= l;
    }
}
