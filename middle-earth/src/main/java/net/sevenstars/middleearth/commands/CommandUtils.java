package net.sevenstars.middleearth.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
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

    // For a named player the key gets ".player" and their name comes first
    private static Text message(ColorsME color, CommandTarget target, String key, Object... args) {
        return target.named()
                ? message(color, key + ".player", ArrayUtils.addFirst(args, target.player().getName()))
                : message(color, key, args);
    }

    private static Text message(ColorsME color, String key, Object... args) {
        return Text.translatable("command.%s.%s".formatted(MiddleEarth.MOD_ID, key), args).withColor(color.color);
    }

    public static int sendSuccess(ServerCommandSource source, CommandTarget target, String key, Object... args) {
        source.sendMessage(message(ColorsME.SUCCESS, target, key, args));
        return 1;
    }

    // A named player hears about it too
    public static int sendChanged(ServerCommandSource source, CommandTarget target, String key, Object... args) {
        sendSuccess(source, target, key, args);
        if(target.named())
            target.player().sendMessage(message(ColorsME.SUCCESS, key, args));
        return 1;
    }

    public static int sendWarning(ServerCommandSource source, CommandTarget target, String key, Object... args) {
        source.sendMessage(message(ColorsME.WARNING, target, key, args));
        return 0;
    }

    // For warnings that aren't about a player
    public static int sendWarning(ServerCommandSource source, String key, Object... args) {
        source.sendMessage(message(ColorsME.WARNING, key, args));
        return 0;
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

    // The permission node comes from the command and the tree's literal
    public static void command(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, LiteralArgumentBuilder<ServerCommandSource> tree) {
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(commandGroup(dispatcher, baseCommand)
                        .then(tree.requires(PermissionsME.command(baseCommand, tree.getLiteral())))));
    }

    // The same tree directly under the command and after a player, executed through forPlayer
    public static void playerCommand(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, LiteralArgumentBuilder<ServerCommandSource> tree) {
        command(dispatcher, baseCommand, tree);
        // The first copy is already built, so the second can get its own requirement
        afterPlayer(dispatcher, baseCommand, tree, PermissionsME.commandForOthers(baseCommand, tree.getLiteral()));
    }

    public static void afterPlayer(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, ArgumentBuilder<ServerCommandSource, ?> tree, Predicate<ServerCommandSource> permission) {
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(commandGroup(dispatcher, baseCommand)
                        .then(argument(PLAYER, EntityArgumentType.player())
                                .requires(canUseAnyUnder(dispatcher, CommandRegistryME.BASE_COMMAND, baseCommand, PLAYER))
                                .then(tree.requires(permission)))));
    }

    // Brigadier keeps the first requirement when commands merge, so it has to be the same for all of them
    private static LiteralArgumentBuilder<ServerCommandSource> commandGroup(CommandDispatcher<ServerCommandSource> dispatcher, String command) {
        return literal(command).requires(canUseAnyUnder(dispatcher, CommandRegistryME.BASE_COMMAND, command));
    }

    // Hides a group with nothing usable in it, looked up late so every subcommand is registered
    private static Predicate<ServerCommandSource> canUseAnyUnder(CommandDispatcher<ServerCommandSource> dispatcher, String... path) {
        return source -> dispatcher.findNode(List.of(path)).getChildren().stream().anyMatch(child -> child.canUse(source));
    }
}
