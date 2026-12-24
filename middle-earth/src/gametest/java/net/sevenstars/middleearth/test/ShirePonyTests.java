package net.sevenstars.middleearth.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.GameMode;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.wildlife.animals.ShirePonies;
import net.sevenstars.middleearth.features.wildlife.animals.ShirePonyEntity;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

import java.util.List;

// Shire ponies carry Hobbits and Dwarves only; Men and Elves are refused by the server whatever way they try to mount.
public class ShirePonyTests {
    @GameTest
    public void onlyHobbitsAndDwarvesRidePonies(TestContext context) {
        ServerWorld world = context.getWorld();
        for (String race : List.of("human", "elf", "hobbit", "dwarf")) {
            ShirePonyEntity pony = context.spawnEntity(ShirePonies.SHIRE_PONY, new BlockPos(1, 1, 1));
            pony.setTame(true);
            PlayerEntity player = context.createMockPlayer(GameMode.SURVIVAL);
            context.assertTrue(PlayerDataService.setRace(player, world, MiddleEarth.id(race)), "no race " + race);
            boolean fits = race.equals("hobbit") || race.equals("dwarf");
            context.assertTrue(player.startRiding(pony) == fits, race + (fits ? " could not ride" : " rode") + " a pony");
            player.stopRiding();
            pony.discard();
        }
        context.complete();
    }
}
