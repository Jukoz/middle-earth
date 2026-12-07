package net.sevenstars.middleearth.network.packets.client2server;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AnvilGrip;

/** Right-click held (or let go) on an anvil with tongs in the off hand: start or end the grip. */
public class PacketAnvilGrip extends ClientToServerPacket<PacketAnvilGrip> {
    public static final Id<PacketAnvilGrip> ID = new Id<>(MiddleEarth.id("anvil_grip"));
    public static final PacketCodec<RegistryByteBuf, PacketAnvilGrip> CODEC = PacketCodec.tuple(
        BlockPos.PACKET_CODEC, p -> p.pos, PacketCodecs.BOOLEAN, p -> p.grip, PacketAnvilGrip::new);
    private final BlockPos pos;
    private final boolean grip;

    public PacketAnvilGrip(BlockPos pos, boolean grip) {
        this.pos = pos;
        this.grip = grip;
    }

    @Override
    public Id<PacketAnvilGrip> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketAnvilGrip> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        context.player().getEntityWorld().getServer().execute(() -> {
            if (grip) AnvilGrip.start(context.player(), pos);
            else AnvilGrip.end(context.player());
        });
    }
}
