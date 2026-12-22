package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.command.CommandManager;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandUtils;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.commands.suggestions.AllAvailableSpawnSuggestionProvider;
import net.sevenstars.middleearth.commands.suggestions.FactionSuggestionProvider;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.exceptions.IdenticalFactionException;
import net.sevenstars.middleearth.exceptions.NoFactionException;
import net.sevenstars.middleearth.exceptions.SpawnIdentifierException;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.FactionLookup;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.utils.ColorsME;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.server.command.CommandManager.*;

public class CommandFaction {
    public static String FACTION_BASE_COMMAND = "faction";
    private static final String JOIN = "join";
    private static final String GET = "get";
    private static final String CLEAR = "clear";
    private static final String FACTION_ID = "faction_id";
    private static final String SPAWN_ID = "spawn_id";
    private static final String PLAYER = "player";
    private static final String BANNER = "banner";

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, RegistrationEnvironment registrationEnvironment) {
        // [GET]
        CommandUtils.simpleCommand(dispatcher, FACTION_BASE_COMMAND, literal(GET) // With Player Target
        .executes(CommandFaction::getFaction), PLAYER, literal(GET) // With Player Target
        .executes(CommandFaction::getTargetFaction));

        // [CLEAR]
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK)) // Require OP
                .then(literal(FACTION_BASE_COMMAND)
                .then(argument(PLAYER, EntityArgumentType.player())
                    .then(literal(CLEAR) // With Player Target
                    .executes(CommandFaction::clearTargetFaction))))
                .then(literal(FACTION_BASE_COMMAND)
                .then(literal(CLEAR) // Without Target
                .executes(CommandFaction::clearFaction))));

        // [JOIN]
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK)) // Require OP
                .then(literal(FACTION_BASE_COMMAND)
                .then(argument(PLAYER, EntityArgumentType.player())
                    .then(literal(JOIN) // With Player Target
                    .then(argument(FACTION_ID, IdentifierArgumentType.identifier())
                    .suggests(new FactionSuggestionProvider())
                    .executes(CommandFaction::forceTargetToJoinFaction))))
                .then(literal(JOIN) // Without Target
                .then(argument(FACTION_ID, IdentifierArgumentType.identifier())
                .suggests(new FactionSuggestionProvider())
                .executes(CommandFaction::joinFaction)))));

        // [JOIN + SET SPAWN]
        dispatcher.register((literal(CommandRegistryME.BASE_COMMAND)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))) // Require OP
                .then((literal(FACTION_BASE_COMMAND))
                    .then(argument(PLAYER, EntityArgumentType.player())
                        .then((literal(JOIN) // With Player Target
                        .then(argument(FACTION_ID, IdentifierArgumentType.identifier())
                        .suggests(new FactionSuggestionProvider())
                        .then(argument(SPAWN_ID, IdentifierArgumentType.identifier())
                        .suggests(new AllAvailableSpawnSuggestionProvider())
                        .executes(CommandFaction::forceTargetToJoinFaction))))))

                    .then((literal(JOIN)) // No Player Target
                    .then(argument(FACTION_ID, IdentifierArgumentType.identifier())
                    .suggests(new FactionSuggestionProvider())
                    .then(argument(SPAWN_ID, IdentifierArgumentType.identifier())
                    .suggests(new AllAvailableSpawnSuggestionProvider())
                    .executes(CommandFaction::joinFaction))))));

        // [GET BANNER]
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK)) // Require OP
                .then(literal(FACTION_BASE_COMMAND)
                    .then(literal(BANNER)
                    .then(argument(FACTION_ID, IdentifierArgumentType.identifier())
                    .suggests(new FactionSuggestionProvider())
                    .executes(CommandFaction::getBanner)))));
    }

    private static int getBanner(CommandContext<ServerCommandSource> context) {
        if(context.getSource().isExecutedByPlayer()) {
            ServerPlayerEntity source = context.getSource().getPlayer();
            Identifier factionIdentifier = IdentifierArgumentType.getIdentifier(context, FACTION_ID);;

            try{
                Faction faction = FactionLookup.getFactionById(source.getEntityWorld(), factionIdentifier);
                source.giveItemStack(faction.getBannerItem(source.getEntityWorld().getRegistryManager()));
                MutableText sourceText = Text.translatable("command.%s.faction.banner.success".formatted(MiddleEarth.MOD_ID), faction.getFullName().formatted(Formatting.GOLD));
                source.sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
            } catch (FactionIdentifierException e){
                MutableText sourceText = Text.translatable("command.%s.faction.banner.fail_id".formatted(MiddleEarth.MOD_ID), Text.of(factionIdentifier.toString()));
                source.sendMessage(sourceText.withColor(ColorsME.ALERT.color));
                return 0;
            } catch (Exception e){
                MutableText sourceText = Text.translatable("command.%s.faction.banner.fail_error".formatted(MiddleEarth.MOD_ID), Text.of(factionIdentifier.toString()));
                source.sendMessage(sourceText.withColor(ColorsME.ALERT.color));
                return 0;
            }
        }
        return 1;
    }

    private static int getFaction(CommandContext<ServerCommandSource> context) {
        ServerPlayerEntity player = context.getSource().getPlayer();
        return player == null ? 0 : sendFaction(context.getSource(), player, null);
    }

    private static int getTargetFaction(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity target = EntityArgumentType.getPlayer(context, PLAYER);
        return sendFaction(context.getSource(), target, target);
    }

    private static int sendFaction(ServerCommandSource source, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        Faction faction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        source.sendMessage(faction == null
                ? CommandUtils.message(ColorsME.WARNING, GET, named, "faction.no_faction")
                : CommandUtils.message(ColorsME.SUCCESS, GET, named, "faction.success", faction.getFullName()));
        return 0;
    }

    private static int clearFaction(CommandContext<ServerCommandSource> context) {
        ServerPlayerEntity player = context.getSource().getPlayer();
        return player == null ? 0 : clearFaction(context.getSource(), player, null);
    }

    private static int clearTargetFaction(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity target = EntityArgumentType.getPlayer(context, PLAYER);
        return clearFaction(context.getSource(), target, target);
    }

    private static int clearFaction(ServerCommandSource source, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        try {
            FactionUtil.clearFaction(player);
            source.sendMessage(CommandUtils.message(ColorsME.SUCCESS, CLEAR, named, "faction.success"));
            return 1;
        } catch (NoFactionException e) {
            MutableText text = named == null ? Text.translatable(NoFactionException.KEY_SOURCE) : Text.translatable(NoFactionException.KEY_TARGET, named.getName());
            source.sendMessage(text.withColor(ColorsME.ALERT.color));
            return 0;
        }
    }

    private static int joinFaction(CommandContext<ServerCommandSource> context) {
        ServerPlayerEntity player = context.getSource().getPlayer();
        return player == null ? 0 : joinFaction(context, player, null);
    }

    private static int forceTargetToJoinFaction(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity target = EntityArgumentType.getPlayer(context, PLAYER);
        return joinFaction(context, target, target);
    }

    private static int joinFaction(CommandContext<ServerCommandSource> context, ServerPlayerEntity player, @Nullable ServerPlayerEntity named) {
        ServerCommandSource source = context.getSource();
        Identifier factionId = IdentifierArgumentType.getIdentifier(context, FACTION_ID);
        Identifier spawnId = getSpawnId(context);
        // Naming yourself reads the same as naming nobody
        ServerPlayerEntity other = source.getPlayer() == player ? null : player;
        MutableText error;
        try {
            Faction faction = FactionLookup.getFactionById(source.getWorld(), factionId);
            Faction previousFaction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
            try {
                FactionUtil.updateFaction(player, faction, spawnId);
                if(faction.equals(previousFaction)) {
                    // Joining shows a title, a new spawn doesn't
                    SpawnData spawn = PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld());
                    BlockPos pos = spawn.getBlockPos();
                    source.sendMessage(CommandUtils.message(ColorsME.SUCCESS, "set", other, "spawn.middle_earth.success", spawn.getFullName(), pos.getX(), pos.getY(), pos.getZ()));
                } else if(named != null && source.isExecutedByPlayer()) {
                    source.sendMessage(Text.translatable("command.%s.join.faction.join.success".formatted(MiddleEarth.MOD_ID), named.getName(), faction.getFullName()).withColor(ColorsME.SUCCESS.color));
                }
                return 1;
            } catch (IdenticalFactionException e) {
                error = other == null
                        ? Text.translatable(IdenticalFactionException.KEY_SOURCE, faction.getFullName())
                        : Text.translatable(IdenticalFactionException.KEY_TARGET, other.getName(), faction.getFullName());
            }
        } catch (FactionIdentifierException e) {
            error = Text.translatable(FactionIdentifierException.KEY, factionId.toString());
        } catch (SpawnIdentifierException e) {
            error = spawnId != null
                    ? Text.translatable(SpawnIdentifierException.KEY, spawnId.toString())
                    : Text.translatable("command.%s.fail".formatted(MiddleEarth.MOD_ID));
        }
        source.sendMessage(error.withColor(ColorsME.ALERT.color));
        return 0;
    }

    // Only one of the two join commands has the argument
    @Nullable
    private static Identifier getSpawnId(CommandContext<ServerCommandSource> context) {
        try {
            return IdentifierArgumentType.getIdentifier(context, SPAWN_ID);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
