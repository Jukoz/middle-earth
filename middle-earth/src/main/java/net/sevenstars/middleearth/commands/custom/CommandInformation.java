package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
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
import net.sevenstars.middleearth.commands.CommandTarget;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.utils.ColorsME;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import static net.sevenstars.middleearth.commands.CommandUtils.PLAYER;
import static net.sevenstars.middleearth.commands.CommandUtils.forPlayer;
import static net.sevenstars.middleearth.commands.CommandUtils.message;
import static net.sevenstars.middleearth.commands.CommandUtils.opLiteral;

public class CommandInformation {
    private static final String INFO_BASE_COMMAND = "info";

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        // [INFO]
        Command<ServerCommandSource> info = forPlayer(CommandInformation::getInfo);
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(opLiteral(INFO_BASE_COMMAND)
                .then(argument(PLAYER, EntityArgumentType.player()) // With Player Target
                    .executes(info))
                .executes(info)));
    }

    private static int getInfo(CommandContext<ServerCommandSource> context, CommandTarget target) {
        ServerCommandSource source = context.getSource();
        ServerPlayerEntity player = target.player();

        Race race = PlayerDataService.getPlayerRace(player, player.getEntityWorld());
        if(race != null)
            source.sendMessage(Text.translatable("command.%s.info.race".formatted(MiddleEarth.MOD_ID), race.getFullName()));
        else if(target.named())
            source.sendMessage(Text.translatable("command.%s.race.get.target.fail".formatted(MiddleEarth.MOD_ID), player.getName()).withColor(ColorsME.WARNING.color));

        Faction faction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        if(faction != null)
            source.sendMessage(Text.translatable("command.%s.info.faction".formatted(MiddleEarth.MOD_ID), faction.getFullName()));
        else if(target.named())
            source.sendMessage(message(ColorsME.WARNING, target, "get.faction.no_faction"));

        if(target.named())
            return 1;

        SpawnData spawnData = PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld());
        if(spawnData != null)
            source.sendMessage(Text.translatable("command.%s.info.spawn".formatted(MiddleEarth.MOD_ID), spawnData.getFullName()));

        BlockPos origin = PlayerDataService.getOrigin(player);
        if(origin != null) {
            source.sendMessage(Text.translatable("command.%s.info.origin".formatted(MiddleEarth.MOD_ID),
                    Text.translatable("flat_world_preset.minecraft.overworld"), origin.toShortString()));
        }
        return 1;
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> fabricClientCommandSourceCommandDispatcher, CommandRegistryAccess commandRegistryAccess) {
    }
}
