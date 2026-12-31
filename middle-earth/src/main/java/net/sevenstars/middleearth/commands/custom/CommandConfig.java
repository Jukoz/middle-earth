package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.network.packets.server2client.PacketConfigAction;
import net.sevenstars.middleearth.permissions.PermissionsME;

import static net.minecraft.server.command.CommandManager.literal;

public class CommandConfig {
    private static final String CONFIG_BASE_COMMAND = "config";
    private static final String RELOAD = "reload";
    private static final String RESET = "reset";

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        // [CONFIG]
        dispatcher.register(
                literal(CommandRegistryME.BASE_COMMAND)
                        .then(literal(CONFIG_BASE_COMMAND)
                                .then(literal(RELOAD)
                                        .executes(CommandConfig::reloadConfig)
                                )
                        )
        );

        dispatcher.register(
                literal(CommandRegistryME.BASE_COMMAND)
                        .then(literal(CONFIG_BASE_COMMAND)
                                .then(literal(RESET)
                                        .executes(CommandConfig::resetConfig)
                                )
                        )
        );
    }

    private static int reloadConfig(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();
        boolean serverAllowed = PermissionsME.command(CONFIG_BASE_COMMAND, RELOAD).test(source);

        // The client tells the player itself how its own reload went
        if (player != null) {
            ServerPlayNetworking.send(player, new PacketConfigAction(false));
        }

        if (serverAllowed) {
            boolean reloaded = ServerConfigME.reload();
            source.sendMessage(ServerConfigME.getReloadResult("SERVER", reloaded));
            return reloaded ? 1 : 0;
        }
        source.sendMessage(configMessage("reload.no_permission"));
        return player != null ? 1 : 0;
    }

    private static int resetConfig(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();
        boolean serverAllowed = PermissionsME.command(CONFIG_BASE_COMMAND, RESET).test(source);

        if (player != null) {
            ServerPlayNetworking.send(player, new PacketConfigAction(true));
        }

        if (serverAllowed) {
            ServerConfigME.reset();
            if (player != null) {
                source.sendMessage(configMessage("reset.success.both"));
            } else {
                source.sendMessage(configMessage("reset.success.server"));
            }
        } else if (player != null) {
            source.sendMessage(configMessage("reset.success.client"));
        } else {
            source.sendMessage(configMessage("reset.no_permission"));
            return 0;
        }
        return 1;
    }

    private static Text configMessage(String key) {
        return Text.translatable("command.%s.config.%s".formatted(MiddleEarth.MOD_ID, key));
    }
}