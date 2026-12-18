package net.sevenstars.middleearth.features.titles;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.Identifier;
import net.minecraft.util.function.ValueLists;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;

public enum TitleDivider {
    CLASSIC(0, "hud/title_divider"),
    STAR(1, "hud/title_divider_star"),
    DARK_STAR(2, "hud/title_divider_dark_star"),
    DARK_CLASSIC(3, "hud/title_divider_dark_classic");

    public static final PacketCodec<ByteBuf, TitleDivider> PACKET_CODEC = PacketCodecs.indexed(
            ValueLists.createIndexToValueFunction(divider -> divider.id, values(), CLASSIC),
            divider -> divider.id);

    private final int id;
    final Identifier texture;

    TitleDivider(int id, String texture) {
        this.id = id;
        this.texture = MiddleEarth.id(texture);
    }

    // Evil gets the dark divider, good and neutral the bright one
    public static TitleDivider classic(DispositionType disposition) {
        return disposition == DispositionType.EVIL ? DARK_CLASSIC : CLASSIC;
    }

    public static TitleDivider star(DispositionType disposition) {
        return disposition == DispositionType.EVIL ? DARK_STAR : STAR;
    }
}
