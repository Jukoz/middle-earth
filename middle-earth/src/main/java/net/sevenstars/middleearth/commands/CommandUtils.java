package net.sevenstars.middleearth.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.List;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class CommandUtils {
    public static final String COMMAND_PLAYER_REPLACEMENT = "<p>";

    public static void sendAllCommands(ServerPlayerEntity player, List<String> commands){
        CommandManager commandManager =  player.getEntityWorld().getServer().getCommandManager();
        ServerCommandSource commandSource = player.getEntityWorld().getServer().getCommandSource();

        for(String com : commands) {
            com = com.replace(COMMAND_PLAYER_REPLACEMENT, player.getName().getString());
            commandManager.parseAndExecute(commandSource, com);
        }
    }

    // The root stays open for the config command, so every other command under it needs this
    public static LiteralArgumentBuilder<ServerCommandSource> opLiteral(String name) {
        return literal(name).requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK));
    }

    public static void simpleCommand(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, LiteralArgumentBuilder<ServerCommandSource> executes, String player, LiteralArgumentBuilder<ServerCommandSource> executes2) {
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(opLiteral(baseCommand)
                        .then(executes)));

        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(opLiteral(baseCommand)
                    .then(argument(player, EntityArgumentType.player())
                            .then(executes2))));
    }
}
