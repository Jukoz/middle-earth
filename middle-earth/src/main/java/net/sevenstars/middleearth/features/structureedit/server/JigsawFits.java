package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.block.JigsawBlock;
import net.minecraft.block.entity.JigsawBlockEntity;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePools;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.net.PacketJigsawFits;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

// A plug asking for a pool piece fits plugs of its target name, rotated to meet it
public class JigsawFits {
    // In chunks, around the clicked plug. The pieces of the open session are searched as well, however far
    private static final int NEAR_CHUNKS = 4;

    public static List<BlockPos> of(ServerWorld world, ServerPlayerEntity player, BlockPos pos) {
        if(!(world.getBlockEntity(pos) instanceof JigsawBlockEntity clicked))
            return List.of();
        Set<ChunkPos> chunks = new LinkedHashSet<>(ChunkPos.stream(new ChunkPos(pos), NEAR_CHUNKS).toList());
        StructureEditSession edited = StructureEditSession.ofIn(world, player.getUuid());
        if(edited != null)
            edited.getPieces().forEach(piece -> piece.box().streamChunkPos().forEach(chunks::add));
        Direction facing = JigsawBlock.getFacing(clicked.getCachedState());
        return chunks.stream().flatMap(chunk -> BuildSections.blockEntities(world, chunk, JigsawBlockEntity.class).stream())
                .filter(other -> other != clicked && meets(facing, JigsawBlock.getFacing(other.getCachedState())))
                .filter(other -> joins(world, player, clicked, other) || joins(world, player, other, clicked))
                .map(JigsawBlockEntity::getPos).limit(PacketJigsawFits.MAXIMUM_FITS).toList();
    }

    private static boolean joins(ServerWorld world, ServerPlayerEntity player, JigsawBlockEntity asking, JigsawBlockEntity joined) {
        if(asking.getPool().equals(StructurePools.EMPTY) || joined.getName().equals(JigsawBlockEntity.DEFAULT_NAME) || !joined.getName().equals(asking.getTarget()))
            return false;
        // A section is in no pool until it is saved
        if(!(EditTargets.at(world, player, asking.getPos()) instanceof StructureEditSession.Piece)
                || !(EditTargets.at(world, player, joined.getPos()) instanceof StructureEditSession.Piece piece))
            return true;
        StructurePool pool = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL).get(asking.getPool());
        return pool != null && (StructureAssembly.offers(pool, piece.template()) || StructureAssembly.offers(pool.getFallback().value(), piece.template()));
    }

    // Up meets down. Sideways plugs meet in any direction, since the piece can be rotated
    static boolean meets(Direction facing, Direction other) {
        return facing.getAxis().isVertical() ? other == facing.getOpposite() : other.getAxis().isHorizontal();
    }
}
