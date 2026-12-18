package net.sevenstars.middleearth.features.titles.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.text.Text;
import net.minecraft.text.TextCodecs;
import net.sevenstars.api.network.contexts.ClientPacketContext;
import net.sevenstars.api.network.packets.ServerToClientPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.titles.TitleDivider;
import net.sevenstars.middleearth.features.titles.TitleMessagesClient;
import net.sevenstars.middleearth.features.titles.TitleTheme;

public class TitleMessagePacket extends ServerToClientPacket<TitleMessagePacket> {
    public static final Id<TitleMessagePacket> ID = new Id<>(MiddleEarth.id("title_message"));
    public static final PacketCodec<RegistryByteBuf, TitleMessagePacket> CODEC = PacketCodec.tuple(
            TextCodecs.REGISTRY_PACKET_CODEC, p -> p.title,
            TextCodecs.REGISTRY_PACKET_CODEC, p -> p.subtitle,
            TitleDivider.PACKET_CODEC, p -> p.divider,
            TitleTheme.PACKET_CODEC, p -> p.theme,
            TitleMessagePacket::new
    );

    private final Text title;
    private final Text subtitle;
    private final TitleDivider divider;
    private final TitleTheme theme;

    public TitleMessagePacket(Text title, Text subtitle, TitleDivider divider, TitleTheme theme) {
        this.title = title;
        this.subtitle = subtitle;
        this.divider = divider;
        this.theme = theme;
    }

    @Override
    public Id<TitleMessagePacket> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, TitleMessagePacket> streamCodec() {
        return CODEC;
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void process(ClientPacketContext context) {
        TitleMessagesClient.show(title, subtitle, divider, theme);
    }
}
