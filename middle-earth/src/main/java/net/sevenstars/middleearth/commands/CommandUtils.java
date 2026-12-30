package net.sevenstars.middleearth.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.EntitySelector;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.permissions.PermissionsME;
import net.sevenstars.middleearth.utils.ColorsME;
import org.apache.commons.lang3.ArrayUtils;

import java.util.List;
import java.util.function.Predicate;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class CommandUtils {
    public static final String COMMAND_PLAYER_REPLACEMENT = "<p>";
    public static final String PLAYER = "player";

    public static void sendAllCommands(ServerPlayerEntity player, List<String> commands){
        CommandManager commandManager =  player.getEntityWorld().getServer().getCommandManager();
        ServerCommandSource commandSource = player.getEntityWorld().getServer().getCommandSource();

        for(String com : commands) {
            com = com.replace(COMMAND_PLAYER_REPLACEMENT, player.getName().getString());
            commandManager.parseAndExecute(commandSource, com);
        }
    }

    // Brigadier keeps the first requirement when commands merge, so the actions below check their own
    public static LiteralArgumentBuilder<ServerCommandSource> commandGroup(CommandDispatcher<ServerCommandSource> dispatcher, String command) {
        return literal(command).requires(canUseAnyUnder(dispatcher, CommandRegistryME.BASE_COMMAND, command));
    }

    public static RequiredArgumentBuilder<ServerCommandSource, EntitySelector> playerGroup(CommandDispatcher<ServerCommandSource> dispatcher, String command) {
        return argument(PLAYER, EntityArgumentType.player()).requires(canUseAnyUnder(dispatcher, CommandRegistryME.BASE_COMMAND, command, PLAYER));
    }

    private static Predicate<ServerCommandSource> canUseAnyUnder(CommandDispatcher<ServerCommandSource> dispatcher, String... path) {
        return source -> dispatcher.findNode(List.of(path)).getChildren().stream().anyMatch(child -> child.canUse(source));
    }

    // For a named player the key gets ".player" and their name comes first
    public static Text message(ColorsME color, CommandTarget target, String key, Object... args) {
        String fullKey = "command.%s.%s".formatted(MiddleEarth.MOD_ID, key);
        MutableText text = target.named()
                ? Text.translatable(fullKey + ".player", ArrayUtils.addFirst(args, target.player().getName()))
                : Text.translatable(fullKey, args);
        return text.withColor(color.color);
    }

    public interface PlayerAction {
        int run(CommandContext<ServerCommandSource> context, CommandTarget target) throws CommandSyntaxException;
    }

    // Runs for the PLAYER argument if the command has one, otherwise for whoever ran it
    public static Command<ServerCommandSource> forPlayer(PlayerAction action) {
        return context -> {
            if(context.getNodes().stream().anyMatch(node -> node.getNode().getName().equals(PLAYER)))
                return action.run(context, new CommandTarget(EntityArgumentType.getPlayer(context, PLAYER), true));
            ServerPlayerEntity player = context.getSource().getPlayer();
            return player == null ? 0 : action.run(context, new CommandTarget(player, false));
        };
    }

    // The same tree directly under the command and after a player, executed through forPlayer
    // then() builds the tree right away, so each copy keeps its own requirement
    public static void playerCommand(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, LiteralArgumentBuilder<ServerCommandSource> tree) {
        String action = tree.getLiteral();
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(commandGroup(dispatcher, baseCommand)
                        .then(tree.requires(PermissionsME.command(baseCommand, action)))
                        .then(playerGroup(dispatcher, baseCommand)
                                .then(tree.requires(PermissionsME.commandForOthers(baseCommand, action))))));
    }
}
