package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.BlockPosArgumentType;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
import net.minecraft.world.dimension.DimensionTypes;
import net.sevenstars.middleearth.commands.CommandUtils;
import net.sevenstars.middleearth.commands.suggestions.AllAvailableSpawnSuggestionProvider;
import net.sevenstars.middleearth.commands.suggestions.AllSpawnSuggestionProvider;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.utils.ColorsME;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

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
    private static final String PLAYER = "player";

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, CommandManager.RegistrationEnvironment registrationEnvironment) {
        register(dispatcher, GET, OVERWORLD, CommandSpawn::getOverworldSpawn);
        register(dispatcher, GET, MIDDLE_EARTH, CommandSpawn::getMiddleEarthSpawn);
        register(dispatcher, RESET, OVERWORLD, CommandSpawn::resetOverworldSpawn);
        register(dispatcher, RESET, MIDDLE_EARTH, CommandSpawn::resetMiddleEarthSpawn);
        register(dispatcher, TP, OVERWORLD, CommandSpawn::teleportToOverworldSpawn);
        register(dispatcher, TP, MIDDLE_EARTH, CommandSpawn::teleportToFactionSpawn);

        // [SET - OVERWORLD]
        CommandUtils.simpleCommand(dispatcher, SPAWN_BASE_COMMAND,
                literal(SET).then(literal(OVERWORLD).then(argument(OVERWORLD_COORD, BlockPosArgumentType.blockPos())
                        .executes(self(CommandSpawn::setOverworldSpawn)))),
                PLAYER, literal(SET).then(literal(OVERWORLD).then(argument(OVERWORLD_COORD, BlockPosArgumentType.blockPos())
                        .executes(target(CommandSpawn::setOverworldSpawn)))));

        // [SET - MIDDLE_EARTH]
        CommandUtils.simpleCommand(dispatcher, SPAWN_BASE_COMMAND,
                literal(SET).then(literal(MIDDLE_EARTH).then(argument(SPAWN_ID, IdentifierArgumentType.identifier())
                        .suggests(new AllAvailableSpawnSuggestionProvider())
                        .executes(self(CommandSpawn::setMiddleEarthSpawn)))),
                PLAYER, literal(SET).then(literal(MIDDLE_EARTH).then(argument(SPAWN_ID, IdentifierArgumentType.identifier())
                        .suggests(new AllAvailableSpawnSuggestionProvider())
                        .executes(target(CommandSpawn::setMiddleEarthSpawn)))));

        // [TP TO - SPAWN ID]
        CommandUtils.simpleCommand(dispatcher, TP,
                literal(TO).then(argument(SPAWN_ID, IdentifierArgumentType.identifier())
                        .suggests(new AllSpawnSuggestionProvider())
                        .executes(self(CommandSpawn::teleportToSpawn))),
                PLAYER, literal(TO).then(argument(SPAWN_ID, IdentifierArgumentType.identifier())
                        .suggests(new AllSpawnSuggestionProvider())
                        .executes(target(CommandSpawn::teleportToSpawn))));
    }

    // named is the player given in the command, null when it's about whoever ran it
    private interface SpawnAction {
        void run(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named);
    }

    private static void register(CommandDispatcher<ServerCommandSource> dispatcher, String action, String dimension, SpawnAction spawnAction) {
        CommandUtils.simpleCommand(dispatcher, SPAWN_BASE_COMMAND,
                literal(action).then(literal(dimension).executes(self(spawnAction))),
                PLAYER, literal(action).then(literal(dimension).executes(target(spawnAction))));
    }

    private static Command<ServerCommandSource> self(SpawnAction action) {
        return context -> {
            ServerPlayerEntity player = context.getSource().getPlayer();
            if(player != null)
                action.run(context, player, null);
            return 0;
        };
    }

    private static Command<ServerCommandSource> target(SpawnAction action) {
        return context -> {
            ServerPlayerEntity target = EntityArgumentType.getPlayer(context, PLAYER);
            action.run(context, target, target);
            return 0;
        };
    }

    // A named player hears about it too
    private static void sendChanged(ServerCommandSource source, @Nullable ServerPlayerEntity named, String action, String key, Object... args) {
        source.sendMessage(CommandUtils.message(ColorsME.SUCCESS, action, named, key, args));
        if(named != null)
            named.sendMessage(CommandUtils.message(ColorsME.SUCCESS, action, null, key, args));
    }

    private static Object[] describe(SpawnData spawn) {
        BlockPos pos = spawn.getBlockPos();
        return new Object[]{spawn.getFullName(), pos.getX(), pos.getY(), pos.getZ()};
    }

    // region Getters
    private static void getOverworldSpawn(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        BlockPos pos = PlayerDataService.getOriginAggregateOrDefault(player, player.getEntityWorld()).origin();
        context.getSource().sendMessage(CommandUtils.message(ColorsME.SUCCESS, GET, named, "spawn.overworld.success", pos.getX(), pos.getY(), pos.getZ()));
    }

    private static void getMiddleEarthSpawn(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        SpawnData spawn = PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld());
        context.getSource().sendMessage(spawn == null
                ? CommandUtils.message(ColorsME.WARNING, GET, named, "spawn.middle_earth.no_spawn")
                : CommandUtils.message(ColorsME.SUCCESS, GET, named, "spawn.middle_earth.success", describe(spawn)));
    }
    // endregion

    // region Setters
    private static void setOverworldSpawn(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        BlockPos pos = BlockPosArgumentType.getBlockPos(context, OVERWORLD_COORD);
        PlayerDataService.setOrigin(player, player.getEntityWorld(), DimensionTypes.OVERWORLD.getRegistry(), pos);
        if(DimensionRegistryME.isInOverworld(player.getEntityWorld()))
            player.setSpawnPoint(new ServerPlayerEntity.Respawn(WorldProperties.SpawnPoint.create(World.OVERWORLD, pos, 0, 0), true), true);
        sendChanged(context.getSource(), named, SET, "spawn.overworld.success", pos.getX(), pos.getY(), pos.getZ());
    }

    private static void setMiddleEarthSpawn(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        ServerCommandSource source = context.getSource();
        Identifier spawnId = IdentifierArgumentType.getIdentifier(context, SPAWN_ID);
        if(!PlayerDataService.playerPassedOnboarding(player))
            source.sendMessage(CommandUtils.message(ColorsME.WARNING, SET, named, "spawn.middle_earth.no_faction"));
        else if(!PlayerDataService.setSpawn(player, player.getEntityWorld(), spawnId))
            source.sendMessage(CommandUtils.message(ColorsME.WARNING, SET, null, "spawn.middle_earth.no_spawn_found", spawnId.toString()));
        else
            sendChanged(source, named, SET, "spawn.middle_earth.success", describe(PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld())));
    }
    // endregion

    // region Resets
    private static void resetOverworldSpawn(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        PlayerDataService.resetOrigin(player, player.getEntityWorld());
        BlockPos pos = PlayerDataService.getOriginAggregateOrDefault(player, player.getEntityWorld()).origin();
        sendChanged(context.getSource(), named, RESET, "spawn.overworld.success", pos.getX(), pos.getY(), pos.getZ());
    }

    private static void resetMiddleEarthSpawn(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        if(!PlayerDataService.playerPassedOnboarding(player))
            context.getSource().sendMessage(CommandUtils.message(ColorsME.WARNING, RESET, named, "spawn.middle_earth.no_faction"));
        else if(PlayerDataService.resetSpawn(player, player.getEntityWorld()))
            sendChanged(context.getSource(), named, RESET, "spawn.middle_earth.success", describe(PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld())));
    }
    // endregion

    // region Teleports
    private static void teleportToFactionSpawn(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        SpawnData spawn = FactionUtil.teleportToFactionSpawn(player);
        if(spawn == null)
            context.getSource().sendMessage(CommandUtils.message(ColorsME.WARNING, "teleport", named, "spawn.middle_earth.no_spawn"));
        else
            sendChanged(context.getSource(), named, "teleport", "spawn.middle_earth.success", describe(spawn));
    }

    private static void teleportToOverworldSpawn(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        if(!DimensionRegistryME.teleportPlayerToOverworld(player)) {
            context.getSource().sendMessage(CommandUtils.message(ColorsME.WARNING, "teleport", named, "spawn.overworld.error"));
            return;
        }
        BlockPos pos = player.getBlockPos();
        sendChanged(context.getSource(), named, "teleport", "spawn.overworld.success", pos.getX(), pos.getY(), pos.getZ());
    }

    private static void teleportToSpawn(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        Identifier spawnId = IdentifierArgumentType.getIdentifier(context, SPAWN_ID);
        Text spawnName = Text.translatable("spawn." + spawnId.toTranslationKey());
        if(!FactionUtil.forceTeleportToSpawnMiddleEarthId(player, spawnId)) {
            context.getSource().sendMessage(CommandUtils.message(ColorsME.WARNING, "teleport", named, "to.spawn.middle_earth.error", spawnName));
            return;
        }
        BlockPos pos = FactionUtil.getSpawnBlockPos(context.getSource().getWorld(), spawnId);
        sendChanged(context.getSource(), named, "teleport", "to.spawn.middle_earth.success", spawnName, pos.getX(), pos.getY(), pos.getZ());
    }
    // endregion
}
