package net.sevenstars.middleearth.mixin.wildlife;

import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.render.entity.HorseEntityRenderer;
import net.minecraft.client.render.entity.state.HorseEntityRenderState;
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.wildlife.SteppeHorses;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Paints the steppe coats (dun, grullo) over the vanilla base coat; markings still draw on top. */
@Mixin(HorseEntityRenderer.class)
public abstract class HorseEntityRendererMixin {
    @Unique private static final RenderStateDataKey<Integer> STEPPE_COAT = RenderStateDataKey.create(() -> "middle-earth:steppe_coat");
    @Unique private static final Identifier DUN = MiddleEarth.id("textures/entity/horse/horse_dun.png");
    @Unique private static final Identifier GRULLO = MiddleEarth.id("textures/entity/horse/horse_grullo.png");

    @Inject(method = "updateRenderState(Lnet/minecraft/entity/passive/HorseEntity;Lnet/minecraft/client/render/entity/state/HorseEntityRenderState;F)V", at = @At("TAIL"))
    private void middleEarth$steppeCoat(HorseEntity horse, HorseEntityRenderState state, float tickProgress, CallbackInfo ci) {
        state.setData(STEPPE_COAT, horse.getAttachedOrElse(SteppeHorses.COAT, SteppeHorses.OWN));
    }

    @Inject(method = "getTexture(Lnet/minecraft/client/render/entity/state/HorseEntityRenderState;)Lnet/minecraft/util/Identifier;", at = @At("HEAD"), cancellable = true)
    private void middleEarth$steppeTexture(HorseEntityRenderState state, CallbackInfoReturnable<Identifier> cir) {
        int coat = state.getDataOrDefault(STEPPE_COAT, SteppeHorses.OWN);
        if (coat == SteppeHorses.DUN) cir.setReturnValue(DUN);
        else if (coat == SteppeHorses.GRULLO) cir.setReturnValue(GRULLO);
    }
}
