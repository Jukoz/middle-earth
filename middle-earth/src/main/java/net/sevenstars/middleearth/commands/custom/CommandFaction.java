package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.item.ItemStack;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.commands.CommandTarget;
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
import net.sevenstars.middleearth.permissions.PermissionsME;
import net.sevenstars.middleearth.utils.ColorsME;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.server.command.CommandManager.*;
import static net.sevenstars.middleearth.commands.CommandUtils.commandGroup;
import static net.sevenstars.middleearth.commands.CommandUtils.forPlayer;
import static net.sevenstars.middleearth.commands.CommandUtils.message;
import static net.sevenstars.middleearth.commands.CommandUtils.playerCommand;

public class CommandFaction {
    public static String FACTION_BASE_COMMAND = "faction";
    private static final String JOIN = "join";
    private static final String GET = "get";
    private static final String CLEAR = "clear";
    private static final String FACTION_ID = "faction_id";
    private static final String SPAWN_ID = "spawn_id";
    private static final String BANNER = "banner";

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess commandRegistryAccess, RegistrationEnvironment registrationEnvironment) {
        // [GET]
        playerCommand(dispatcher, FACTION_BASE_COMMAND, literal(GET).executes(forPlayer(CommandFaction::getFaction)));

        // [CLEAR]
        playerCommand(dispatcher, FACTION_BASE_COMMAND, literal(CLEAR).executes(forPlayer(CommandFaction::clearFaction)));

        // [JOIN + optional SPAWN]
        playerCommand(dispatcher, FACTION_BASE_COMMAND, literal(JOIN)
                .then(argument(FACTION_ID, IdentifierArgumentType.identifier())
                        .suggests(new FactionSuggestionProvider())
                        .executes(forPlayer((context, target) -> joinFaction(context, target, null)))
                        .then(argument(SPAWN_ID, IdentifierArgumentType.identifier())
                                .suggests(new AllAvailableSpawnSuggestionProvider())
                                .executes(forPlayer((context, target) -> joinFaction(context, target, IdentifierArgumentType.getIdentifier(context, SPAWN_ID)))))));

        // [GET BANNER]
        dispatcher.register(literal(CommandRegistryME.BASE_COMMAND)
                .then(commandGroup(dispatcher, FACTION_BASE_COMMAND)
                    .then(literal(BANNER).requires(PermissionsME.command(FACTION_BASE_COMMAND, BANNER))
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
                ItemStack banner = faction.getBannerItem(source.getEntityWorld().getRegistryManager());
                if(banner.isEmpty()){
                    return bannerError(source, "fail_error", factionIdentifier);
                }
                source.giveOrDropStack(banner);
                MutableText sourceText = Text.translatable("command.%s.faction.banner.success".formatted(MiddleEarth.MOD_ID), faction.getFullName().formatted(Formatting.GOLD));
                source.sendMessage(sourceText.withColor(ColorsME.SUCCESS.color));
            } catch (FactionIdentifierException e){
                return bannerError(source, "fail_id", factionIdentifier);
            } catch (Exception e){
                return bannerError(source, "fail_error", factionIdentifier);
            }
        }
        return 1;
    }

    private static int bannerError(ServerPlayerEntity source, String key, Identifier factionId) {
        MutableText sourceText = Text.translatable("command.%s.faction.banner.%s".formatted(MiddleEarth.MOD_ID, key), Text.of(factionId.toString()));
        source.sendMessage(sourceText.withColor(ColorsME.ALERT.color));
        return 0;
    }

    private static int getFaction(CommandContext<ServerCommandSource> context, CommandTarget target) {
        Faction faction = PlayerDataService.getPlayerFaction(target.player(), target.player().getEntityWorld());
        if(faction == null) {
            context.getSource().sendMessage(message(ColorsME.WARNING, target, "get.faction.no_faction"));
            return 0;
        }
        context.getSource().sendMessage(message(ColorsME.SUCCESS, target, "get.faction.success", faction.getFullName()));
        return 1;
    }

    private static int clearFaction(CommandContext<ServerCommandSource> context, CommandTarget target) {
        try {
            FactionUtil.clearFaction(target.player());
            context.getSource().sendMessage(message(ColorsME.SUCCESS, target, "clear.faction.success"));
            return 1;
        } catch (NoFactionException e) {
            return sendError(context.getSource(), target.named()
                    ? Text.translatable(NoFactionException.KEY_TARGET, target.player().getName())
                    : Text.translatable(NoFactionException.KEY_SOURCE));
        }
    }

    private static int joinFaction(CommandContext<ServerCommandSource> context, CommandTarget target, @Nullable Identifier spawnId) {
        ServerCommandSource source = context.getSource();
        Identifier factionId = IdentifierArgumentType.getIdentifier(context, FACTION_ID);
        try {
            Faction faction = FactionLookup.getFactionById(source.getWorld(), factionId);
            if(FactionUtil.isInFaction(target.player(), faction))
                return changeSpawn(source, target.player(), faction, spawnId);

            FactionUtil.joinFaction(target.player(), faction, spawnId);
            if(target.named())
                source.sendMessage(Text.translatable("command.%s.join.faction.join.success".formatted(MiddleEarth.MOD_ID), target.player().getName(), faction.getFullName()).withColor(ColorsME.SUCCESS.color));
            return 1;
        } catch (FactionIdentifierException e) {
            return sendError(source, Text.translatable(FactionIdentifierException.KEY, factionId.toString()));
        } catch (SpawnIdentifierException e) {
            return sendError(source, Text.translatable(SpawnIdentifierException.KEY, spawnId.toString()));
        }
    }

    // Joining shows a title, a new spawn doesn't
    private static int changeSpawn(ServerCommandSource source, ServerPlayerEntity player, Faction faction, @Nullable Identifier spawnId) throws SpawnIdentifierException {
        // Naming yourself reads the same as naming nobody
        CommandTarget target = new CommandTarget(player, source.getPlayer() != player);
        try {
            FactionUtil.changeSpawn(player, spawnId);
            return CommandSpawn.sendSpawnSet(source, target);
        } catch (IdenticalFactionException e) {
            return sendError(source, target.named()
                    ? Text.translatable(IdenticalFactionException.KEY_TARGET, player.getName(), faction.getFullName())
                    : Text.translatable(IdenticalFactionException.KEY_SOURCE, faction.getFullName()));
        }
    }

    private static int sendError(ServerCommandSource source, MutableText error) {
        source.sendMessage(error.withColor(ColorsME.ALERT.color));
        return 0;
    }
}
