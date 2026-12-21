package net.sevenstars.middleearth.resources.datas.races;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.entity.appearance.PlayerAppearance;
import net.sevenstars.middleearth.resources.datas.attributes.AttributePool;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

public class RaceUtil {

    public static void updateRace(PlayerEntity player, Race race, boolean shouldHeal){
        Race previousRace = PlayerDataService.getPlayerRace(player, player.getEntityWorld());
        boolean havePreviousRace =  previousRace != null;
        boolean raceExists = race != null;

        // [RESET]
        if(havePreviousRace){
            previousRace.reverseAttributes(player);
            PlayerDataService.setRace(player, player.getEntityWorld(), null);
        }

        reset(player);

        // [SET]
        if(raceExists){
            PlayerDataService.setRace(player, player.getEntityWorld(), race.getId());
        }
        // A new race starts from a fresh roll of its own parts; the chosen height goes on after the race's attributes.
        boolean changed = havePreviousRace ? !raceExists || !previousRace.getId().equals(race.getId()) : raceExists;
        if(changed){
            PlayerAppearance.resetForRace(player, race);
        }
        PlayerAppearance.applyHeight(player);

        if(shouldHeal)
            player.heal(player.getMaxHealth());
    }


    public static RaceType getRaceType(PlayerEntity player){
        Race race = PlayerDataService.getPlayerRace(player, player.getEntityWorld());
        if(race != null)
            return race.getRaceType();
        else
            return null;
    }

    public static void initializeRace(ServerPlayerEntity player) {
        PlayerAppearance.migrateBeard(player);
        Race race = PlayerDataService.getPlayerRace(player, player.getEntityWorld());
        updateRace(player, race, false);
    }

    public static void reset(PlayerEntity player) {
        AttributePool.reverse(player);
    }
}
