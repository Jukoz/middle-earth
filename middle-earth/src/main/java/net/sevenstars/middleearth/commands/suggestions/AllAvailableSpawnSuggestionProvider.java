package net.sevenstars.middleearth.commands.suggestions;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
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
    public CompletableFuture<Suggestions> getSuggestions(CommandContext<ServerCommandSource> context, SuggestionsBuilder builder) {
        return SuggestionUtil.getCorrespondingIdentifiers(getAllSpawns(context), builder);
    }

    private static List<Identifier> getAllSpawns(CommandContext<ServerCommandSource> context) {
        ServerPlayerEntity targettedPlayer = null; // Null for command blocks
        try {
            targettedPlayer = EntityArgumentType.getPlayer(context, "player");  // Targeted player when the argument is there
        } catch (Exception e){ // There is no player argument in the command
            if(context.getSource().isExecutedByPlayer()){
                targettedPlayer = context.getSource().getPlayer(); // Source player when no player argument
            }
        }

        Faction currentSelectedFaction = null; // Null by default
        try {
            Identifier factionId = context.getArgument("faction_id", Identifier.class);
            currentSelectedFaction = FactionLookup.getFactionById(context.getSource().getWorld(), factionId);

        } catch (Exception e){ // There is no player argument in the command
            if(targettedPlayer != null){
                currentSelectedFaction = PlayerDataService.getPlayerFaction(targettedPlayer, targettedPlayer.getEntityWorld());
            }
        }

        if(currentSelectedFaction != null) {
            return FactionLookup.getSpawns(context.getSource().getWorld(), currentSelectedFaction).stream()
                    .map(SpawnData::getIdentifier).toList();
        }

        // Return all faction spawns
        List<Identifier> candidates = new ArrayList<>();
        List<Faction> allFactions = FactionLookup.getAllJoinableFaction(context.getSource().getWorld());
        for(Faction faction : allFactions){
            SpawnDataHandler spawnDataHandler = faction.getSpawnData();
            if(spawnDataHandler != null){
                candidates.addAll(spawnDataHandler.getAllSpawnIdentifiers());
            }
        }
        return candidates;
    }
}