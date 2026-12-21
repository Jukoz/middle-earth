package net.sevenstars.middleearth.mixin.client;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.sevenstars.middleearth.client.appearance.AppearanceClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** NPC textures are painted for wide arms, so a player drawn from them gets the wide model whatever their skin. */
@Mixin(AbstractClientPlayerEntity.class)
public class PlayerAppearanceSkinMixin {
    @Inject(method = "getSkin", at = @At("RETURN"), cancellable = true)
    private void middleearth$wideArmsForNpcLayers(CallbackInfoReturnable<SkinTextures> cir) {
        SkinTextures skin = cir.getReturnValue();
        if (skin != null && skin.model() == PlayerSkinType.SLIM
                && AppearanceClient.usesNpcSkin(((AbstractClientPlayerEntity) (Object) this).getId())) {
            cir.setReturnValue(new SkinTextures(skin.body(), skin.cape(), skin.elytra(), PlayerSkinType.WIDE, skin.secure()));
        }
    }
}
