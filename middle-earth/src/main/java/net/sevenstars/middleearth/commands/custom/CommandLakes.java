package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.features.generation.caves.MistyCaves;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

import java.util.List;

/**
 * /middle_earth lakes [cells]: lists the underground lake candidates around the player (192-block cells) with the
 * check that stopped each tier, or "LAKE" and its water height where one generates. Reads only, places nothing.
 */
public class CommandLakes {
    private static final int DEFAULT_CELLS = 4, MAX_CELLS = 12;

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal(CommandRegistryME.BASE_COMMAND)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .then(CommandManager.literal("lakes")
                .executes(context -> report(context.getSource(), DEFAULT_CELLS))
                .then(CommandManager.argument("cells", IntegerArgumentType.integer(1, MAX_CELLS))
                .executes(context -> report(context.getSource(), IntegerArgumentType.getInteger(context, "cells"))))));
    }

    private static int report(ServerCommandSource source, int cells) {
        BlockPos at = BlockPos.ofFloored(source.getPosition());
        List<String> lines = new MistyCaves(source.getWorld().getSeed()).lakeReport(MiddleEarthMapRuntime.getInstance(), at.getX(), at.getZ(), cells);
        long lakes = lines.stream().filter(l -> l.contains("LAKE")).count();
        source.sendFeedback(() -> Text.literal("Lakes: " + lakes + " of " + lines.size() + " candidates under the range"), false);
        for (String line : lines) source.sendFeedback(() -> Text.literal(line), false);
        return (int) lakes;
    }
}
