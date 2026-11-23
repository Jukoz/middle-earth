package net.sevenstars.middleearth.network.packets.client2server;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.WheelTarget;

/** The wheel key went down while looking at a target: the server answers with that target's wheel, if it has one. */
public class PacketActionWheelRequest extends ClientToServerPacket<PacketActionWheelRequest> {
    public static final Id<PacketActionWheelRequest> ID = new Id<>(MiddleEarth.id("action_wheel_request"));
    public static final PacketCodec<RegistryByteBuf, PacketActionWheelRequest> CODEC = PacketCodec.tuple(
        WheelTarget.PACKET_CODEC, p -> p.target, PacketActionWheelRequest::new);
    private final WheelTarget target;

    public PacketActionWheelRequest(WheelTarget target) {
        this.target = target;
    }

    @Override
    public Id<PacketActionWheelRequest> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketActionWheelRequest> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        context.player().getEntityWorld().getServer().execute(() -> {
            if (ActionWheels.allowRequest(context.player(), false)) {
                ActionWheels.open(context.player(), target, true);
            }
        });
    }
}
