package net.sevenstars.middleearth.mixin;

import net.minecraft.item.HoeItem;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.util.ActionResult;
import net.sevenstars.middleearth.enchantments.FarmlandMarks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// TODO: not in middle-earth.mixins.json until the Rings of Power, see FarmlandMarks
@Mixin(HoeItem.class)
public class HoeItemMixin {

    // Before the damage, a hoe that breaks loses its enchantments
    @Inject(method = "useOnBlock", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Ljava/util/function/Consumer;accept(Ljava/lang/Object;)V"))
    private void markFarmland(ItemUsageContext context, CallbackInfoReturnable<ActionResult> cir) {
        FarmlandMarks.onTilled(context.getWorld(), context.getBlockPos(), context.getStack());
    }
}
