package net.sevenstars.middleearth.features.structureedit.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.features.structureedit.StructureEditing;
import net.sevenstars.middleearth.features.structureedit.server.PiecePools;
import net.sevenstars.middleearth.features.structureedit.server.SessionStore;
import net.sevenstars.middleearth.features.structureedit.server.TestStructures;
import org.jetbrains.annotations.Nullable;

import java.util.List;

import static net.sevenstars.middleearth.features.structureedit.command.CommandStructureEdit.identifier;
import static net.sevenstars.middleearth.features.structureedit.command.CommandStructureEdit.say;

class TestCommands {
    // A structure, or a template by itself if no structure has the name
    static int test(CommandContext<ServerCommandSource> context, @Nullable Long given) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        ServerWorld world = player.getEntityWorld();
        Identifier id = identifier(context, CommandStructureEdit.STRUCTURE);
        if(world.getTickManager().isFrozen())
            throw StructureEditing.refuse(Text.literal("The world stands still. %s first".formatted(SessionStore.of(world.getServer()).isEditing() ? "/structedit close" : "/tick unfreeze")));
        RegistryEntry<Structure> structure = world.getRegistryManager().getOrThrow(RegistryKeys.STRUCTURE).getEntry(id).orElse(null);
        long seed = given != null ? given : world.getRandom().nextLong();
        if(structure == null)
            return piece(context, player, id, seed);
        TestStructures.Generated generated = TestStructures.generate(world, player.getUuid(), structure, seed, player.getBlockPos());
        BlockBox box = generated.box();
        say(context, "Generated %s from the seed %d: %d pieces from %d, %d, %d to %d, %d, %d. /structedit test clear takes it away again", id, seed,
                generated.pieces(), box.getMinX(), box.getMinY(), box.getMinZ(), box.getMaxX(), box.getMaxY(), box.getMaxZ());
        return 1;
    }

    private static int piece(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, Identifier id, long seed) throws CommandSyntaxException {
        TestStructures.Generated set = TestStructures.generatePiece(player, id, seed);
        say(context, "Set down the piece %s from %d, %d, %d%s. /structedit test clear takes it away again", id, set.box().getMinX(), set.box().getMinY(), set.box().getMinZ(),
                set.pieces() == 1 ? " by itself" : " with what its plugs ask for from the seed %d, %d pieces".formatted(seed, set.pieces()));
        List<Identifier> unread = PiecePools.unread(player.getEntityWorld(), id);
        if(!unread.isEmpty())
            say(context, "Its plugs ask for pools the game has not read yet, %s: save, leave the world and open it again to see them joined", unread);
        return 1;
    }

    static int clear(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity player = context.getSource().getPlayerOrThrow();
        int cleared = TestStructures.clearTests(player.getEntityWorld(), player.getUuid());
        if(cleared == 0)
            throw StructureEditing.refuse(Text.literal("Nothing to take away: no test structure of yours in this dimension"));
        reportCleared(context, cleared);
        return 1;
    }

    static void reportCleared(CommandContext<ServerCommandSource> context, int count) {
        say(context, "Took away %d generated structure%s, their blocks and the entities inside them", count, count == 1 ? "" : "s");
    }
}
