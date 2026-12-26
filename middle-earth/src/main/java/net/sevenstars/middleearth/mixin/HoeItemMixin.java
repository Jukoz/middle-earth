package net.sevenstars.middleearth.mixin;

import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.sevenstars.middleearth.enchantments.FarmlandMarks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(HoeItem.class)
public class HoeItemMixin {

    @Inject(method = "useOnBlock", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void markFarmland(ItemUsageContext context, CallbackInfoReturnable<ActionResult> cir) {
        FarmlandMarks.onTilled(context.getWorld(), context.getBlockPos(), context.getStack());
    }
}
