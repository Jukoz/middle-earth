package net.sevenstars.middleearth.network.packets.client2server;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeHold;

/** Right-click held (or let go) on a forge with tongs holding a piece: start or end holding it in the fire. */
public class PacketForgeHold extends ClientToServerPacket<PacketForgeHold> {
    public static final Id<PacketForgeHold> ID = new Id<>(MiddleEarth.id("forge_hold"));
    public static final PacketCodec<RegistryByteBuf, PacketForgeHold> CODEC = PacketCodec.tuple(
        BlockPos.PACKET_CODEC, p -> p.pos, PacketCodecs.BOOLEAN, p -> p.grip, PacketForgeHold::new);
    private final BlockPos pos;
    private final boolean grip;

    public PacketForgeHold(BlockPos pos, boolean grip) {
        this.pos = pos;
        this.grip = grip;
    }

    @Override
    public Id<PacketForgeHold> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketForgeHold> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        context.player().getEntityWorld().getServer().execute(() -> {
            if (grip) ForgeHold.start(context.player(), pos);
            else ForgeHold.end(context.player());
        });
    }
}
