package net.sevenstars.middleearth.item.items;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.network.packets.client2server.PacketOnboardingRequest;

public class StarlightPhialItem extends Item {
    public StarlightPhialItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(World world, PlayerEntity player, Hand hand) {
        if(world.isClient()){
            ClientPlayNetworking.send(new PacketOnboardingRequest());
        }
        return ActionResult.SUCCESS;
    }

    public static boolean canTravelFrom(ServerPlayerEntity player, RegistryKey<World> world) {
        return !player.isDead() && player.getEntityWorld().getRegistryKey().equals(world) && player.isHolding(ResourceItemsME.STARLIGHT_PHIAL);
    }

    public static void refuseTravel(ServerPlayerEntity player) {
        player.sendMessage(Text.translatable("event.%s.phial.refused.travel".formatted(MiddleEarth.MOD_ID)));
    }

    // From whichever hand holds it, free in creative
    public static void consumeHeld(PlayerEntity player) {
        for(Hand hand : Hand.values()) {
            ItemStack stack = player.getStackInHand(hand);
            if(stack.getItem() instanceof StarlightPhialItem) {
                stack.decrementUnlessCreative(1, player);
                return;
            }
        }
    }
}
