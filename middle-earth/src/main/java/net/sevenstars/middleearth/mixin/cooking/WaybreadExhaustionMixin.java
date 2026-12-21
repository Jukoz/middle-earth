package net.sevenstars.middleearth.mixin.cooking;

import net.minecraft.entity.player.PlayerEntity;
import net.sevenstars.middleearth.features.cooking.lembas.LembasItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Waybread: while it lasts, the player's hunger drains at half speed. */
@Mixin(PlayerEntity.class)
public abstract class WaybreadExhaustionMixin {
    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float middleearth$waybread(float exhaustion) {
        return ((PlayerEntity) (Object) this).hasStatusEffect(LembasItems.WAYBREAD) ? exhaustion * 0.5F : exhaustion;
    }
}
