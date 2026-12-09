package net.sevenstars.middleearth.features.smithing.gui.fuelbox;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ArrayPropertyDelegate;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.sevenstars.middleearth.features.smithing.SmithingScreenHandlers;
import net.sevenstars.middleearth.features.smithing.block.forge.FuelBox;

/** A forge's fuelbox: five fuel slots laid out as a hopper's, and the burn of the current fuel (FuelBox.burn). */
public class FuelboxScreenHandler extends ScreenHandler {
    private final Inventory fuel;
    private final PropertyDelegate burn;

    public FuelboxScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(FuelBox.SLOTS), new ArrayPropertyDelegate(2));
    }

    public FuelboxScreenHandler(int syncId, PlayerInventory playerInventory, Inventory fuel, PropertyDelegate burn) {
        super(SmithingScreenHandlers.FUELBOX, syncId);
        checkSize(fuel, FuelBox.SLOTS);
        this.fuel = fuel;
        this.burn = burn;
        fuel.onOpen(playerInventory.player);
        for (int i = 0; i < FuelBox.SLOTS; i++) {
            addSlot(new Slot(fuel, i, 44 + i * 18, 20) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return FuelBox.isFuel(playerInventory.player.getEntityWorld(), stack);
                }
            });
        }
        addPlayerSlots(playerInventory, 8, 51);
        addProperties(burn);
    }

    /** What is left of the current fuel's burn, 0 to 1. */
    public float burnLeft() {
        int total = burn.get(1);
        return total <= 0 ? 0F : Math.min(1F, (float) burn.get(0) / total);
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) return ItemStack.EMPTY;
        ItemStack stack = slot.getStack(), copy = stack.copy();
        if (index < FuelBox.SLOTS) {
            if (!insertItem(stack, FuelBox.SLOTS, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!FuelBox.isFuel(player.getEntityWorld(), stack) || !insertItem(stack, 0, FuelBox.SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setStack(ItemStack.EMPTY);
        else slot.markDirty();
        return copy;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return fuel.canPlayerUse(player);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        fuel.onClose(player);
    }
}
