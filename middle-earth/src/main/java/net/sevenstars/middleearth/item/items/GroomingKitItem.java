package net.sevenstars.middleearth.item.items;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.appearance.PlayerAppearance;
import net.sevenstars.middleearth.network.packets.server2client.PacketOpenAppearanceScreen;
import net.sevenstars.middleearth.resources.datas.common.RaceType;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

import java.util.Set;

/**
 * A race's grooming kit (combs, shears, rings and the like in a roll): its race uses it to reopen the whole
 * customisation screen. It is kept, not used up, and does nothing for other races. The mirror works for everyone.
 */
public class GroomingKitItem extends Item {
    private final Set<RaceType> races;

    public GroomingKitItem(Settings settings, RaceType... races) {
        super(settings);
        this.races = Set.of(races);
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            return ActionResult.SUCCESS;
        }
        if (user instanceof ServerPlayerEntity player) {
            Race race = PlayerDataService.getPlayerRace(player, player.getEntityWorld());
            if (race == null || !races.contains(race.getRaceType())) {
                player.sendMessage(Text.translatable("item." + MiddleEarth.MOD_ID + ".grooming_kit.wrong_race"), true);
                return ActionResult.FAIL;
            }
            openFor(player, race);
            return ActionResult.SUCCESS;
        }
        return ActionResult.PASS;
    }

    /** Lets the player send one new look and opens the screen for their race (kits and the mirror). */
    public static void openFor(ServerPlayerEntity player, Race race) {
        PlayerAppearance.allowCustomising(player);
        ServerPlayNetworking.send(player, new PacketOpenAppearanceScreen(race.getId().toString()));
    }
}
