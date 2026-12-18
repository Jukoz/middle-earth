package net.sevenstars.middleearth.features.titles;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.function.ValueLists;
import net.minecraft.util.math.ColorHelper;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;

// Colours the text and border, and picks the gold or steel divider
public enum TitleTheme {
    LIGHT(0, 0xFFF2D9A0, 0xFFEFE6D2),
    DARK(1, 0xFF91ACCA, 0xFFC3D0DF);

    public static final PacketCodec<ByteBuf, TitleTheme> PACKET_CODEC = PacketCodecs.indexed(
            ValueLists.createIndexToValueFunction(theme -> theme.id, values(), LIGHT),
            theme -> theme.id);

    private final int id;
    final int titleColor, subtitleColor, border;

    TitleTheme(int id, int titleColor, int subtitleColor) {
        this.id = id;
        this.titleColor = titleColor;
        this.subtitleColor = subtitleColor;
        this.border = ColorHelper.withAlpha(0xD8, ColorHelper.scaleRgb(titleColor, 0.3f));
    }

    // Evil is dark, good and neutral are light
    public static TitleTheme of(DispositionType disposition) {
        return disposition == DispositionType.EVIL ? DARK : LIGHT;
    }
}
