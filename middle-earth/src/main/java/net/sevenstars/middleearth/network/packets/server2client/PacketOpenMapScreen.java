package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.gui.map.MapScreen;

public record PacketOpenMapScreen(boolean canTeleport) implements CustomPayload {
    public static final Id<PacketOpenMapScreen> ID = new Id<>(MiddleEarth.id("packet_open_map_screen"));
    public static final PacketCodec<RegistryByteBuf, PacketOpenMapScreen> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, PacketOpenMapScreen::canTeleport,
            PacketOpenMapScreen::new
    );

    @Override
    public Id<PacketOpenMapScreen> getId() {
        return ID;
    }

    @Environment(EnvType.CLIENT)
    public void process(ClientPlayNetworking.Context context) {
        if(context.client().currentScreen == null)
            context.client().setScreen(new MapScreen(context.player(), canTeleport));
    }
}
