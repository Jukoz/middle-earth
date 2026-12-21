package net.sevenstars.middleearth.mixin.world;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.sevenstars.middleearth.features.world.event.WorldEventSources;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// World Update craft event, from every result slot
@Mixin(ItemStack.class)
public class ItemStackCraftMixin {
    @Inject(method = "onCraftByPlayer", at = @At("HEAD"))
    private void me$worldCraft(PlayerEntity player, int amount, CallbackInfo ci) {
        if (!player.getEntityWorld().isClient())
            WorldEventSources.crafted(player, (ItemStack) (Object) this, amount);
    }
}
