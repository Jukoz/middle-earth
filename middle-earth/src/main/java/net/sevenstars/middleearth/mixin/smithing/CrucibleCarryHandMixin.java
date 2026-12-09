package net.sevenstars.middleearth.mixin.smithing;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.features.smithing.client.CrucibleCarryPose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person: both hands are on the crucible, so the off hand draws nothing of its own. */
@Mixin(HeldItemRenderer.class)
public class CrucibleCarryHandMixin {
    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"), cancellable = true)
    private void middleearth$hideOffHandWhileCarrying(AbstractClientPlayerEntity player, float tickProgress, float pitch, Hand hand,
                                                      float swingProgress, ItemStack item, float equipProgress, MatrixStack matrices,
                                                      OrderedRenderCommandQueue queue, int light, CallbackInfo ci) {
        if (hand == Hand.OFF_HAND && CrucibleCarryPose.carrying(player)) ci.cancel();
    }
}
