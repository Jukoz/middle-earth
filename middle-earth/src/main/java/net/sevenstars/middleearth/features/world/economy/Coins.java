package net.sevenstars.middleearth.features.world.economy;

import java.util.ArrayList;
import java.util.List;

/** Coin amounts are kept as copper and split into the fewest coins: 12 copper make a silver, 20 silver a gold. */
public record Coins(long gold, long silver, long copper) {
    public static final int COPPER_PER_SILVER = 12;
    public static final int SILVER_PER_GOLD = 20;
    public static final int COPPER_PER_GOLD = COPPER_PER_SILVER * SILVER_PER_GOLD;

    public static Coins split(long copper) {
        long sign = copper < 0 ? -1 : 1;
        long left = Math.abs(copper);
        return new Coins(sign * (left / COPPER_PER_GOLD), sign * (left % COPPER_PER_GOLD / COPPER_PER_SILVER), sign * (left % COPPER_PER_SILVER));
    }

    public static long of(long gold, long silver, long copper) {
        return gold * COPPER_PER_GOLD + silver * COPPER_PER_SILVER + copper;
    }

    public static String format(long copper) {
        Coins coins = split(copper);
        List<String> parts = new ArrayList<>();
        if (coins.gold != 0)
            parts.add(coins.gold + " gold");
        if (coins.silver != 0)
            parts.add(Math.abs(coins.silver) + " silver");
        if (coins.copper != 0 || parts.isEmpty())
            parts.add(Math.abs(coins.copper) + " copper");
        String text = String.join(", ", parts);
        return copper < 0 && coins.gold == 0 ? "-" + text : text;
    }
}
