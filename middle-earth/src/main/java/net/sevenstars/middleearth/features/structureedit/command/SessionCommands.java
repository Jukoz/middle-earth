package net.sevenstars.middleearth.features.structureedit.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.features.structureedit.BuildSections;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.server.EditClosing;
import net.sevenstars.middleearth.features.structureedit.server.EditSaving;
import net.sevenstars.middleearth.features.structureedit.server.EditTargets;
import net.sevenstars.middleearth.features.structureedit.server.ModSources;
import net.sevenstars.middleearth.features.structureedit.server.SessionStore;
import net.sevenstars.middleearth.features.structureedit.server.StructureEditSession;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static net.sevenstars.middleearth.features.structureedit.command.CommandStructureEdit.complain;
import static net.sevenstars.middleearth.features.structureedit.command.CommandStructureEdit.identifier;
import static net.sevenstars.middleearth.features.structureedit.command.CommandStructureEdit.say;

class SessionCommands {
    // Degrees from level
    private static final float LOOKING_UP = 45;

    // No seed rolls one and reports it, so the same pieces can be loaded again
    static int structure(CommandContext<ServerCommandSource> context, @Nullable Long seed) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        Identifier id = identifier(context, CommandStructureEdit.STRUCTURE);
        return structure(context, player, id, seed != null ? seed : player.getEntityWorld().getRandom().nextLong());
    }

    private static int structure(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, Identifier id, long seed) throws CommandSyntaxException {
        StructureEditSession session = StructureEditSession.loadStructure(player, id, seed);
        say(context, "Loaded %s from the seed %d: %d pieces, %d blocks apart. The world stands still until /structedit close. /structedit save writes the pieces that were changed. After closing, /structedit test %s %d shows it put together",
                id, seed, session.getPieces().size(), SessionStore.of(context.getSource().getServer()).gapOf(player.getUuid()), id, seed);
        return 1;
    }

    static int piece(CommandContext<ServerCommandSource> context, @Nullable BlockPos corner) throws CommandSyntaxException {
        Identifier id = identifier(context, CommandStructureEdit.TEMPLATE);
        StructureEditSession session = StructureEditSession.loadPiece(context.getSource().getPlayerOrThrow(), id, corner);
        say(context, "Loaded %s from %s. The world stands still until /structedit close. /structedit save writes it if it was changed", id, session.getPieces().getFirst().origin().toShortString());
        return 1;
    }

    // Loads an open structure again. A single piece has no gaps
    static int gap(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int blocks = IntegerArgumentType.getInteger(context, CommandStructureEdit.BLOCKS);
        SessionStore store = SessionStore.of(context.getSource().getServer());
        StructureEditSession session = store.get(player.getUuid());
        int before = store.gapOf(player.getUuid());
        store.setGap(context.getSource().getServer(), player.getUuid(), blocks);
        if(session == null || session.getSeed().isEmpty()) {
            say(context, "The pieces of the next structure will stand %d blocks apart", blocks);
            return 1;
        }
        try {
            return structure(context, player, session.getId(), session.getSeed().get());
        } catch(CommandSyntaxException e) {
            store.setGap(context.getSource().getServer(), player.getUuid(), before);
            throw e;
        }
    }

    static int expand(CommandContext<ServerCommandSource> context, @Nullable Direction named) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        ServerWorld world = player.getEntityWorld();
        if(EditTargets.at(world, player, player.getBlockPos()) instanceof BuildSections.Section section)
            throw StructureEditing.refuse(Text.literal("%s is a section, and the builder's tool sets the bounds of those".formatted(section.template())));
        StructureEditSession session = StructureEditSession.ofIn(world, player.getUuid());
        StructureEditSession.Piece piece = session == null ? null : session.pieceAt(player.getBlockPos());
        if(piece == null)
            throw StructureEditing.refuse(Text.literal("No pieces are open here to make bigger. /structedit structure <structure> or /structedit piece <template> loads some"));
        Direction side = named != null ? named : player.getPitch() < -LOOKING_UP ? Direction.UP : player.getPitch() > LOOKING_UP ? Direction.DOWN : player.getHorizontalFacing();
        int blocks = IntegerArgumentType.getInteger(context, CommandStructureEdit.BLOCKS);
        session.expand(world, piece, side, blocks);
        say(context, "Made %s %d blocks bigger to the %s. /structedit save writes it", piece.template(), blocks, side.asString());
        return 1;
    }

    static int save(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        return report(context, EditSaving.save(context.getSource().getPlayerOrThrow()));
    }

    static int saveSection(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        return report(context, EditSaving.saveSection(context.getSource().getPlayerOrThrow(), identifier(context, CommandStructureEdit.TEMPLATE)));
    }

    private static int report(CommandContext<ServerCommandSource> context, EditSaving.Result result) {
        for(EditSaving.Written written : result.written())
            say(context, "Saved %s to %s%s", written.template(), ModSources.shown(written.file()),
                    written.source() == null ? "" : ", and over the mod's " + ModSources.shown(written.source()) + ". Rerun datagen");
        if(result.written().isEmpty() && result.isComplete())
            say(context, "No piece was changed since it was loaded or saved");
        if(!result.pools().live().isEmpty() || !result.pools().written().isEmpty())
            PoolCommands.report(context, "What was saved", result.pools());

        for(Identifier conflict : result.conflicts())
            complain(context, "Several pieces of %s were changed in different ways. Make them alike, or change only one, and save again", conflict);
        if(!result.failed().isEmpty())
            complain(context, "Could not write %s, see the log", result.failed());
        result.uncopied().forEach((id, problem) -> complain(context, "Could not copy %s to the mod's sources: %s", id, problem));
        if(result.poolProblem() != null)
            complain(context, "The pools were not changed: %s. Once that is solved, /structedit pools <template> does it for %s", result.poolProblem(),
                    result.written().stream().map(EditSaving.Written::template).toList());
        return result.isComplete() ? 1 : 0;
    }

    static int close(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        return report(context, EditClosing.close(context.getSource().getPlayerOrThrow()));
    }

    static int closeAbsent(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        return report(context, EditClosing.closeAbsent(context.getSource().getServer()));
    }

    private static int report(CommandContext<ServerCommandSource> context, EditClosing.Closed closed) {
        if(closed.session() != null)
            say(context, "Took %s out of the world. Changes that were not saved are gone", closed.session());
        if(closed.single())
            say(context, "Closed your new build. It stays where it stands, and /structedit save still saves it");
        if(closed.tests() > 0)
            TestCommands.reportCleared(context, closed.tests());
        List<Identifier> absent = closed.absent().closed();
        if(!absent.isEmpty())
            say(context, "Took out %s, left open by builders who are not online", absent);
        if(closed.absent().singles())
            say(context, "Closed new builds of builders who are not online. They stay where they stand");
        if(!closed.absent().kept().isEmpty())
            say(context, "%s", EditClosing.keptBecause(closed.absent().kept()));
        switch(closed.pause()) {
            case RUNS_AGAIN -> say(context, "The world runs again");
            case HELD -> say(context, "The world still stands still, as something else is open. /structedit close absent closes what builders who are not online left");
            case FROZEN_BEFORE -> say(context, "The world stays frozen, as it was before. /tick unfreeze lets it run");
            case UNTOUCHED -> {}
        }
        return 1;
    }
}
