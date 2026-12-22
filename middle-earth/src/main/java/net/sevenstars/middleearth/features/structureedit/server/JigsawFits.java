package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.JigsawBlock;
import net.minecraft.block.entity.JigsawBlockEntity;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.structure.pool.StructurePools;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.net.PacketJigsawFits;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

// A plug asking for a pool piece fits plugs of its target name, rotated to meet it
public class JigsawFits {
    // In chunks. Search radius for a plug in no structure being edited
    private static final int NEAR_CHUNKS = 4;

    // Without a piece the plug is in a section or in no build
    private record Plug(BlockPos pos, @Nullable Identifier piece, RegistryKey<StructurePool> pool, Identifier name, Identifier target, Direction facing) {
        boolean asks() {
            return !pool.equals(StructurePools.EMPTY);
        }
    }

    public static List<BlockPos> of(ServerWorld world, ServerPlayerEntity player, BlockPos pos) {
        StructureEditSession edited = StructureEditSession.ofIn(world, player.getUuid());
        List<BuildSections.Section> sections = BuildSections.near(world, pos);
        Plug clicked = plugAt(world, pos, edited, sections);
        if(clicked == null)
            return List.of();
        Registry<StructurePool> pools = world.getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL);
        List<BlockPos> fits = new ArrayList<>();
        for(Plug other : plugs(world, pos, edited, sections)) {
            if(other.pos().equals(pos) || !meets(clicked.facing(), other.facing()))
                continue;
            if((joins(pools, clicked, other) || joins(pools, other, clicked)) && fits.size() < PacketJigsawFits.MAXIMUM_FITS)
                fits.add(other.pos());
        }
        return fits;
    }

    private static boolean joins(Registry<StructurePool> pools, Plug asking, Plug joined) {
        if(!asking.asks() || joined.name().equals(JigsawBlockEntity.DEFAULT_NAME) || !joined.name().equals(asking.target()))
            return false;
        // A section is in no pool until it is saved
        if(asking.piece() == null || joined.piece() == null)
            return true;
        StructurePool pool = pools.get(asking.pool());
        return pool != null && (StructureAssembly.offers(pool, joined.piece()) || StructureAssembly.offers(pool.getFallback().value(), joined.piece()));
    }

    // Up meets down. Sideways plugs meet in any direction, since the piece can be rotated
    private static boolean meets(Direction facing, Direction other) {
        return facing.getAxis().isVertical() ? other == facing.getOpposite() : other.getAxis().isHorizontal();
    }

    private static @Nullable Plug plugAt(ServerWorld world, BlockPos pos, @Nullable StructureEditSession edited, List<BuildSections.Section> sections) {
        BlockState state = world.getBlockState(pos);
        if(!state.isOf(Blocks.JIGSAW) || !(world.getBlockEntity(pos) instanceof JigsawBlockEntity jigsaw))
            return null;
        Identifier piece = EditTargets.at(edited, sections, pos) instanceof StructureEditSession.Piece in ? in.template() : null;
        return new Plug(pos.toImmutable(), piece, jigsaw.getPool(), jigsaw.getName(), jigsaw.getTarget(), state.get(JigsawBlock.ORIENTATION).getFacing());
    }

    private static List<Plug> plugs(ServerWorld world, BlockPos around, @Nullable StructureEditSession edited, List<BuildSections.Section> sections) {
        boolean inSession = edited != null && edited.pieceContaining(around) != null;
        Set<ChunkPos> chunks = new HashSet<>();
        if(inSession) {
            for(StructureEditSession.Piece piece : edited.getPieces())
                piece.box().streamChunkPos().forEach(chunks::add);
        } else {
            ChunkPos.stream(new ChunkPos(around), NEAR_CHUNKS).forEach(chunks::add);
        }
        List<Plug> plugs = new ArrayList<>();
        for(ChunkPos chunk : chunks) {
            for(JigsawBlockEntity jigsaw : BuildSections.blockEntities(world, chunk, JigsawBlockEntity.class)) {
                if(inSession && edited.pieceContaining(jigsaw.getPos()) == null)
                    continue;
                Plug plug = plugAt(world, jigsaw.getPos(), edited, sections);
                if(plug != null)
                    plugs.add(plug);
            }
        }
        return plugs;
    }
}
