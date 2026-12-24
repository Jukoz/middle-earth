package net.sevenstars.middleearth.mixin.wildlife;

import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.sevenstars.middleearth.features.wildlife.saddlebags.Saddlebags;
import net.sevenstars.middleearth.features.wildlife.saddlebags.SaddlebagsClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Copies whether a mount wears saddlebags into its render state. */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererSaddlebagsMixin {
    @Inject(method = "updateRenderState(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/client/render/entity/state/LivingEntityRenderState;F)V", at = @At("TAIL"))
    private void middleEarth$saddlebags(LivingEntity entity, LivingEntityRenderState state, float tickProgress, CallbackInfo ci) {
        if (entity instanceof AbstractHorseEntity mount) state.setData(SaddlebagsClient.WORN, Saddlebags.isWorn(mount));
    }
}
