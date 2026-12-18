package net.sevenstars.middleearth.features.titles.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.sevenstars.api.network.contexts.ClientPacketContext;
import net.sevenstars.api.network.packets.ServerToClientPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.titles.TitleMessage;
import net.sevenstars.middleearth.features.titles.TitleMessagesClient;

public class TitleMessagePacket extends ServerToClientPacket<TitleMessagePacket> {
    public static final Id<TitleMessagePacket> ID = new Id<>(MiddleEarth.id("title_message"));
    public static final PacketCodec<RegistryByteBuf, TitleMessagePacket> CODEC = TitleMessage.PACKET_CODEC.xmap(TitleMessagePacket::new, p -> p.message);

    private final TitleMessage message;

    public TitleMessagePacket(TitleMessage message) {
        this.message = message;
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
        TitleMessagesClient.show(message);
    }
}
