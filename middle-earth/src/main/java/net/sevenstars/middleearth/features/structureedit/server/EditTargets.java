package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.EditTarget;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class EditTargets {
    public static @Nullable EditTarget at(ServerWorld world, ServerPlayerEntity player, BlockPos pos) {
        return at(StructureEditSession.ofIn(world, player.getUuid()), BuildSections.near(world, pos), pos);
    }

    // The smallest box that holds the block, a section before a piece of the same size
    static @Nullable EditTarget at(@Nullable StructureEditSession session, List<BuildSections.Section> sections, BlockPos pos) {
        StructureEditSession.Piece piece = session == null ? null : session.pieceContaining(pos);
        BuildSections.Section section = BuildSections.at(sections, pos);
        return piece == null || section != null && section.volume() <= piece.volume() ? section : piece;
    }
}
