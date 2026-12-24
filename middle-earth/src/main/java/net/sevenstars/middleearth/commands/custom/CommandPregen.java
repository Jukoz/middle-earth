package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.perf.pregen.Pregen;

import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * /middle_earth pregen start [tier] | start confirm | pause | resume | stop | status, on dedicated servers only.
 * start shows what the run would cover (chunks, disk, time on this machine) and waits for start confirm within a
 * minute; tier 1 is the faction areas, 2 adds the lore places, 3 the corridors between them (all three by default).
 */
public class CommandPregen {
    private static Pregen.Estimate offered;
    private static long offeredAt;

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        if (environment == CommandManager.RegistrationEnvironment.INTEGRATED) return;
        // the permission sits on "pregen" itself: other commands share the root, and a shared root keeps the first one's check
        dispatcher.register(CommandManager.literal(CommandRegistryME.BASE_COMMAND)
                .then(CommandManager.literal("pregen")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.ADMINS_CHECK))
                        .then(CommandManager.literal("start")
                                .executes(context -> offer(context.getSource(), 3))
                                .then(CommandManager.literal("confirm").executes(context -> confirm(context.getSource())))
                                .then(CommandManager.argument("tier", IntegerArgumentType.integer(1, 3))
                                        .executes(context -> offer(context.getSource(), IntegerArgumentType.getInteger(context, "tier")))))
                        .then(CommandManager.literal("pause").executes(context -> simple(context.getSource(),
                                Pregen.pause(context.getSource().getServer()), "Pre-generation paused", "Pre-generation isn't running")))
                        .then(CommandManager.literal("resume").executes(context -> simple(context.getSource(),
                                Pregen.unpause(context.getSource().getServer()), "Pre-generation resumed", "Nothing paused to resume")))
                        .then(CommandManager.literal("stop").executes(context -> simple(context.getSource(),
                                Pregen.stop(context.getSource().getServer()), "Pre-generation stopped and its progress cleared", "Pre-generation isn't running")))
                        .then(CommandManager.literal("status").executes(context -> {
                            for (String line : Pregen.status()) context.getSource().sendFeedback(() -> Text.literal(line), false);
                            return 1;
                        }))));
    }

    private static int simple(ServerCommandSource source, boolean done, String yes, String no) {
        if (done) source.sendFeedback(() -> Text.literal(yes), true);
        else source.sendError(Text.literal(no));
        return done ? 1 : 0;
    }

    private static int offer(ServerCommandSource source, int tier) {
        MinecraftServer server = source.getServer();
        if (Pregen.world(server) == null) {
            source.sendError(Text.literal("Middle-earth isn't loaded"));
            return 0;
        }
        source.sendFeedback(() -> Text.literal("Working out what tiers 1-" + tier + " cover..."), false);
        // counting a million chunks takes a moment: off the server thread, then back on it to reply
        CompletableFuture.supplyAsync(() -> Pregen.estimate(server, tier)).whenComplete((estimate, error) -> server.execute(() -> {
            if (error != null) {
                source.sendError(Text.literal("Couldn't work out the zones: " + error.getMessage()));
                return;
            }
            offered = estimate;
            offeredAt = System.currentTimeMillis();
            source.sendFeedback(() -> Text.literal(String.format(Locale.ROOT,
                    "Tiers 1-%d: %d zones, %,d chunks, about %.1f GB on disk and %.1f hours at full speed on this machine (longer in the background while players are on).",
                    estimate.maxTier(), estimate.zones(), estimate.chunks(), estimate.bytes() / 1e9, estimate.hoursFullSpeed())), false);
            if (!estimate.enoughDisk()) {
                source.sendError(Text.literal(String.format(Locale.ROOT, "Only %.1f GB free on this disk: not enough room.", estimate.freeBytes() / 1e9)));
                return;
            }
            source.sendFeedback(() -> Text.literal("Run /" + CommandRegistryME.BASE_COMMAND + " pregen start confirm within a minute to begin; it replaces any earlier run's progress."), false);
        }));
        return 1;
    }

    private static int confirm(ServerCommandSource source) {
        Pregen.Estimate estimate = offered;
        if (estimate == null || System.currentTimeMillis() - offeredAt > 60_000) {
            source.sendError(Text.literal("Nothing to confirm: run /" + CommandRegistryME.BASE_COMMAND + " pregen start first"));
            return 0;
        }
        if (!estimate.enoughDisk()) {
            source.sendError(Text.literal("Not enough disk space for this run"));
            return 0;
        }
        offered = null;
        Pregen.start(source.getServer(), estimate.maxTier(), estimate.chunks());
        source.sendFeedback(() -> Text.literal(String.format(Locale.ROOT, "Pre-generation started: %,d chunks", estimate.chunks())), true);
        return 1;
    }
}
