package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import net.sevenstars.middleearth.commands.CommandTarget;
import net.sevenstars.middleearth.commands.suggestions.AllAvailableSpawnSuggestionProvider;
import net.sevenstars.middleearth.commands.suggestions.AllSpawnSuggestionProvider;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnDataHandler;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.utils.ColorsME;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;
import static net.sevenstars.middleearth.commands.CommandUtils.forPlayer;
import static net.sevenstars.middleearth.commands.CommandUtils.ifAlive;
import static net.sevenstars.middleearth.commands.CommandUtils.message;
import static net.sevenstars.middleearth.commands.CommandUtils.playerCommand;

public class CommandSpawn {
    private static final String SPAWN_BASE_COMMAND = "spawn";
    private static final String SET = "set";
    private static final String OVERWORLD = "overworld";
    private static final String MIDDLE_EARTH = "middle_earth";
    private static final String OVERWORLD_COORD = "overworld_blockpos";
    private static final String GET = "get";
    private static final String TP = "tp";
    private static final String TO = "to";
    private static final String RESET = "reset";
    private static final String SPAWN_ID = "spawn_id";

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        playerCommand(dispatcher, SPAWN_BASE_COMMAND, literal(GET)
                .then(literal(OVERWORLD).executes(forPlayer(CommandSpawn::getOverworldSpawn)))
                .then(literal(MIDDLE_EARTH).executes(forPlayer(CommandSpawn::getMiddleEarthSpawn))));

        playerCommand(dispatcher, SPAWN_BASE_COMMAND, literal(SET)
                .then(literal(OVERWORLD).then(argument(OVERWORLD_COORD, BlockPosArgumentType.blockPos())
                        .executes(forPlayer(CommandSpawn::setOverworldSpawn))))
                .then(literal(MIDDLE_EARTH).then(argument(SPAWN_ID, IdentifierArgumentType.identifier())
                        .suggests(new AllAvailableSpawnSuggestionProvider())
                        .executes(forPlayer(CommandSpawn::setMiddleEarthSpawn)))));

        playerCommand(dispatcher, SPAWN_BASE_COMMAND, literal(RESET)
                .then(literal(OVERWORLD).executes(forPlayer(CommandSpawn::resetOverworldSpawn)))
                .then(literal(MIDDLE_EARTH).executes(forPlayer(CommandSpawn::resetMiddleEarthSpawn))));

        playerCommand(dispatcher, SPAWN_BASE_COMMAND, literal(TP)
                .then(literal(OVERWORLD).executes(forPlayer(ifAlive(CommandSpawn::teleportToOverworldSpawn))))
                .then(literal(MIDDLE_EARTH).executes(forPlayer(ifAlive(CommandSpawn::teleportToFactionSpawn)))));

        // [TP TO - SPAWN ID]
        playerCommand(dispatcher, TP, literal(TO)
                .then(argument(SPAWN_ID, IdentifierArgumentType.identifier())
                        .suggests(new AllSpawnSuggestionProvider())
                        .executes(forPlayer(ifAlive(CommandSpawn::teleportToSpawn)))));
    }

    // A named player hears about it too
    private static int sendChanged(ServerCommandSource source, CommandTarget target, String key, Object... args) {
        source.sendMessage(message(ColorsME.SUCCESS, target, key, args));
        if(target.named())
            target.player().sendMessage(message(ColorsME.SUCCESS, new CommandTarget(target.player(), false), key, args));
        return 1;
    }

    static int sendSpawnSet(ServerCommandSource source, CommandTarget target) {
        SpawnData spawn = PlayerDataService.getPlayerSpawnData(target.player(), target.player().getEntityWorld());
        return sendSpawnChanged(source, target, "set.spawn.middle_earth.success", spawn.getFullName(), spawn.getBlockPos());
    }

    private static int sendWarning(ServerCommandSource source, CommandTarget target, String key, Object... args) {
        source.sendMessage(message(ColorsME.WARNING, target, key, args));
        return 0;
    }

    private static int sendSpawnChanged(ServerCommandSource source, CommandTarget target, String key, Text name, BlockPos pos) {
        return sendChanged(source, target, key, name, pos.getX(), pos.getY(), pos.getZ());
    }

    // region Getters
    private static int getOverworldSpawn(CommandContext<ServerCommandSource> context, CommandTarget target) {
        BlockPos pos = PlayerDataService.getOriginOrDefault(target.player());
        context.getSource().sendMessage(message(ColorsME.SUCCESS, target, "get.spawn.overworld.success", pos.getX(), pos.getY(), pos.getZ()));
        return 1;
    }

    private static int getMiddleEarthSpawn(CommandContext<ServerCommandSource> context, CommandTarget target) {
        SpawnData spawn = PlayerDataService.getPlayerSpawnData(target.player(), target.player().getEntityWorld());
        if(spawn == null)
            return sendWarning(context.getSource(), target, "get.spawn.middle_earth.no_spawn");
        BlockPos pos = spawn.getBlockPos();
        context.getSource().sendMessage(message(ColorsME.SUCCESS, target, "get.spawn.middle_earth.success", spawn.getFullName(), pos.getX(), pos.getY(), pos.getZ()));
        return 1;
    }
    // endregion

    // region Setters
    private static int setOverworldSpawn(CommandContext<ServerCommandSource> context, CommandTarget target) {
        ServerPlayerEntity player = target.player();
        BlockPos pos = BlockPosArgumentType.getBlockPos(context, OVERWORLD_COORD);
        PlayerDataService.setOverworldOrigin(player, pos);
        if(DimensionRegistryME.isInOverworld(player.getEntityWorld()))
            player.setSpawnPoint(new ServerPlayerEntity.Respawn(WorldProperties.SpawnPoint.create(World.OVERWORLD, pos, 0, 0), true), true);
        return sendChanged(context.getSource(), target, "set.spawn.overworld.success", pos.getX(), pos.getY(), pos.getZ());
    }

    private static int setMiddleEarthSpawn(CommandContext<ServerCommandSource> context, CommandTarget target) {
        ServerPlayerEntity player = target.player();
        Identifier spawnId = IdentifierArgumentType.getIdentifier(context, SPAWN_ID);
        if(!PlayerDataService.hasFaction(player))
            return sendWarning(context.getSource(), target, "set.spawn.middle_earth.no_faction");
        if(!FactionUtil.setSpawn(player, spawnId))
            return sendWarning(context.getSource(), new CommandTarget(player, false), "set.spawn.middle_earth.no_spawn_found", spawnId.toString());
        return sendSpawnSet(context.getSource(), target);
    }
    // endregion

    // region Resets
    private static int resetOverworldSpawn(CommandContext<ServerCommandSource> context, CommandTarget target) {
        BlockPos pos = PlayerDataService.resetOrigin(target.player());
        if(DimensionRegistryME.hasForcedRespawnIn(target.player(), World.OVERWORLD))
            target.player().setSpawnPoint(null, false);
        return sendChanged(context.getSource(), target, "reset.spawn.overworld.success", pos.getX(), pos.getY(), pos.getZ());
    }

    private static int resetMiddleEarthSpawn(CommandContext<ServerCommandSource> context, CommandTarget target) {
        ServerPlayerEntity player = target.player();
        if(!PlayerDataService.hasFaction(player))
            return sendWarning(context.getSource(), target, "reset.spawn.middle_earth.no_faction");
        if(!FactionUtil.resetSpawn(player))
            return sendWarning(context.getSource(), target, "reset.spawn.middle_earth.no_spawn");
        SpawnData spawn = PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld());
        return sendSpawnChanged(context.getSource(), target, "reset.spawn.middle_earth.success", spawn.getFullName(), spawn.getBlockPos());
    }
    // endregion

    // region Teleports
    private static int teleportToFactionSpawn(CommandContext<ServerCommandSource> context, CommandTarget target) {
        ServerPlayerEntity player = target.player();
        SpawnData spawn = PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld());
        if(spawn == null)
            return sendWarning(context.getSource(), target, "teleport.spawn.middle_earth.no_spawn");
        BlockPos landing = FactionUtil.teleportToSpawn(player, spawn.getBlockPos());
        return sendSpawnChanged(context.getSource(), target, "teleport.spawn.middle_earth.success", spawn.getFullName(), landing);
    }

    private static int teleportToOverworldSpawn(CommandContext<ServerCommandSource> context, CommandTarget target) {
        DimensionRegistryME.teleportPlayerToOverworld(target.player());
        BlockPos pos = target.player().getBlockPos();
        return sendChanged(context.getSource(), target, "teleport.spawn.overworld.success", pos.getX(), pos.getY(), pos.getZ());
    }

    private static int teleportToSpawn(CommandContext<ServerCommandSource> context, CommandTarget target) {
        Identifier spawnId = IdentifierArgumentType.getIdentifier(context, SPAWN_ID);
        BlockPos landing = FactionUtil.forceTeleportToSpawnMiddleEarthId(target.player(), spawnId);
        if(landing == null)
            return sendWarning(context.getSource(), target, "teleport.to.spawn.middle_earth.error", spawnId.toString());
        return sendSpawnChanged(context.getSource(), target, "teleport.to.spawn.middle_earth.success", Text.translatable(SpawnDataHandler.getTranslatableKey(spawnId)), landing);
    }
    // endregion
}
