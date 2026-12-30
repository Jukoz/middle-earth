package net.sevenstars.middleearth.resources.persistent_datas;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.resources.StateSaverAndLoader;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.FactionLookup;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceLookup;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PlayerDataService {
    private static PlayerData getPlayerData(PlayerEntity player){
        return StateSaverAndLoader.getPlayerState(player);
    }

    public static void clearPlayerData(PlayerEntity player){
        PlayerData data = getPlayerData(player);
        data.assignNewRace(null);
        data.assignNewFactionInformation(null, null);
        data.assignNewOrigin(null);
    }
    // Not every faction has a spawn, playerPassedOnboarding wants both
    public static boolean hasFaction(PlayerEntity player){
        PlayerData playerData = getPlayerData(player);
        return playerData != null && playerData.getFaction() != null;
    }
    public static boolean playerPassedOnboarding(PlayerEntity player){
        PlayerData playerData = getPlayerData(player);
        if(playerData == null) return false;
        return !(playerData.getFaction() == null || playerData.getSpawn() == null);
    }
    public static Faction getPlayerFaction(PlayerEntity player, World world){
        PlayerData playerData = getPlayerData(player);
        if(playerData == null) return null;
        Identifier factionId = playerData.getFaction();
        if(factionId == null) return null;
        try{
            return FactionLookup.getFactionById(world, factionId);
        } catch (FactionIdentifierException exception){
            return null;
        }
    }
    public static boolean setNewFactionInformation(PlayerEntity player, World world, Identifier factionId, @Nullable Identifier spawnId){
        PlayerData playerData = getPlayerData(player);
        playerData.assignNewFactionInformation(factionId, spawnId);
        return true;
    }
    public static DispositionType getPlayerDisposition(PlayerEntity player, World world){
        Faction faction = getPlayerFaction(player, world);
        if(faction == null) return DispositionType.NEUTRAL;
        return faction.getDisposition();
    }
    public static Race getPlayerRace(PlayerEntity player, World world){
        PlayerData playerData = getPlayerData(player);
        if(playerData == null) return null;
        Identifier raceId = playerData.getRace();
        if(raceId == null) return null;
        try{
            return RaceLookup.getRace(world, raceId);
        } catch (Exception exception){
            return null;
        }
    }
    public static void setRace(PlayerEntity player, @Nullable Identifier raceId){
        getPlayerData(player).assignNewRace(raceId);
    }
    @Nullable
    public static SpawnData getPlayerSpawnData(PlayerEntity player, World world){
        if(getPlayerFaction(player, world) == null) return null;
        // Looked up in all factions, one without spawns keeps the spawn of an earlier faction
        return FactionLookup.findSpawn(world, getPlayerData(player).getSpawn());
    }
    public static boolean setSpawn(ServerPlayerEntity player, World world, Identifier spawnId) {
        Faction faction = getPlayerFaction(player, world);
        if(faction == null) return false;
        if(FactionLookup.getSpawns(world, faction).stream().anyMatch(spawn -> spawn.getIdentifier().equals(spawnId))){
            PlayerData data = getPlayerData(player);
            data.assignNewFactionInformation(faction.getId(), spawnId);

            if(DimensionRegistryME.isInMiddleEarth(player.getEntityWorld())){
                BlockPos spawnPos = getPlayerSpawnData(player, world).getBlockPos();
                DimensionRegistryME.setRespawnPoint(player, DimensionRegistryME.findFreeSpawnPos(player.getEntityWorld(), spawnPos));
            }
            return true;
        }
        return false;
    }
    public static boolean resetSpawn(ServerPlayerEntity player, World world) {
        Faction faction = getPlayerFaction(player, world);
        if(faction == null) return false;
        List<SpawnData> spawns = FactionLookup.getSpawns(world, faction);
        if(spawns.isEmpty()) return false;
        return setSpawn(player, world, spawns.getFirst().getIdentifier());
    }
    // Null when none was stored
    @Nullable
    public static BlockPos getOrigin(PlayerEntity player){
        return getPlayerData(player).getOriginPos();
    }
    public static BlockPos getOriginOrDefault(PlayerEntity player){
        BlockPos origin = getOrigin(player);
        return origin != null ? origin : getDefaultOrigin(player);
    }
    // Where returning to the overworld takes them
    public static void saveOrigin(ServerPlayerEntity player) {
        if(DimensionRegistryME.isInOverworld(player.getEntityWorld()))
            setOverworldOrigin(player, player.getBlockPos());
    }
    public static void setOverworldOrigin(ServerPlayerEntity player, BlockPos pos) {
        getPlayerData(player).assignNewOrigin(pos);
    }
    public static BlockPos resetOrigin(ServerPlayerEntity player) {
        BlockPos newOrigin = getDefaultOrigin(player);
        setOverworldOrigin(player, newOrigin);
        return newOrigin;
    }
    private static BlockPos getDefaultOrigin(PlayerEntity player){
        return player.getEntityWorld().getServer().getOverworld().getSpawnPoint().getPos();
    }
}
