package net.sevenstars.middleearth.mixin.wildlife;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.screen.HorseScreenHandler;
import net.minecraft.screen.MountScreenHandler;
import net.sevenstars.middleearth.features.wildlife.saddlebags.SaddlebagSlot;
import net.sevenstars.middleearth.features.wildlife.saddlebags.Saddlebags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the bag slot to the mount screen of mounts that can wear saddlebags; added last so vanilla's slot numbers hold. */
@Mixin(HorseScreenHandler.class)
public abstract class HorseScreenHandlerSaddlebagsMixin extends MountScreenHandler {
    protected HorseScreenHandlerSaddlebagsMixin(int syncId, PlayerInventory playerInventory, Inventory inventory, LivingEntity mount) {
        super(syncId, playerInventory, inventory, mount);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void middleEarth$bagSlot(int syncId, PlayerInventory playerInventory, Inventory inventory, AbstractHorseEntity entity,
                                    int slotColumnCount, CallbackInfo ci) {
        if (entity.getType().isIn(Saddlebags.CAN_WEAR)) addSlot(new SaddlebagSlot(entity));
    }
}
