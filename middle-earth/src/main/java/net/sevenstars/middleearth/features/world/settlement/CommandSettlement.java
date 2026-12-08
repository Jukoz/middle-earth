package net.sevenstars.middleearth.features.world.settlement;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.commands.CommandRegistryME;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Operator debug commands: /middle_earth settlement shows the nearest record and its daily tick, list shows the
 * ones around, tick [days] runs days on the nearest one straight away.
 */
public final class CommandSettlement {
    private CommandSettlement() {}

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(literal("settlement")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .executes(CommandSettlement::nearest)
                        .then(literal("list").executes(CommandSettlement::list))
                        .then(literal("tick").executes(context -> tick(context, 1))
                                .then(argument("days", IntegerArgumentType.integer(1, TickScheduler.CATCH_UP_DAYS))
                                        .executes(context -> tick(context, IntegerArgumentType.getInteger(context, "days")))))));
    }

    private static int nearest(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerWorld world = source.getWorld();
        BlockPos at = BlockPos.ofFloored(source.getPosition());
        List<SettlementRecord> around = sorted(world, at);
        if (around.isEmpty()) {
            source.sendFeedback(() -> Text.literal("No settlement records within about 512 blocks."), false);
            return 0;
        }
        SettlementRecord record = around.getFirst();
        SettlementRecord claim = Settlements.claimAt(world, at.getX(), at.getZ());
        SettlementType type = Settlements.typeOf(world.getServer(), record);
        String stage = type == null ? String.valueOf(record.stage() + 1) : type.stageName(record.stage());
        String residents = record.residents().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> e.getKey() + " " + e.getValue()).collect(Collectors.joining(", "));
        source.sendFeedback(() -> Text.literal("%s (%s, %s) of %s, %d blocks away".formatted(label(record), record.kind().asString(),
                record.type(), record.faction(), (int) distance(record, at))), false);
        source.sendFeedback(() -> Text.literal("  Stage %s; centre %d %d %d; claim radius %.0f (stage radius %d)".formatted(stage,
                record.center().getX(), record.center().getY(), record.center().getZ(),
                Settlements.claimRadius(world, record), Settlements.stageRadius(record))), false);
        source.sendFeedback(() -> Text.literal("  Residents %d (%s): %s".formatted(record.residentCount(),
                record.residentsCounted() ? "counted" : "estimated", residents)), false);
        source.sendFeedback(() -> Text.literal("  You are " + (claim == null ? "in no claim" : "in the claim of " + label(claim))), false);
        SettlementSchedule.Entry entry = SettlementTicks.scheduler(world).entry(record.id());
        if (entry != null) {
            long time = SettlementTicks.timeOfDay(world.getServer());
            long next = (entry.lastDay + 1) * TickScheduler.DAY_TICKS + entry.offset - time;
            source.sendFeedback(() -> Text.literal("  Last tick day %d; %s".formatted(entry.lastDay, entry.paused ? "paused until visited"
                    : next <= 0 ? "due now" : "next in " + next + " ticks")), false);
        }
        return 1;
    }

    private static int tick(CommandContext<ServerCommandSource> context, int days) {
        ServerCommandSource source = context.getSource();
        BlockPos at = BlockPos.ofFloored(source.getPosition());
        List<SettlementRecord> around = sorted(source.getWorld(), at);
        if (around.isEmpty()) {
            source.sendError(Text.literal("No settlement records within about 512 blocks."));
            return 0;
        }
        SettlementRecord record = around.getFirst();
        SettlementTicks.forceDays(source.getWorld(), record, days);
        source.sendFeedback(() -> Text.literal("Ran %d day(s) for %s".formatted(days, label(record))), true);
        return days;
    }

    private static int list(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        BlockPos at = BlockPos.ofFloored(source.getPosition());
        List<SettlementRecord> around = sorted(source.getWorld(), at);
        source.sendFeedback(() -> Text.literal(around.size() + " records within about 512 blocks:"), false);
        for (SettlementRecord record : around)
            source.sendFeedback(() -> Text.literal("  %s (%s), %d blocks".formatted(label(record), record.kind().asString(), (int) distance(record, at))), false);
        return around.size();
    }

    private static List<SettlementRecord> sorted(ServerWorld world, BlockPos at) {
        return Settlements.nearby(world, at.getX(), at.getZ()).stream()
                .sorted(Comparator.comparingDouble(r -> distance(r, at))).toList();
    }

    private static String label(SettlementRecord record) {
        return record.name().isEmpty() ? record.type().getPath() : record.name();
    }

    private static double distance(SettlementRecord record, BlockPos at) {
        return Math.sqrt(record.center().getSquaredDistance(at.getX(), record.center().getY(), at.getZ()));
    }
}
