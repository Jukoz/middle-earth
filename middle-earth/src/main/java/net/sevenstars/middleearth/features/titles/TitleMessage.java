package net.sevenstars.middleearth.features.titles;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;

public record TitleMessage(Text title, Text subtitle, TitleDivider divider, TitleTheme theme) {
    public static final PacketCodec<RegistryByteBuf, TitleMessage> PACKET_CODEC = PacketCodec.tuple(
            TextCodecs.REGISTRY_PACKET_CODEC, TitleMessage::title,
            TextCodecs.REGISTRY_PACKET_CODEC, TitleMessage::subtitle,
            TitleDivider.PACKET_CODEC, TitleMessage::divider,
            TitleTheme.PACKET_CODEC, TitleMessage::theme,
            TitleMessage::new
    );
}
