package net.sevenstars.middleearth.resources.persistent_datas;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.resources.StateSaverAndLoader;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.FactionLookup;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceLookup;
import org.jetbrains.annotations.Nullable;

public class PlayerDataService {
    private static PlayerData getPlayerData(PlayerEntity player){
        return StateSaverAndLoader.getPlayerState(player);
    }

    public static void clearPlayerData(ServerPlayerEntity player){
        PlayerData data = getPlayerData(player);
        data.assignNewRace(null);
        data.assignNewFactionInformation(null, null);
    }
    // Not every faction has a spawn, playerPassedOnboarding wants both. A data pack can remove either
    public static boolean hasFaction(ServerPlayerEntity player){
        return getPlayerFaction(player) != null;
    }
    public static boolean playerPassedOnboarding(ServerPlayerEntity player){
        return getPlayerSpawnData(player) != null;
    }
    public static Faction getPlayerFaction(PlayerEntity player){
        PlayerData playerData = getPlayerData(player);
        Identifier factionId = playerData.getFaction();
        if(factionId == null) return null;
        try{
            return FactionLookup.getFactionById(player.getEntityWorld(), factionId);
        } catch (FactionIdentifierException exception){
            return null;
        }
    }
    public static void setNewFactionInformation(ServerPlayerEntity player, Identifier factionId, @Nullable Identifier spawnId){
        getPlayerData(player).assignNewFactionInformation(factionId, spawnId);
    }
    public static DispositionType getPlayerDisposition(PlayerEntity player){
        Faction faction = getPlayerFaction(player);
        if(faction == null) return DispositionType.NEUTRAL;
        return faction.getDisposition();
    }
    public static Race getPlayerRace(PlayerEntity player){
        PlayerData playerData = getPlayerData(player);
        Identifier raceId = playerData.getRace();
        if(raceId == null) return null;
        try{
            return RaceLookup.getRace(player.getEntityWorld(), raceId);
        } catch (Exception exception){
            return null;
        }
    }
    public static void setRace(ServerPlayerEntity player, @Nullable Identifier raceId){
        getPlayerData(player).assignNewRace(raceId);
    }
    @Nullable
    public static SpawnData getPlayerSpawnData(ServerPlayerEntity player){
        if(getPlayerFaction(player) == null) return null;
        // Looked up in all factions, one without spawns keeps the spawn of an earlier faction
        return FactionLookup.findSpawn(player.getEntityWorld(), getPlayerData(player).getSpawn());
    }
    // Null when none was stored
    @Nullable
    public static BlockPos getOrigin(ServerPlayerEntity player){
        return getPlayerData(player).getOriginPos();
    }
    public static void setOverworldOrigin(ServerPlayerEntity player, BlockPos pos) {
        getPlayerData(player).assignNewOrigin(pos);
    }
}
