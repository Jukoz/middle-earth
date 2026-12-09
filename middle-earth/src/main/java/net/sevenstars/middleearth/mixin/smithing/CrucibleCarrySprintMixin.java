package net.sevenstars.middleearth.mixin.smithing;

import net.minecraft.client.network.ClientPlayerEntity;
import net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No sprinting while carrying a crucible with something in it, by tongs or by hand. */
@Mixin(ClientPlayerEntity.class)
public class CrucibleCarrySprintMixin {
    @Inject(method = "isBlockedFromSprinting", at = @At("HEAD"), cancellable = true)
    private void middleearth$noSprintWithCrucible(CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity player = (ClientPlayerEntity) (Object) this;
        if (CrucibleTongsItem.carryingLoad(player.getMainHandStack())) {
            cir.setReturnValue(true);
        }
    }
}
