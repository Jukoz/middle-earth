package net.sevenstars.middleearth.commands.suggestions;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.command.argument.IdentifierArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.commands.CommandUtils;
import net.sevenstars.middleearth.commands.custom.CommandFaction;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.FactionLookup;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnDataHandler;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class AllAvailableSpawnSuggestionProvider implements SuggestionProvider<ServerCommandSource> {
    @Override
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) throws CommandSyntaxException {
        return SuggestionUtil.getCorrespondingIdentifiers(getAllSpawns(context), builder);
    }

    private static List<Identifier> getAllSpawns(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        Faction faction = null;
        if(CommandUtils.hasArgument(context, CommandFaction.FACTION_ID)) {
            try {
                faction = FactionLookup.getFactionById(context.getSource().getWorld(), IdentifierArgumentType.getIdentifier(context, CommandFaction.FACTION_ID));
            } catch (FactionIdentifierException e) {
                return List.of();
            }
        } else {
            ServerPlayerEntity player = CommandUtils.hasArgument(context, CommandUtils.PLAYER)
                    ? EntityArgumentType.getPlayer(context, CommandUtils.PLAYER)
                    : context.getSource().getPlayer(); // Null for command blocks
            if(player != null)
                faction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        }

        if(faction != null) {
            return FactionLookup.getSpawns(context.getSource().getWorld(), faction).stream()
                    .map(SpawnData::getIdentifier).toList();
        }

        // Return all faction spawns
        List<Identifier> candidates = new ArrayList<>();
        List<Faction> allFactions = FactionLookup.getAllJoinableFaction(context.getSource().getWorld());
        for(Faction joinableFaction : allFactions){
            SpawnDataHandler spawnDataHandler = joinableFaction.getSpawnData();
            if(spawnDataHandler != null){
                candidates.addAll(spawnDataHandler.getAllSpawnIdentifiers());
            }
        }
        return candidates;
    }
}