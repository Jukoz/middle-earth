package net.sevenstars.middleearth.resources.datas.races;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.resources.StateSaverAndLoader;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.resources.datas.attributes.AttributePool;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.jetbrains.annotations.Nullable;

public class RaceUtil {
    private static final String RESET_CLEARED_RACE = MiddleEarth.MOD_ID + ".reset_cleared_race";

    public static void updateRace(PlayerEntity player, @Nullable Race race){
        reset(player);
        PlayerDataService.setRace(player, race == null ? null : race.getId());
        if(race != null)
            applyAttributes(player, race);
        player.heal(player.getMaxHealth());
    }


    public static RaceType getRaceType(PlayerEntity player){
        Race race = PlayerDataService.getPlayerRace(player, player.getEntityWorld());
        if(race != null)
            return race.getRaceType();
        else
            return null;
    }

    public static void applyRace(ServerPlayerEntity player) {
        if(StateSaverAndLoader.getPlayerState(player).getRace() == null)
            return;
        reset(player);
        // Null when the race's datapack is missing, keep the stored id for when it returns
        Race race = PlayerDataService.getPlayerRace(player, player.getEntityWorld());
        if(race != null)
            applyAttributes(player, race);
        else // No way to tell which attributes it had changed
            AttributePool.resetBaseValues(player);
    }

    private static void applyAttributes(PlayerEntity player, Race race) {
        if(countsIn(player.getEntityWorld()))
            race.applyPlayerAttributes(player);
    }

    public static boolean countsIn(World world) {
        return ServerConfigME.ENABLE_KEEP_RACE_ON_DIMENSION_SWAP || DimensionRegistryME.isInMiddleEarth(world);
    }

    // Up to 1.1.0-1.21.11-xper, clearing a faction left the race's attributes on the player
    public static void resetClearedRace(ServerPlayerEntity player) {
        if(!player.addCommandTag(RESET_CLEARED_RACE))
            return;
        if(StateSaverAndLoader.getPlayerState(player).getRace() == null)
            reset(player);
    }

    public static void reset(PlayerEntity player) {
        for(Race race : RaceLookup.getAllRaces(player.getEntityWorld()))
            race.removePlayerAttributes(player);
    }
}
