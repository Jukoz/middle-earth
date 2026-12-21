package net.sevenstars.middleearth.resources.datas.rings;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.util.Formatting;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.function.ValueLists;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.function.IntFunction;
import java.util.function.ToIntFunction;

/**
 * Inscription scroll tiers: a scroll's tier is its word's rarity (common tattered, uncommon scribed, rare sealed,
 * mythic ancient). The tier sets the sprite and tie style; the word's own colour tints the tie.
 */
public enum RingScrollTier implements StringIdentifiable {
    TATTERED("tattered", Formatting.GRAY, 0x724731),
    SCRIBED("scribed", Formatting.WHITE, 0xED3030),
    SEALED("sealed", Formatting.AQUA, 0x724731),
    ANCIENT("ancient", Formatting.LIGHT_PURPLE, 0xD6A840);

    public static final Codec<RingScrollTier> CODEC = StringIdentifiable.createCodec(RingScrollTier::values);
    private static final IntFunction<RingScrollTier> BY_ID = ValueLists.createIndexToValueFunction((ToIntFunction<RingScrollTier>) Enum::ordinal, values(),
            ValueLists.OutOfBoundsHandling.CLAMP);
    public static final PacketCodec<ByteBuf, RingScrollTier> PACKET_CODEC = PacketCodec.of(
            (tier, buf) -> buf.writeByte(tier.ordinal()), buf -> BY_ID.apply(buf.readByte()));

    private final String name;
    private final Formatting color;
    private final int tieColor;

    RingScrollTier(String name, Formatting color, int tieColor) {
        this.name = name;
        this.color = color;
        this.tieColor = tieColor;
    }

    public RingWordRarity rarity() {
        return RingWordRarity.values()[ordinal()];
    }

    public Formatting color() {
        return color;
    }

    /** The tie's colour while the scroll is still unread. */
    public int tieColor() {
        return tieColor;
    }

    public String translationKey() {
        return "ring_scroll_tier." + MiddleEarth.MOD_ID + "." + name;
    }

    @Override
    public String asString() {
        return name;
    }
}
