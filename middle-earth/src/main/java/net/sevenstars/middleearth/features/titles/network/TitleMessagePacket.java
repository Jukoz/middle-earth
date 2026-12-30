package net.sevenstars.middleearth.features.titles.network;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.titles.TitleMessage;
import net.sevenstars.middleearth.features.titles.TitleMessagesClient;

public class TitleMessagePacket implements CustomPayload {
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

    @Environment(EnvType.CLIENT)
    public void process(ClientPlayNetworking.Context context) {
        TitleMessagesClient.show(message);
    }
}
