package net.sevenstars.middleearth.resources.datas.rings;

import net.minecraft.text.TextColor;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;

/** The nine polarity bands, from Hallowed (+100) to Corrupted (-100). */
public enum RingPolarity {
    HALLOWED("hallowed", 76, 100, 0xFFF4C2),
    EXALTED("exalted", 51, 75, 0xE6E9A6),
    STEADFAST("steadfast", 26, 50, 0xBFE3B4),
    FAIR("fair", 6, 25, 0xB4D7E3),
    NEUTRAL("neutral", -5, 5, 0xC8C8C8),
    WAYWARD("wayward", -25, -6, 0xB4A6C8),
    TAINTED("tainted", -50, -26, 0x9C7AB4),
    SHADOWED("shadowed", -75, -51, 0x8A4E8A),
    CORRUPTED("corrupted", -100, -76, 0xA0282C);

    public static final int MIN = -100;
    public static final int MAX = 100;

    private final String name;
    private final int min;
    private final int max;
    private final TextColor color;

    RingPolarity(String name, int min, int max, int color) {
        this.name = name;
        this.min = min;
        this.max = max;
        this.color = TextColor.fromRgb(color);
    }

    public static RingPolarity of(int polarity) {
        int value = MathHelper.clamp(polarity, MIN, MAX);
        for (RingPolarity band : values()) {
            if (value >= band.min && value <= band.max) {
                return band;
            }
        }
        return NEUTRAL;
    }

    public String id() {
        return name;
    }

    public int min() {
        return min;
    }

    public int max() {
        return max;
    }

    public TextColor color() {
        return color;
    }

    public String translationKey() {
        return "ring_polarity." + MiddleEarth.MOD_ID + "." + name;
    }
}
