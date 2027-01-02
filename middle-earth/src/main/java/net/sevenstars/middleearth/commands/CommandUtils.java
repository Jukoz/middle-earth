package net.sevenstars.middleearth.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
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
import java.util.regex.Pattern;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

public class CommandUtils {
    public static final String COMMAND_PLAYER_REPLACEMENT = "<p>";
    public static final String PLAYER = "player";
    private static final Pattern PLAIN_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    public static void sendAllCommands(ServerPlayerEntity player, List<String> commands){
        CommandManager commandManager =  player.getEntityWorld().getServer().getCommandManager();
        ServerCommandSource commandSource = player.getEntityWorld().getServer().getCommandSource();

        String target = toArgument(player.getName().getString());
        for(String com : commands) {
            com = com.replace(COMMAND_PLAYER_REPLACEMENT, target);
            commandManager.parseAndExecute(commandSource, com);
        }
    }

    // Offline mode allows names like @a. Arguments for players refuse a UUID, so those names go in a selector
    private static String toArgument(String name) {
        if(PLAIN_NAME.matcher(name).matches())
            return name;
        return "@a[name=%s,limit=1]".formatted(StringArgumentType.escapeIfRequired(name));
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

    public static int sendError(ServerCommandSource source, MutableText error) {
        source.sendMessage(error.withColor(ColorsME.ALERT.color));
        return 0;
    }

    // side is client or server, each has its own config
    public static Text configResult(String side, boolean reset, boolean succeeded) {
        String key = "command.%s.config.%s.%s".formatted(MiddleEarth.MOD_ID, side, reset ? "reset" : "reload");
        if (succeeded) {
            return Text.translatable(key + ".success");
        }
        return Text.translatable(key + ".fail").withColor(ColorsME.ALERT.color);
    }

    public static boolean hasArgument(CommandContext<ServerCommandSource> context, String name) {
        return context.getNodes().stream().anyMatch(node -> node.getNode().getName().equals(name));
    }

    public interface PlayerAction {
        int run(CommandContext<ServerCommandSource> context, CommandTarget target) throws CommandSyntaxException;
    }

    // Runs for the PLAYER argument if the command has one, otherwise for whoever ran it
    public static Command<ServerCommandSource> forPlayer(PlayerAction action) {
        return context -> {
            if(hasArgument(context, PLAYER))
                return action.run(context, new CommandTarget(EntityArgumentType.getPlayer(context, PLAYER), true));
            return action.run(context, new CommandTarget(context.getSource().getPlayerOrThrow(), false));
        };
    }

    // A teleport doesn't take anyone off the death screen
    public static PlayerAction ifAlive(PlayerAction action) {
        return (context, target) -> {
            if(!target.player().isDead())
                return action.run(context, target);
            return sendWarning(context.getSource(), target, "teleport.dead");
        };
    }

    // The permission node comes from the command and the tree's literal
    public static void registerCommand(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, LiteralArgumentBuilder<ServerCommandSource> tree) {
        registerUnder(dispatcher, baseCommand, tree.requires(PermissionsME.command(baseCommand, tree.getLiteral())));
    }

    // The same tree directly under the command and after a player, executed through forPlayer
    public static void registerPlayerCommand(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, LiteralArgumentBuilder<ServerCommandSource> tree) {
        registerCommand(dispatcher, baseCommand, tree);
        // The first copy is already built, so the second can get its own requirement
        registerAfterPlayer(dispatcher, baseCommand, tree, PermissionsME.commandForOthers(baseCommand, tree.getLiteral()));
    }

    public static void registerAfterPlayer(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, ArgumentBuilder<ServerCommandSource, ?> tree, Predicate<ServerCommandSource> permission) {
        registerUnder(dispatcher, baseCommand, argument(PLAYER, EntityArgumentType.player())
                .requires(canUseAnyUnder(dispatcher, CommandRegistryME.BASE_COMMAND, baseCommand, PLAYER))
                .then(tree.requires(permission)));
    }

    // For commands that end in an optional player, path is the permission node
    public static LiteralArgumentBuilder<ServerCommandSource> withOptionalPlayer(LiteralArgumentBuilder<ServerCommandSource> tree, PlayerAction action, String... path) {
        return tree.executes(forPlayer(action))
                .then(argument(PLAYER, EntityArgumentType.player())
                        .requires(PermissionsME.commandForOthers(path))
                        .executes(forPlayer(action)));
    }

    // Brigadier keeps the first requirement when commands merge, so it has to be the same for all of them
    private static void registerUnder(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, ArgumentBuilder<ServerCommandSource, ?> child) {
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(literal(baseCommand)
                        .requires(canUseAnyUnder(dispatcher, CommandRegistryME.BASE_COMMAND, baseCommand))
                        .then(child)));
    }

    // Hides a group with nothing usable in it, looked up late so every subcommand is registered
    private static Predicate<ServerCommandSource> canUseAnyUnder(CommandDispatcher<ServerCommandSource> dispatcher, String... path) {
        return source -> dispatcher.findNode(List.of(path)).getChildren().stream().anyMatch(child -> child.canUse(source));
    }
}
