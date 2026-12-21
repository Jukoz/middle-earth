package net.sevenstars.middleearth.gui.rings;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.util.math.BlockPos;

/** Where an open tome's scroll screen reads its tome: a player inventory slot, or a tome set down at {@code pos} (slot -1). */
public record RingLoreTomeSource(int slot, BlockPos pos) {
    public static final PacketCodec<ByteBuf, RingLoreTomeSource> PACKET_CODEC = PacketCodec.tuple(
            PacketCodecs.VAR_INT, RingLoreTomeSource::slot, BlockPos.PACKET_CODEC, RingLoreTomeSource::pos, RingLoreTomeSource::new);

    public static RingLoreTomeSource ofSlot(int slot) {
        return new RingLoreTomeSource(slot, BlockPos.ORIGIN);
    }

    public static RingLoreTomeSource ofBlock(BlockPos pos) {
        return new RingLoreTomeSource(-1, pos.toImmutable());
    }

    public boolean placed() {
        return slot < 0;
    }
}
