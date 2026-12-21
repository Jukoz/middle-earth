package net.sevenstars.middleearth.features.world.economy;

import net.sevenstars.middleearth.config.GameplayConfigME;

import java.util.ArrayList;
import java.util.List;

/** Coin amounts are kept as copper and split into the fewest coins; the server config sets how many make the next coin up. */
public record Coins(long gold, long silver, long copper) {
    public static int copperPerSilver() {
        return GameplayConfigME.COPPER_PER_SILVER;
    }

    public static int copperPerGold() {
        return GameplayConfigME.COPPER_PER_SILVER * GameplayConfigME.SILVER_PER_GOLD;
    }

    public static Coins split(long copper) {
        long sign = copper < 0 ? -1 : 1;
        long left = Math.abs(copper), silver = copperPerSilver(), gold = copperPerGold();
        return new Coins(sign * (left / gold), sign * (left % gold / silver), sign * (left % silver));
    }

    public static long of(long gold, long silver, long copper) {
        return gold * copperPerGold() + silver * copperPerSilver() + copper;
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
