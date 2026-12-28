package net.sevenstars.middleearth.item.items;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.network.packets.server2client.PacketOnboardingResult;
import net.sevenstars.middleearth.resources.datas.attributes.AttributePoolElement;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;

public class StarlightPhialItem extends Item {
    public StarlightPhialItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity player, Hand hand) {
        if(player instanceof ServerPlayerEntity serverPlayer){
            ServerPlayNetworking.send(serverPlayer, new PacketOnboardingResult(
                    PlayerDataService.playerPassedOnboarding(serverPlayer),
                    FactionUtil.canReset(serverPlayer),
                    ServerConfigME.ENABLE_RETURN_TO_OVERWORLD,
                    ServerConfigME.DELAY_ON_TELEPORT_CONFIRMATION,
                    AttributePoolElement.listFromPlayer(serverPlayer)));
        }
        return ActionResult.SUCCESS;
    }
}
