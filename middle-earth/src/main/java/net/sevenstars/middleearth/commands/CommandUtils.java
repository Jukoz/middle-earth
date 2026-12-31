package net.sevenstars.middleearth.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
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
import net.sevenstars.middleearth.utils.ColorsME;
import org.apache.commons.lang3.ArrayUtils;

import java.util.List;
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

    // The root stays open for the config command, so every other command under it needs this
    public static LiteralArgumentBuilder<ServerCommandSource> opLiteral(String name) {
        return literal(name).requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK));
    }

    // For a named player the key gets ".player" and their name comes first
    public static Text message(ColorsME color, CommandTarget target, String key, Object... args) {
        String fullKey = "command.%s.%s".formatted(MiddleEarth.MOD_ID, key);
        MutableText text = target.named()
                ? Text.translatable(fullKey + ".player", ArrayUtils.addFirst(args, target.player().getName()))
                : Text.translatable(fullKey, args);
        return text.withColor(color.color);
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
            context.getSource().sendMessage(message(ColorsME.WARNING, target, "teleport.dead"));
            return 0;
        };
    }

    // The same tree directly under the command and after a player, executed through forPlayer
    public static void playerCommand(CommandDispatcher<ServerCommandSource> dispatcher, String baseCommand, LiteralArgumentBuilder<ServerCommandSource> tree) {
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(opLiteral(baseCommand)
                        .then(tree)
                        .then(argument(PLAYER, EntityArgumentType.player()).then(tree))));
    }
}
