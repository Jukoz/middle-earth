package net.sevenstars.middleearth.network.packets.client2server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.structureManager.StructureManagerBlockEntity;

public class PacketStructureManagerRespawnEntities implements CustomPayload {
    public static final Id<PacketStructureManagerRespawnEntities> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "structure_manager_respawn_entities"));

    public static final PacketCodec<RegistryByteBuf, PacketStructureManagerRespawnEntities> CODEC = PacketCodec.tuple(
            BlockPos.PACKET_CODEC, p -> p.pos,
            PacketStructureManagerRespawnEntities::new
    );

    private final BlockPos pos;

    public PacketStructureManagerRespawnEntities(BlockPos pos) {
        this.pos = pos;
    }

    @Override
    public Id<PacketStructureManagerRespawnEntities> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        if(!context.player().isCreativeLevelTwoOp())
            return;
        if(context.player().getEntityWorld().getBlockEntity(pos) instanceof StructureManagerBlockEntity blockEntity){
            blockEntity.respawnAllEntities();
        }
    }
}
