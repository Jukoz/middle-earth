package net.sevenstars.middleearth.features.titles;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;
import net.minecraft.util.function.ValueLists;
import net.sevenstars.middleearth.MiddleEarth;

public enum TitleDivider {
    CLASSIC("hud/title_divider", "hud/title_divider_dark_classic"),
    LOOP("hud/title_divider_loop", "hud/title_divider_dark_loop");

    public static final PacketCodec<ByteBuf, TitleDivider> PACKET_CODEC = PacketCodecs.indexed(
            ValueLists.createIndexToValueFunction(TitleDivider::ordinal, values(), ValueLists.OutOfBoundsHandling.ZERO), TitleDivider::ordinal);

    private final Identifier light, dark;

    TitleDivider(String light, String dark) {
        this.light = MiddleEarth.id(light);
        this.dark = MiddleEarth.id(dark);
    }

    Identifier texture(TitleTheme theme) {
        return theme == TitleTheme.DARK ? dark : light;
    }
}
