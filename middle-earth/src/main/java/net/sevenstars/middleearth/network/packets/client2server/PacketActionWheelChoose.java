package net.sevenstars.middleearth.network.packets.client2server;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.WheelNode;
import net.sevenstars.middleearth.wheel.WheelTarget;

import java.util.List;

/** The player picked an option: the ids from the wheel's root down to it. The server re-checks before running it. */
public class PacketActionWheelChoose extends ClientToServerPacket<PacketActionWheelChoose> {
    public static final Id<PacketActionWheelChoose> ID = new Id<>(MiddleEarth.id("action_wheel_choose"));
    public static final PacketCodec<RegistryByteBuf, PacketActionWheelChoose> CODEC = PacketCodec.tuple(
        WheelTarget.PACKET_CODEC, p -> p.target,
        PacketCodecs.string(64).collect(PacketCodecs.toList(WheelNode.MAX_DEPTH)), p -> p.path,
        PacketActionWheelChoose::new);
    private final WheelTarget target;
    private final List<String> path;

    public PacketActionWheelChoose(WheelTarget target, List<String> path) {
        this.target = target;
        this.path = List.copyOf(path);
    }

    @Override
    public Id<PacketActionWheelChoose> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketActionWheelChoose> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        context.player().getEntityWorld().getServer().execute(() -> {
            if (ActionWheels.allowRequest(context.player(), true)) {
                ActionWheels.choose(context.player(), target, path);
            }
        });
    }
}
