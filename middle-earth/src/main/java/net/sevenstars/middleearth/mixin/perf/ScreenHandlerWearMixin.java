package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.util.collection.DefaultedList;
import net.sevenstars.middleearth.perf.WearOnlySlot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Supplier;

/**
 * Every hit wears a weapon, and every worn item re-ran all of the player's "inventory changed" advancement checks
 * (thousands, with the recipe unlocks). No advancement looks at wear, so a wear-only change is flagged here and the
 * player's slot listener skips the checks for it (ServerPlayerSlotListenerMixin).
 */
@Mixin(ScreenHandler.class)
public abstract class ScreenHandlerWearMixin implements WearOnlySlot {
    @Shadow @Final private DefaultedList<ItemStack> trackedStacks;
    @Unique private boolean middleearth$wearOnly;

    @Override
    public boolean middleearth$wearOnly() {
        return middleearth$wearOnly;
    }

    @Inject(method = "updateTrackedSlot", at = @At("HEAD"))
    private void middleearth$checkWear(int slot, ItemStack stack, Supplier<ItemStack> copySupplier, CallbackInfo ci) {
        ItemStack old = trackedStacks.get(slot);
        middleearth$wearOnly = false;
        if (old.isEmpty() || old.getItem() != stack.getItem() || old.getCount() != stack.getCount() || old.getDamage() == stack.getDamage()) return;
        ItemStack same = old.copy();
        same.setDamage(stack.getDamage());
        middleearth$wearOnly = ItemStack.areItemsAndComponentsEqual(same, stack);
    }

    @Inject(method = "updateTrackedSlot", at = @At("RETURN"))
    private void middleearth$clearWear(int slot, ItemStack stack, Supplier<ItemStack> copySupplier, CallbackInfo ci) {
        middleearth$wearOnly = false;
    }
}
