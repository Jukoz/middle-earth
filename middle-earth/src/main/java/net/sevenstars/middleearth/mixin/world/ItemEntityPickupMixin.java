package net.sevenstars.middleearth.mixin.world;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.features.world.event.WorldEventSources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// World Update pickup event, counting only the part that fit
@Mixin(ItemEntity.class)
public class ItemEntityPickupMixin {
    @Inject(method = "onPlayerCollision", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/entity/player/PlayerEntity;sendPickup(Lnet/minecraft/entity/Entity;I)V"))
    private void me$worldPickup(PlayerEntity player, CallbackInfo ci, @Local ItemStack stack, @Local Item item, @Local int before) {
        if (player instanceof ServerPlayerEntity serverPlayer)
            WorldEventSources.pickup(serverPlayer, item, before - stack.getCount());
    }
}
