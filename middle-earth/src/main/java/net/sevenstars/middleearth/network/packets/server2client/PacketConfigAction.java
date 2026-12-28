package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ClientConfigME;
import net.sevenstars.middleearth.config.ServerConfigME;

public class PacketConfigAction implements CustomPayload {
    public static final Id<PacketConfigAction> ID = new Id<>(MiddleEarth.id("packet_config_action"));
    public static final PacketCodec<RegistryByteBuf, PacketConfigAction> CODEC = PacketCodec.tuple(
            PacketCodecs.BOOLEAN, p -> p.reset,
            PacketConfigAction::new
    );

    private final boolean reset;

    public PacketConfigAction(boolean reset) {
        this.reset = reset;
    }

    @Override
    public Id<PacketConfigAction> getId() {
        return ID;
    }

    @Environment(EnvType.CLIENT)
    public void process(ClientPlayNetworking.Context context) {
        if (reset) {
            ClientConfigME.reset();
        } else {
            context.player().sendMessage(ServerConfigME.getReloadResult("CLIENT", ClientConfigME.reload()), false);
        }
    }
}
