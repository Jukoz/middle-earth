package net.sevenstars.middleearth.features.world.performance;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.commands.CommandRegistryME;

import static net.minecraft.server.command.CommandManager.literal;

/** Operator commands: /middle_earth profile, /middle_earth performance low|standard|high|auto on|off. */
public final class CommandWorldPerformance {
    private CommandWorldPerformance() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(literal("profile")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(CommandWorldPerformance::profile)));

        LiteralArgumentBuilder<ServerCommandSource> performance = literal("performance")
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .executes(CommandWorldPerformance::show);
        for (PerformancePreset preset : PerformancePreset.values())
            performance.then(literal(preset.name().toLowerCase(java.util.Locale.ROOT)).executes(c -> setPreset(c, preset)));
        performance.then(literal("auto")
                .then(literal("on").executes(c -> setAuto(c, true)))
                .then(literal("off").executes(c -> setAuto(c, false))));
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND).then(performance));
    }

    private static int profile(CommandContext<ServerCommandSource> context) {
        WorldProfiler.Report report = WorldProfiler.report();
        ServerCommandSource source = context.getSource();
        source.sendFeedback(() -> Text.literal("World Update profile, last %.1f s (%d ticks): server tick %.2f ms of %.0f ms"
                .formatted(report.ticks() / 20.0, report.ticks(), report.tickMs(), AutoPreset.BUDGET_MS)), false);
        double total = 0;
        for (WorldProfiler.WorldSystem system : WorldProfiler.WorldSystem.values()) {
            double ms = report.systemMs()[system.ordinal()];
            total += ms;
            source.sendFeedback(() -> Text.literal("  %s: %.3f ms (%s of the tick)".formatted(system.label, ms, percent(ms, report.tickMs()))), false);
        }
        double sum = total;
        source.sendFeedback(() -> Text.literal("  World Update total: %.3f ms (%s of the tick)".formatted(sum, percent(sum, report.tickMs()))), false);
        double[] kinds = report.npcKinds();
        source.sendFeedback(() -> Text.literal("  Active NPCs: %.0f (full detail %.0f, reduced %.0f, held %.0f, asleep %.0f)".formatted(
                report.activeNpcs(), kinds[0], kinds[1], kinds[2], kinds[3])), false);
        source.sendFeedback(() -> Text.literal("  Path searches refused by the shared queue: %.1f a second".formatted(report.refusedPerSecond())), false);
        return show(context);
    }

    private static int show(CommandContext<ServerCommandSource> context) {
        String auto = Performance.isAuto()
                ? "auto on, chosen " + Performance.chosen().displayName()
                : "auto off";
        context.getSource().sendFeedback(() -> Text.literal("  Preset: " + Performance.current().displayName() + " (" + auto + ")"), false);
        return 1;
    }

    private static int setPreset(CommandContext<ServerCommandSource> context, PerformancePreset preset) {
        Performance.set(preset, Performance.isAuto());
        context.getSource().sendFeedback(() -> Text.literal("Performance preset set to " + preset.displayName()
                + " until restart; set performancePreset in the server config to keep it."), true);
        return 1;
    }

    private static int setAuto(CommandContext<ServerCommandSource> context, boolean on) {
        Performance.set(Performance.chosen(), on);
        context.getSource().sendFeedback(() -> Text.literal("Performance auto mode " + (on ? "on" : "off")
                + " until restart; set performanceAuto in the server config to keep it."), true);
        return 1;
    }

    private static String percent(double part, double whole) {
        return whole <= 0 ? "-" : "%.1f%%".formatted(part / whole * 100);
    }
}
