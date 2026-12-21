package net.sevenstars.middleearth.mixin.client;

import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.sevenstars.middleearth.client.appearance.AppearanceClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player drawn from NPC layers has no skin drawn under them (AppearanceFeatureRenderer draws the layers). */
@Mixin(LivingEntityRenderer.class)
public class PlayerAppearanceLayerMixin {
    @Inject(method = "getRenderLayer", at = @At("HEAD"), cancellable = true)
    private void middleearth$noSkinUnderNpcLayers(LivingEntityRenderState state, boolean showBody, boolean translucent,
                                                 boolean showOutline, CallbackInfoReturnable<RenderLayer> cir) {
        if (state instanceof PlayerEntityRenderState player && !translucent && AppearanceClient.usesNpcSkin(player.id)) {
            cir.setReturnValue(null);
        }
    }
}
