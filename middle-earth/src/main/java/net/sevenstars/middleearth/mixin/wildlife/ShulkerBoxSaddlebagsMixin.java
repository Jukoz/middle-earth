package net.sevenstars.middleearth.mixin.wildlife;

import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.features.wildlife.saddlebags.Saddlebags;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hoppers and droppers may not push saddlebags into a shulker box, as players already may not put them there. */
@Mixin(ShulkerBoxBlockEntity.class)
public abstract class ShulkerBoxSaddlebagsMixin {
    @Inject(method = "canInsert", at = @At("HEAD"), cancellable = true)
    private void middleEarth$noSaddlebags(int slot, ItemStack stack, @Nullable Direction dir, CallbackInfoReturnable<Boolean> cir) {
        if (stack.isOf(Saddlebags.SADDLEBAGS)) cir.setReturnValue(false);
    }
}
