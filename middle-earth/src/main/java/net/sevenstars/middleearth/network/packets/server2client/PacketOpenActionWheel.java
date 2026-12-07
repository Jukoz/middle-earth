package net.sevenstars.middleearth.network.packets.server2client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.sevenstars.api.network.contexts.ClientPacketContext;
import net.sevenstars.api.network.packets.ServerToClientPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.wheel.ActionWheelScreen;
import net.sevenstars.middleearth.wheel.WheelNode;
import net.sevenstars.middleearth.wheel.WheelTarget;

/** A resolved wheel for the client to show. */
public class PacketOpenActionWheel extends ServerToClientPacket<PacketOpenActionWheel> {
    public static final Id<PacketOpenActionWheel> ID = new Id<>(MiddleEarth.id("open_action_wheel"));
    public static final PacketCodec<RegistryByteBuf, PacketOpenActionWheel> CODEC = PacketCodec.tuple(
        WheelTarget.PACKET_CODEC, p -> p.target,
        WheelNode.PACKET_CODEC, p -> p.root,
        PacketOpenActionWheel::new);
    private final WheelTarget target;
    private final WheelNode root;

    public PacketOpenActionWheel(WheelTarget target, WheelNode root) {
        this.target = target;
        this.root = root;
    }

    @Override
    public Id<PacketOpenActionWheel> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketOpenActionWheel> streamCodec() {
        return CODEC;
    }

    @Override
    @Environment(EnvType.CLIENT)
    public void process(ClientPacketContext context) {
        ActionWheelScreen.open(target, root);
    }
}
