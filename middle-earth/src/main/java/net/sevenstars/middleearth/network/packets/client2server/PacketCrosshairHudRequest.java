package net.sevenstars.middleearth.network.packets.client2server;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.wheel.CrosshairHuds;
import net.sevenstars.middleearth.wheel.WheelTarget;

/** The client looks at a target: the server answers with that target's crosshair hud, or an empty one. */
public class PacketCrosshairHudRequest extends ClientToServerPacket<PacketCrosshairHudRequest> {
    public static final Id<PacketCrosshairHudRequest> ID = new Id<>(MiddleEarth.id("crosshair_hud_request"));
    public static final PacketCodec<RegistryByteBuf, PacketCrosshairHudRequest> CODEC = PacketCodec.tuple(
        WheelTarget.PACKET_CODEC, p -> p.target, PacketCrosshairHudRequest::new);
    private final WheelTarget target;

    public PacketCrosshairHudRequest(WheelTarget target) {
        this.target = target;
    }

    @Override
    public Id<PacketCrosshairHudRequest> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketCrosshairHudRequest> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        context.player().getEntityWorld().getServer().execute(() -> CrosshairHuds.request(context.player(), target));
    }
}
