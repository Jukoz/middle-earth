package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.commands.CommandTarget;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.permissions.PermissionsME;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import static net.sevenstars.middleearth.commands.CommandUtils.PLAYER;
import static net.sevenstars.middleearth.commands.CommandUtils.forPlayer;
import static net.sevenstars.middleearth.commands.CommandUtils.sendWarning;

public class CommandInformation {
    private static final String INFO_BASE_COMMAND = "info";

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        // [INFO]
        Command<ServerCommandSource> info = forPlayer(CommandInformation::getInfo);
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(literal(INFO_BASE_COMMAND).requires(PermissionsME.command(INFO_BASE_COMMAND))
                .then(argument(PLAYER, EntityArgumentType.player()).requires(PermissionsME.commandForOthers(INFO_BASE_COMMAND)) // With Player Target
                    .executes(info))
                .executes(info)));
    }

    private static int getInfo(CommandContext<ServerCommandSource> context, CommandTarget target) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = target.player();

        Race race = PlayerDataService.getPlayerRace(player);
        if(race != null)
            source.sendMessage(info("race", race.getFullName()));
        else if(target.named())
            sendWarning(source, target, "race.get.fail");

        Faction faction = PlayerDataService.getPlayerFaction(player);
        if(faction != null)
            source.sendMessage(info("faction", faction.getFullName()));
        else if(target.named())
            sendWarning(source, target, "get.faction.no_faction");

        if(target.named())
            return 1;

        SpawnData spawnData = PlayerDataService.getPlayerSpawnData(player);
        if(spawnData != null)
            source.sendMessage(info("spawn", spawnData.getFullName()));

        BlockPos origin = PlayerDataService.getOrigin(player);
        if(origin != null)
            source.sendMessage(info("origin", Text.translatable("flat_world_preset.minecraft.overworld"), origin.getX(), origin.getY(), origin.getZ()));
        return 1;
    }

    private static Text info(String key, Object... args) {
        return Text.translatable("command.%s.info.%s".formatted(MiddleEarth.MOD_ID, key), args);
    }
}
