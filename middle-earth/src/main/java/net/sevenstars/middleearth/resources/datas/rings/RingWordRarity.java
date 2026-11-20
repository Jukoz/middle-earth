package net.sevenstars.middleearth.resources.datas.rings;

import com.mojang.serialization.Codec;
import net.minecraft.text.TextColor;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.MiddleEarth;

/**
 * How rare an inscription word is on found scrolls. Each word of a rarity weighs {@code scrollWeight} when a scroll's
 * word is picked (common 55%, uncommon 30%, rare 12%, mythic 3% with today's words).
 */
public enum RingWordRarity implements StringIdentifiable {
    COMMON("common", 0xB8B8B8, 16),
    UNCOMMON("uncommon", 0x7FBF6A, 12),
    RARE("rare", 0x5C9BD6, 8),
    MYTHIC("mythic", 0xB86BD6, 3);

    public static final Codec<RingWordRarity> CODEC = StringIdentifiable.createCodec(RingWordRarity::values);

    private final String name;
    private final TextColor color;
    private final int scrollWeight;

    RingWordRarity(String name, int color, int scrollWeight) {
        this.name = name;
        this.color = TextColor.fromRgb(color);
        this.scrollWeight = scrollWeight;
    }

    public TextColor color() {
        return color;
    }

    public int scrollWeight() {
        return scrollWeight;
    }

    public RingScrollTier scrollTier() {
        return RingScrollTier.values()[ordinal()];
    }

    public String translationKey() {
        return "ring_word_rarity." + MiddleEarth.MOD_ID + "." + name;
    }

    @Override
    public String asString() {
        return name;
    }
}
