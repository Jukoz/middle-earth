package net.sevenstars.middleearth.resources.datas.races;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.resources.StateSaverAndLoader;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.resources.datas.attributes.AttributeRoll;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.jetbrains.annotations.Nullable;

public class RaceUtil {

    public static void updateRace(PlayerEntity player, @Nullable Race race){
        reset(player);
        PlayerDataService.setRace(player, race == null ? null : race.getId());
        if(race != null)
            AttributeRoll.apply(race.getBaseAttributes(), player);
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
        if(!DimensionRegistryME.isInMiddleEarth(player.getEntityWorld()) && !ServerConfigME.ENABLE_KEEP_RACE_ON_DIMENSION_SWAP)
            return;
        // Null when the race's datapack is missing, keep the stored id for when it returns
        Race race = PlayerDataService.getPlayerRace(player, player.getEntityWorld());
        if(race != null)
            AttributeRoll.apply(race.getBaseAttributes(), player);
    }

    public static void reset(PlayerEntity player) {
        AttributeRoll.resetBaseValues(player);
        for(Race race : RaceLookup.getAllRaces(player.getEntityWorld()))
            AttributeRoll.removeModifiers(race.getBaseAttributes(), player);
    }
}
