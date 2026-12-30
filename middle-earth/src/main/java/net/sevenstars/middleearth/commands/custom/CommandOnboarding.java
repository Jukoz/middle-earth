package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.commands.CommandTarget;
import net.sevenstars.middleearth.network.packets.server2client.PacketForceOnboardingScreen;
import net.sevenstars.middleearth.permissions.PermissionsME;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.utils.ColorsME;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import static net.sevenstars.middleearth.commands.CommandUtils.PLAYER;
import static net.sevenstars.middleearth.commands.CommandUtils.commandGroup;
import static net.sevenstars.middleearth.commands.CommandUtils.forPlayer;
import static net.sevenstars.middleearth.commands.CommandUtils.playerCommand;

public class CommandOnboarding {
    public static String ONBOARDING_BASE_COMMAND = "onboarding";
    private static final String OPEN = "open";
    private static final String TRY = "try";
    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        // [TRY OPEN]
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(commandGroup(dispatcher, ONBOARDING_BASE_COMMAND)
                        .then(literal(TRY).requires(PermissionsME.command(ONBOARDING_BASE_COMMAND, TRY))
                        .then(literal(OPEN)
                        .executes(forPlayer(CommandOnboarding::tryOpen))
                        .then(argument(PLAYER, EntityArgumentType.player()).requires(PermissionsME.commandForOthers(ONBOARDING_BASE_COMMAND, TRY))
                        .executes(forPlayer(CommandOnboarding::tryOpen)))))));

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

        MutableText error = target.named()
                ? Text.translatable("command.%s.open_target.onboarding.error".formatted(MiddleEarth.MOD_ID), target.player().getName())
                : Text.translatable("command.%s.open.onboarding.error".formatted(MiddleEarth.MOD_ID));
        context.getSource().sendMessage(error.withColor(ColorsME.WARNING.color));
        return 0;
    }

    private static int sendScreen(ServerCommandSource source, CommandTarget target) {
        PacketForceOnboardingScreen.send(target.player());
        if(target.named())
            source.sendMessage(Text.translatable("command.%s.open_target.onboarding.success".formatted(MiddleEarth.MOD_ID), target.player().getName()).withColor(ColorsME.SUCCESS.color));
        return 1;
    }
}
