package net.sevenstars.middleearth.features.structureedit.net;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.structureedit.server.BuildSections;
import net.sevenstars.middleearth.features.structureedit.server.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.server.BuildSectionEditing;


public class PacketSectionEditRequest extends ClientToServerPacket<PacketSectionEditRequest> {
    public static final Id<PacketSectionEditRequest> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "section_edit_request"));

    public static final PacketCodec<RegistryByteBuf, PacketSectionEditRequest> CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, p -> p.pos,
            PacketCodecs.string(BuildSections.MAXIMUM_NAME_LENGTH), p -> p.name,
            PacketSectionEditRequest::new
    );

    private final BlockPos pos;
    private final String name;

    // An empty name takes the section away
    public PacketSectionEditRequest(BlockPos pos, String name) {
        this.pos = pos;
        this.name = name;
    }

    @Override
    public Id<PacketSectionEditRequest> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketSectionEditRequest> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        ServerPlayerEntity player = context.player();
        if(StructureEditing.mayEdit(player, pos))
            BuildSectionEditing.edit(player.getEntityWorld(), player, pos, name);
    }
}
