package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.gui.map.MapScreenController;

public class PacketOpenMapScreen implements CustomPayload {
    public static final Id<PacketOpenMapScreen> ID = new Id<>(MiddleEarth.id("packet_open_map_screen"));
    public static final PacketCodec<RegistryByteBuf, PacketOpenMapScreen> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, p -> p.canTeleport,
            PacketOpenMapScreen::new
    );
    private final boolean canTeleport;

    public PacketOpenMapScreen(boolean canTeleport) {
        this.canTeleport = canTeleport;
    }
    @Override
    public Id<PacketOpenMapScreen> getId() {
        return ID;
    }

    @Environment(EnvType.CLIENT)
    public void process(ClientPlayNetworking.Context context) {
        new MapScreenController(context.player()).open(canTeleport);
    }
}
