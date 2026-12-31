package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.resources.StateSaverAndLoader;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerData;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.permissions.PermissionsME;
import net.sevenstars.middleearth.utils.ColorsME;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import static net.sevenstars.middleearth.commands.CommandUtils.PLAYER;

public class CommandInformation {
    private static final String INFO_BASE_COMMAND = "info";

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        // [INFO]
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(literal(INFO_BASE_COMMAND).requires(PermissionsME.command(INFO_BASE_COMMAND))
                .then(argument(PLAYER, EntityArgumentType.player()).requires(PermissionsME.commandForOthers(INFO_BASE_COMMAND)) // With Player Target
                    .executes(CommandInformation::getTargetInfo))
                .executes(CommandInformation::getInfo)));
    }

    private static int getInfo(CommandContext<ServerCommandSource> context) {
        if(!context.getSource().isExecutedByPlayer() || context.getSource().getPlayer() == null)
            return 1;

        ServerPlayerEntity source = context.getSource().getPlayer();

        PlayerData data = StateSaverAndLoader.getPlayerState(source);

        Race race =  PlayerDataService.getPlayerRace(source, source.getEntityWorld());
        if(race != null)
            source.sendMessage(Text.translatable("command.%s.info.race".formatted(MiddleEarth.MOD_ID), Text.translatable(race.getTranslatableKey())));

        Faction faction =  PlayerDataService.getPlayerFaction(source, source.getEntityWorld());
        if(faction != null)
            source.sendMessage(Text.translatable("command.%s.info.faction".formatted(MiddleEarth.MOD_ID), faction.getFullName()));

        SpawnData spawnData =  PlayerDataService.getPlayerSpawnData(source, source.getEntityWorld());
        if(spawnData != null){
            source.sendMessage(Text.translatable("command.%s.info.spawn".formatted(MiddleEarth.MOD_ID), spawnData.getFullName()));
        }

        BlockPos origin = PlayerDataService.getOrigin(source);
        if(origin != null){
            source.sendMessage(Text.translatable("command.%s.info.origin".formatted(MiddleEarth.MOD_ID), Text.translatable("flat_world_preset.minecraft.overworld"), origin.getX(), origin.getY(), origin.getZ()));
        }
        return 0;
    }

    private static int getTargetInfo(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity targettedPlayer = EntityArgumentType.getPlayer(context, PLAYER);

        PlayerData data = StateSaverAndLoader.getPlayerState(targettedPlayer);

        Race race =  PlayerDataService.getPlayerRace(targettedPlayer, targettedPlayer.getEntityWorld());
        if(race != null)
            context.getSource().sendMessage(Text.translatable("command.%s.info.race".formatted(MiddleEarth.MOD_ID), Text.translatable(race.getTranslatableKey())));
        else
            context.getSource().sendMessage(Text.translatable("command.%s.race.get.fail.player".formatted(MiddleEarth.MOD_ID), targettedPlayer.getName()).withColor(ColorsME.WARNING.color));

        Faction faction =  PlayerDataService.getPlayerFaction(targettedPlayer, targettedPlayer.getEntityWorld());
        if(faction != null)
            context.getSource().sendMessage(Text.translatable("command.%s.info.faction".formatted(MiddleEarth.MOD_ID), faction.getFullName()));
        else
            context.getSource().sendMessage(Text.translatable("command.%s.get.faction.no_faction.player".formatted(MiddleEarth.MOD_ID), targettedPlayer.getName()).withColor(ColorsME.WARNING.color));
        return 0;
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> fabricClientCommandSourceCommandDispatcher, CommandRegistryAccess commandRegistryAccess) {
    }
}
