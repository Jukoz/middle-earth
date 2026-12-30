package net.sevenstars.middleearth.resources.persistent_datas;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProperties;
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

public class PlayerDataService {
    private static PlayerData getPlayerData(PlayerEntity player){
        return StateSaverAndLoader.getPlayerState(player);
    }

    public static void clearPlayerData(PlayerEntity player){
        PlayerData data = getPlayerData(player);
        data.assignNewRace(null);
        data.assignNewFactionInformation(null, null);
    }
    // Not every faction has a spawn, playerPassedOnboarding wants both. A data pack can remove either
    public static boolean hasFaction(PlayerEntity player){
        return getPlayerFaction(player, player.getEntityWorld()) != null;
    }
    public static boolean playerPassedOnboarding(PlayerEntity player){
        return getPlayerSpawnData(player, player.getEntityWorld()) != null;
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
        ServerWorld overworld = player.getEntityWorld().getServer().getOverworld();
        WorldProperties.SpawnPoint worldSpawn = overworld.getSpawnPoint();
        if(worldSpawn.getDimension().equals(World.OVERWORLD))
            return worldSpawn.getPos();
        // Starts in the air, so a cave at that spot isn't used
        return DimensionRegistryME.findFreeSpawnPos(overworld, BlockPos.ORIGIN.withY(overworld.getTopYInclusive()));
    }
}
