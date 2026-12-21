package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.sevenstars.middleearth.perf.WearOnlySlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Skips the advancement checks for a wear-only change; see ScreenHandlerWearMixin
@Mixin(targets = "net.minecraft.server.network.ServerPlayerEntity$2")
public abstract class ServerPlayerSlotListenerMixin {
    @Inject(method = "onSlotUpdate", at = @At("HEAD"), cancellable = true)
    private void middleearth$skipWear(ScreenHandler handler, int slotId, ItemStack stack, CallbackInfo ci) {
        if (((WearOnlySlot) handler).middleearth$wearOnly()) ci.cancel();
    }
}
