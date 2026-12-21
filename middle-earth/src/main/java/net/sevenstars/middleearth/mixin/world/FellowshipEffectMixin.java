package net.sevenstars.middleearth.mixin.world;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipFriendlyFire;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Harmful splash, lingering and tipped effects from a fellowship member don't land on other members
@Mixin(LivingEntity.class)
public class FellowshipEffectMixin {
    @Inject(method = "addStatusEffect(Lnet/minecraft/entity/effect/StatusEffectInstance;Lnet/minecraft/entity/Entity;)Z", at = @At("HEAD"), cancellable = true)
    private void me$fellowshipEffect(StatusEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (source != null && !self.getEntityWorld().isClient()
                && effect.getEffectType().value().getCategory() == StatusEffectCategory.HARMFUL
                && FellowshipFriendlyFire.blocks(self, source))
            cir.setReturnValue(false);
    }
}
