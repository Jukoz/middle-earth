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
import net.sevenstars.middleearth.commands.CommandUtils;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.network.packets.server2client.PacketConfigAction;
import net.sevenstars.middleearth.permissions.PermissionsME;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;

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
                                        .executes(context -> run(context, false))
                                )
                        )
        );

        dispatcher.register(
                literal(CommandRegistryME.BASE_COMMAND)
                        .then(literal(CONFIG_BASE_COMMAND)
                                .then(literal(RESET)
                                        .executes(context -> run(context, true))
                                )
                        )
        );
    }

    private static int run(CommandContext<ServerCommandSource> context, boolean reset) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = source.getPlayer();

        // The client tells the player itself how its own config went
        if (player != null) {
            ServerPlayNetworking.send(player, new PacketConfigAction(reset));
        }

        if (PermissionsME.command(CONFIG_BASE_COMMAND, reset ? RESET : RELOAD).test(source)) {
            boolean succeeded = reset ? ServerConfigME.reset() : ServerConfigME.reload();
            // Whether a race counts outside Middle-earth may have changed
            source.getServer().getPlayerManager().getPlayerList().forEach(RaceUtil::applyRace);
            source.sendMessage(CommandUtils.configResult("server", reset, succeeded));
            return succeeded ? 1 : 0;
        }
        source.sendMessage(Text.translatable("command.%s.config.needs_op".formatted(MiddleEarth.MOD_ID)));
        return player != null ? 1 : 0;
    }
}
