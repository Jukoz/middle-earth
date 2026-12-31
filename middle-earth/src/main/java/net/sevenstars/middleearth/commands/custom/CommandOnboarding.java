package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.sevenstars.middleearth.commands.CommandTarget;
import net.sevenstars.middleearth.network.packets.server2client.PacketForceOnboardingScreen;
import net.sevenstars.middleearth.permissions.PermissionsME;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import static net.sevenstars.middleearth.commands.CommandUtils.PLAYER;
import static net.sevenstars.middleearth.commands.CommandUtils.command;
import static net.sevenstars.middleearth.commands.CommandUtils.forPlayer;
import static net.sevenstars.middleearth.commands.CommandUtils.playerCommand;
import static net.sevenstars.middleearth.commands.CommandUtils.sendSuccess;
import static net.sevenstars.middleearth.commands.CommandUtils.sendWarning;

public class CommandOnboarding {
    public static String ONBOARDING_BASE_COMMAND = "onboarding";
    private static final String OPEN = "open";
    private static final String TRY = "try";
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        // [TRY OPEN]
        command(dispatcher, ONBOARDING_BASE_COMMAND, literal(TRY)
                .then(literal(OPEN)
                        .executes(forPlayer(CommandOnboarding::tryOpen))
                        .then(argument(PLAYER, EntityArgumentType.player())
                                .requires(PermissionsME.commandForOthers(ONBOARDING_BASE_COMMAND, TRY))
                                .executes(forPlayer(CommandOnboarding::tryOpen)))));

        // [OPEN]
        playerCommand(dispatcher, ONBOARDING_BASE_COMMAND, literal(OPEN).executes(forPlayer(CommandOnboarding::open)));
    }

    private static int open(CommandContext<ServerCommandSource> context, CommandTarget target) {
        FactionUtil.allowReset(target.player());
        return sendScreen(context.getSource(), target);
    }

    private static int tryOpen(CommandContext<ServerCommandSource> context, CommandTarget target) {
        if(!PlayerDataService.playerPassedOnboarding(target.player()))
            return sendScreen(context.getSource(), target);

        return sendWarning(context.getSource(), target, "open.onboarding.error");
    }

    private static int sendScreen(ServerCommandSource source, CommandTarget target) {
        PacketForceOnboardingScreen.send(target.player());
        if(target.named())
            sendSuccess(source, target, "open.onboarding.success");
        return 1;
    }
}
