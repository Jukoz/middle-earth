package net.sevenstars.middleearth.features.titles;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.minecraft.util.function.ValueLists;

public record TitleMessage(Text title, Text subtitle, TitleDivider divider, TitleTheme theme) {
    public static final PacketCodec<RegistryByteBuf, TitleMessage> PACKET_CODEC = PacketCodec.tuple(
            TextCodecs.REGISTRY_PACKET_CODEC, TitleMessage::title,
            TextCodecs.REGISTRY_PACKET_CODEC, TitleMessage::subtitle,
            enumCodec(TitleDivider.values()), TitleMessage::divider,
            enumCodec(TitleTheme.values()), TitleMessage::theme,
            TitleMessage::new
    );

    private static <E extends Enum<E>> PacketCodec<ByteBuf, E> enumCodec(E[] values) {
        return PacketCodecs.indexed(ValueLists.createIndexToValueFunction(Enum::ordinal, values, values[0]), Enum::ordinal);
    }
}
