package net.sevenstars.middleearth.mixin.cooking;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.player.HungerManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.features.cooking.lembas.LembasItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Waybread: healing from a full belly also costs half the hunger (this exhaustion bypasses PlayerEntity.addExhaustion). */
@Mixin(HungerManager.class)
public abstract class WaybreadRegenMixin {
    @ModifyArg(method = "update", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/player/HungerManager;addExhaustion(F)V"))
    private float middleearth$waybreadRegen(float exhaustion, @Local(argsOnly = true) ServerPlayerEntity player) {
        return player.hasStatusEffect(LembasItems.WAYBREAD) ? exhaustion * 0.5F : exhaustion;
    }
}
