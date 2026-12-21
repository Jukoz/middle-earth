package net.sevenstars.middleearth.item.items.gems;

import net.sevenstars.middleearth.MiddleEarth;

/**
 * The 9 cuts in 3 tiers (raw and vanilla gems are tier 0). Each tier plays at the level of an old tier (1, 3, 5), which
 * sets its faceting difficulty, charges, inscription discount and polarity: a set ring gem shifts polarity 5 per level,
 * toward Hallowed, Corrupted or neither depending on the cut (a T3 Hexagon +25, a T1 Pentagon -5).
 */
public enum GemCut {
    SPHERE("sphere", 1, 0),
    PENTAGON("pentagon", 1, -1),
    RADIANT("radiant", 1, 1),
    OCTAGON("octagon", 2, 0),
    PEAR("pear", 2, -1),
    EMERALD("emerald", 2, 1),
    MARQUIS("marquis", 3, -1),
    HEXAGON("hexagon", 3, 1),
    ASSCHER("asscher", 3, 0);

    private static final int[] CHARGES_BY_LEVEL = {4, 8, 16, 32, 64};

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

    /** The old 5-tier level this tier plays at: 1, 3 or 5. */
    public int level() {
        return tier * 2 - 1;
    }

    public int polarity() {
        return direction * 5 * level();
    }

    public int charges() {
        return CHARGES_BY_LEVEL[level() - 1];
    }

    public String translationKey() {
        return "gem_cut." + MiddleEarth.MOD_ID + "." + name;
    }
}
