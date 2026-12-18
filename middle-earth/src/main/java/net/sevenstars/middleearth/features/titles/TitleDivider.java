package net.sevenstars.middleearth.features.titles;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;
import net.minecraft.util.function.ValueLists;
import net.sevenstars.middleearth.MiddleEarth;

public enum TitleDivider {
    CLASSIC(0, "hud/title_divider", "hud/title_divider_dark_classic"),
    STAR(1, "hud/title_divider_star", "hud/title_divider_dark_star");

    public static final PacketCodec<ByteBuf, TitleDivider> PACKET_CODEC = PacketCodecs.indexed(
            ValueLists.createIndexToValueFunction(divider -> divider.id, values(), CLASSIC),
            divider -> divider.id);

    private final int id;
    private final Identifier light, dark;

    TitleDivider(int id, String light, String dark) {
        this.id = id;
        this.light = MiddleEarth.id(light);
        this.dark = MiddleEarth.id(dark);
    }

    Identifier texture(TitleTheme theme) {
        return theme == TitleTheme.DARK ? dark : light;
    }
}
