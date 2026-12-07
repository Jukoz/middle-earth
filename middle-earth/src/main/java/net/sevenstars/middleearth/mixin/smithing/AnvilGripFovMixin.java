package net.sevenstars.middleearth.mixin.smithing;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.sevenstars.middleearth.features.smithing.client.AnvilGripClient;
import net.sevenstars.middleearth.features.smithing.client.PourClient;
import net.sevenstars.middleearth.features.smithing.client.StepIn;
import net.sevenstars.middleearth.features.smithing.client.TongsPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Grips and forge holds zero movement speed (AnvilGrip, ForgeHold), which vanilla would read as a slowdown and zoom in;
 * keep the view steady, also while StepIn walks the smith in (the pose only shows once the walk ends).
 */
@Mixin(AbstractClientPlayerEntity.class)
public class AnvilGripFovMixin {
    @Inject(method = "getFovMultiplier", at = @At("HEAD"), cancellable = true)
    private void middleearth$steadyGripFov(boolean firstPerson, float fovEffectScale, CallbackInfoReturnable<Float> cir) {
        PlayerEntity player = (PlayerEntity) (Object) this;
        boolean self = player == MinecraftClient.getInstance().player;
        if (self ? AnvilGripClient.gripping() || StepIn.walking() || PourClient.locked() : TongsPose.gripping(player) || TongsPose.heldForge(player) != null) {
            cir.setReturnValue(1.0F);
        }
    }
}
