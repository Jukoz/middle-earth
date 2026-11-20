package net.sevenstars.middleearth.item.items.gems;

import net.sevenstars.middleearth.MiddleEarth;

/**
 * The 16 cuts in 5 tiers; the tier sets inscription words and charges. A set ring gem shifts polarity 5 per tier,
 * toward Hallowed, Corrupted or neither depending on the cut (a T5 Brilliant +25, a T1 Oval -5).
 */
public enum GemCut {
    ROUND("round", 1, 1),
    SPHERE("sphere", 1, 0),
    OVAL("oval", 1, -1),
    HEXAGON("hexagon", 2, 1),
    OCTAGON("octagon", 2, 0),
    PENTAGON("pentagon", 2, 0),
    RHOMBUS("rhombus", 2, -1),
    PEAR("pear", 3, 1),
    TAPERED("tapered", 3, 0),
    POINTED_LOZENGE("pointed_lozenge", 3, -1),
    EMERALD("emerald", 4, 1),
    ASSCHER("asscher", 4, 0),
    MARQUIS("marquis", 4, -1),
    BRILLIANT("brilliant", 5, 1),
    RADIANT("radiant", 5, 0),
    BRIOLETTE("briolette", 5, -1);

    private static final int[] CHARGES_BY_TIER = {4, 8, 16, 32, 64};

    private final String name;
    private final int tier;
    /** +1 toward Hallowed, -1 toward Corrupted, 0 neither. */
    private final int direction;

    GemCut(String name, int tier, int direction) {
        this.name = name;
        this.tier = tier;
        this.direction = direction;
    }

    public String id() {
        return name;
    }

    public int tier() {
        return tier;
    }

    public int polarity() {
        return direction * 5 * tier;
    }

    public int charges() {
        return CHARGES_BY_TIER[tier - 1];
    }

    public String translationKey() {
        return "gem_cut." + MiddleEarth.MOD_ID + "." + name;
    }
}
