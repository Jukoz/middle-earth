package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.perf.coldsave.ColdCompactor;
import net.sevenstars.middleearth.perf.coldsave.RegenTiming;

import java.util.concurrent.CompletableFuture;

/**
 * /middle_earth coldsaves status | pack <regionX> <regionZ> | expand | timing: what cold-chunk packing has done, pack
 * one region now (it is still left alone if anything reads or saves it meanwhile), write every packed chunk back into
 * normal region files (before using outside tools on the world, or to stop packing for good), or time rebuilding chunks
 * from the seed against generating them fresh (see {@link RegenTiming}).
 */
public class CommandColdSaves {
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        // the permission sits on "coldsaves" itself: other commands share the root, and a shared root keeps the first one's check
        dispatcher.register(CommandManager.literal(CommandRegistryME.BASE_COMMAND)
                .then(CommandManager.literal("coldsaves")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .then(CommandManager.literal("status").executes(context -> status(context.getSource())))
                        .then(CommandManager.literal("pack")
                                .then(CommandManager.argument("regionX", IntegerArgumentType.integer())
                                        .then(CommandManager.argument("regionZ", IntegerArgumentType.integer())
                                                .executes(context -> run(context.getSource(), "Packing region",
                                                        world -> ColdCompactor.pack(world, IntegerArgumentType.getInteger(context, "regionX"),
                                                                IntegerArgumentType.getInteger(context, "regionZ")))))))
                        .then(CommandManager.literal("expand").executes(context -> run(context.getSource(), "Writing packed chunks back", ColdCompactor::expandAll)))
                        // generates untouched ground at 36 sites and stalls the server while it does: admins only
                        .then(CommandManager.literal("timing")
                                .requires(CommandManager.requirePermissionLevel(CommandManager.ADMINS_CHECK))
                                .executes(context -> timing(context.getSource())))));
    }

    private static int timing(ServerCommandSource source) {
        ServerWorld world = ColdCompactor.world(source.getServer());
        if (world == null) {
            source.sendError(Text.literal("Middle-earth isn't loaded"));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("Timing chunk rebuilds at 36 sites; the server stalls while it runs..."), true);
        RegenTiming.run(world).whenComplete((lines, error) -> source.getServer().execute(() -> {
            if (error != null) source.sendError(Text.literal("Timing failed: " + error.getMessage()));
            else if (lines.isEmpty()) source.sendError(Text.literal("Every site was already generated; nothing measured"));
            else for (String line : lines) source.sendFeedback(() -> Text.literal(line), true);
        }));
        return 1;
    }

    private static int status(ServerCommandSource source) {
        ServerWorld world = ColdCompactor.world(source.getServer());
        if (world == null) {
            source.sendError(Text.literal("Middle-earth isn't loaded"));
            return 0;
        }
        for (String line : ColdCompactor.status(world)) source.sendFeedback(() -> Text.literal(line), false);
        return 1;
    }

    private static int run(ServerCommandSource source, String what, java.util.function.Function<ServerWorld, CompletableFuture<String>> job) {
        ServerWorld world = ColdCompactor.world(source.getServer());
        if (world == null) {
            source.sendError(Text.literal("Middle-earth isn't loaded"));
            return 0;
        }
        source.sendFeedback(() -> Text.literal(what + "..."), true);
        job.apply(world).whenComplete((message, error) -> source.getServer().execute(() ->
                source.sendFeedback(() -> Text.literal(error != null ? what + " failed: " + error.getMessage() : message), true)));
        return 1;
    }
}
