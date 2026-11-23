package net.sevenstars.middleearth.wheel;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

/** What a wheel is opened on: a block (with the face looked at), an entity, or nothing (the held item's wheel). */
public record WheelTarget(Kind kind, BlockPos pos, Direction side, int entityId) {
    public enum Kind { BLOCK, ENTITY, HELD }

    public static final PacketCodec<RegistryByteBuf, WheelTarget> PACKET_CODEC = PacketCodec.of(WheelTarget::write, WheelTarget::read);

    public static WheelTarget block(BlockPos pos, Direction side) {
        return new WheelTarget(Kind.BLOCK, pos.toImmutable(), side, -1);
    }

    public static WheelTarget entity(int id) {
        return new WheelTarget(Kind.ENTITY, BlockPos.ORIGIN, Direction.UP, id);
    }

    public static WheelTarget held() {
        return new WheelTarget(Kind.HELD, BlockPos.ORIGIN, Direction.UP, -1);
    }

    public boolean isBlock() {
        return kind == Kind.BLOCK;
    }

    public boolean isEntity() {
        return kind == Kind.ENTITY;
    }

    private void write(RegistryByteBuf buf) {
        buf.writeEnumConstant(kind);
        buf.writeBlockPos(pos);
        buf.writeEnumConstant(side);
        buf.writeVarInt(entityId);
    }

    private static WheelTarget read(RegistryByteBuf buf) {
        return new WheelTarget(buf.readEnumConstant(Kind.class), buf.readBlockPos(), buf.readEnumConstant(Direction.class), buf.readVarInt());
    }
}
