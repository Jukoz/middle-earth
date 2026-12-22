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
        ServerPlayerEntity targetedPlayer = context.getSource().getPlayer();
        Identifier factionIdentifier = IdentifierArgumentType.getIdentifier(context, FACTION_ID);;
        if(targetedPlayer != null){
            Identifier spawnIdentifier = null;
            try{
                spawnIdentifier = IdentifierArgumentType.getIdentifier(context, SPAWN_ID);
            } catch (Exception ignored){
            }
            boolean success =  updateFactionFromCommand(targetedPlayer, context.getSource(), factionIdentifier, spawnIdentifier);
            if(success){
                return 1;
            }
        }

        return 0;
    }

    private static int forceTargetToJoinFaction(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        ServerPlayerEntity targetedPlayer = EntityArgumentType.getPlayer(context, PLAYER);
        Identifier factionIdentifier = IdentifierArgumentType.getIdentifier(context, FACTION_ID);
        Identifier spawnIdentifier = null;
        try{
            spawnIdentifier = IdentifierArgumentType.getIdentifier(context, SPAWN_ID);
        } catch (Exception ignored){
        }

        boolean success = updateFactionFromCommand(targetedPlayer, context.getSource(), factionIdentifier, spawnIdentifier);
        if(success){
            try{
                Faction faction = FactionLookup.getFactionById(context.getSource().getWorld(), factionIdentifier);
                if(context.getSource().isExecutedByPlayer()){
                    ServerPlayerEntity source = context.getSource().getPlayer();
                    MutableText sourceText = Text.translatable("command.%s.join.faction.join.success".formatted(MiddleEarth.MOD_ID), targetedPlayer.getName(), faction.getFullName());
                    source.sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
                }
            } catch (FactionIdentifierException e) {
                MiddleEarth.LOGGER.logDebugMsg("PlayerFactionPayload Id does not exist");
            }

            return 1;
        }
        return 0;
    }

    public static boolean updateFactionFromCommand(ServerPlayerEntity target, ServerCommandSource source, Identifier factionIdentifier, @Nullable Identifier spawnId) {
        Faction foundFaction = null;
        boolean commandOnSelf = source.isExecutedByPlayer() && source.getPlayer() == target;
        try {
            foundFaction = FactionLookup.getFactionById(source.getWorld(), factionIdentifier);
            FactionUtil.updateFaction(target, foundFaction, spawnId);
            return true;
        } catch (FactionIdentifierException e){
            MutableText errorMessage = Text.translatable(FactionIdentifierException.KEY, factionIdentifier.toString());
            source.sendMessage(errorMessage.withColor(ColorsME.ALERT.color));
            return false;
        } catch (IdenticalFactionException e){
            if(commandOnSelf){ // Player on himself
                MutableText errorMessage = Text.translatable(IdenticalFactionException.KEY_SOURCE, (foundFaction == null) ? factionIdentifier.toString() : foundFaction.getFullName());
                source.sendMessage(errorMessage.withColor(ColorsME.ALERT.color));
                return false;
            }  else { // Player on another target or Command block
                MutableText errorMessage = Text.translatable(IdenticalFactionException.KEY_TARGET, target.getName(), (foundFaction == null) ? factionIdentifier.toString() : foundFaction.getFullName());
                source.sendMessage(errorMessage.withColor(ColorsME.ALERT.color));
                return false;
            }
        } catch (SpawnIdentifierException e){
                MutableText errorMessage;
                if(spawnId != null){
                    errorMessage = Text.translatable(SpawnIdentifierException.KEY, spawnId.toString());
                } else {
                    errorMessage = Text.translatable("command.%s.fail".formatted(MiddleEarth.MOD_ID));
                }
                source.sendMessage(errorMessage.withColor(ColorsME.ALERT.color));
                return false;
        }
    }
}
