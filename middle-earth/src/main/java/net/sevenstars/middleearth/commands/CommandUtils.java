package net.sevenstars.middleearth.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.utils.ColorsME;
import org.apache.commons.lang3.ArrayUtils;
import org.jetbrains.annotations.Nullable;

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

    // Without a named player it's about whoever ran it. With one, the key gets ".player" and the name comes first
    public static Text message(ColorsME color, String action, @Nullable ServerPlayerEntity named, String key, Object... args) {
        String prefix = "command.%s.%s.".formatted(MiddleEarth.MOD_ID, action);
        MutableText text = named == null
                ? Text.translatable(prefix + key, args)
                : Text.translatable(prefix + "player." + key, ArrayUtils.addFirst(args, named.getName()));
        return text.withColor(color.color);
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
