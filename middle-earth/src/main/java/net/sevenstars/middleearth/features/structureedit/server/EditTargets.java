package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.EditTarget;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.Stream;

public class EditTargets {
    public static @Nullable EditTarget at(ServerWorld world, ServerPlayerEntity player, BlockPos pos) {
        StructureEditSession session = StructureEditSession.ofIn(world, player.getUuid());
        List<StructureEditSession.Piece> pieces = session == null ? List.of() : session.getPieces();
        return EditTarget.at(Stream.<EditTarget>concat(BuildSections.near(world, pos).stream(), pieces.stream()), pos);
    }
}
