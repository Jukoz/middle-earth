package net.sevenstars.middleearth.mixin.wildlife;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.MountScreenHandler;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.Slot;
import net.sevenstars.middleearth.features.wildlife.saddlebags.SaddlebagSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps vanilla shift-clicking on a mount screen as it was with the bag slot appended last: the player inventory
 * range ignores the bag slot, and shift-clicking the bags themselves moves them into the player inventory.
 */
@Mixin(MountScreenHandler.class)
public abstract class MountScreenHandlerSaddlebagsMixin extends ScreenHandler {
    protected MountScreenHandlerSaddlebagsMixin(ScreenHandlerType<?> type, int syncId) {
        super(type, syncId);
    }

    @Unique
    private boolean middleEarth$hasBagSlot() {
        return !slots.isEmpty() && slots.getLast() instanceof SaddlebagSlot;
    }

    @Inject(method = "quickMove", at = @At("HEAD"), cancellable = true)
    private void middleEarth$moveBags(PlayerEntity player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (!middleEarth$hasBagSlot() || index != slots.size() - 1) return;
        Slot bagSlot = slots.get(index);
        if (!bagSlot.hasStack()) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        ItemStack bags = bagSlot.getStack();
        ItemStack original = bags.copy();
        int playerStart = index - 36;
        if (!insertItem(bags, playerStart, index, true)) {
            cir.setReturnValue(ItemStack.EMPTY);
            return;
        }
        bagSlot.setStack(ItemStack.EMPTY);
        cir.setReturnValue(original);
    }

    @ModifyExpressionValue(method = "quickMove", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/collection/DefaultedList;size()I"))
    private int middleEarth$playerRangeWithoutBagSlot(int size) {
        return middleEarth$hasBagSlot() ? size - 1 : size;
    }
}
