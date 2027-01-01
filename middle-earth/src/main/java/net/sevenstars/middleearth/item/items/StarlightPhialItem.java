package net.sevenstars.middleearth.item.items;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.network.packets.server2client.PacketForceOnboardingScreen;
import net.sevenstars.middleearth.network.packets.server2client.PacketOpenOnboardingSelectionScreen;
import net.sevenstars.middleearth.network.packets.server2client.PacketOpenReturnConfirmationScreen;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

public class StarlightPhialItem extends Item {
    public StarlightPhialItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity player, Hand hand) {
        if(player instanceof ServerPlayerEntity serverPlayer)
            openScreen(serverPlayer);
        return ActionResult.SUCCESS;
    }

    private static void openScreen(ServerPlayerEntity player) {
        if(DimensionRegistryME.isInMiddleEarth(player.getEntityWorld())) {
            if(ServerConfigME.ENABLE_RETURN_TO_OVERWORLD)
                PacketOpenReturnConfirmationScreen.send(player);
        } else if(DimensionRegistryME.isInOverworld(player.getEntityWorld())) {
            if(PlayerDataService.playerPassedOnboarding(player))
                PacketOpenOnboardingSelectionScreen.send(player);
            else
                PacketForceOnboardingScreen.send(player);
        }
    }

    // Used up once the teleport it asked for has happened
    public static void consumeHeld(ServerPlayerEntity player) {
        ItemStack stack = player.getMainHandStack();
        if(stack.getItem() instanceof StarlightPhialItem)
            stack.decrementUnlessCreative(1, player);
    }
}
