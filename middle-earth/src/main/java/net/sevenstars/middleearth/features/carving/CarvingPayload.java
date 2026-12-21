package net.sevenstars.middleearth.features.carving;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.List;

/** The text typed into the carving screen; the server checks everything again before cutting it. */
public record CarvingPayload(BlockPos pos, Direction face, String script, List<String> lines, boolean ithildin, boolean large)
        implements CustomPayload {
    public static final Id<CarvingPayload> ID = new Id<>(MiddleEarth.id("stone_carving"));
    public static final PacketCodec<RegistryByteBuf, CarvingPayload> CODEC = PacketCodec.tuple(
        BlockPos.PACKET_CODEC, CarvingPayload::pos,
        Direction.PACKET_CODEC, CarvingPayload::face,
        PacketCodecs.string(32), CarvingPayload::script,
        PacketCodecs.string(StoneCarving.MAX_CHARS * 4).collect(PacketCodecs.toList(StoneCarving.MAX_LINES)), CarvingPayload::lines,
        PacketCodecs.BOOLEAN, CarvingPayload::ithildin,
        PacketCodecs.BOOLEAN, CarvingPayload::large,
        CarvingPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
