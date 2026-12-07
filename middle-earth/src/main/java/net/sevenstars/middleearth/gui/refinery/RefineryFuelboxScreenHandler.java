package net.sevenstars.middleearth.gui.refinery;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.sevenstars.middleearth.block.special.refinery.RefineryFuelbox;
import net.sevenstars.middleearth.gui.ScreenHandlerRegistryME;

/** The Refinery Kiln's five fuel slots over the player's inventory. */
public class RefineryFuelboxScreenHandler extends ScreenHandler {
    public static final int WIDTH = 176, HEIGHT = 133;
    public static final int SLOTS_X = 53, SLOTS_Y = 20;

    private final Inventory fuelbox;
    private final PlayerEntity player;

    public RefineryFuelboxScreenHandler(int syncId, PlayerInventory playerInventory) {
        this(syncId, playerInventory, new SimpleInventory(RefineryFuelbox.SIZE) {
            @Override
            public boolean isValid(int slot, ItemStack stack) {
                return RefineryFuelbox.isFuel(playerInventory.player.getEntityWorld(), stack);
            }
        });
    }

    public RefineryFuelboxScreenHandler(int syncId, PlayerInventory playerInventory, Inventory fuelbox) {
        super(ScreenHandlerRegistryME.REFINERY_FUELBOX_SCREEN_HANDLER, syncId);
        checkSize(fuelbox, RefineryFuelbox.SIZE);
        this.fuelbox = fuelbox;
        this.player = playerInventory.player;
        fuelbox.onOpen(playerInventory.player);
        for (int i = 0; i < RefineryFuelbox.SIZE; i++) {
            addSlot(new Slot(fuelbox, i, SLOTS_X + i * 18, SLOTS_Y) {
                @Override
                public boolean canInsert(ItemStack stack) {
                    return RefineryFuelbox.isFuel(player.getEntityWorld(), stack);
                }
            });
        }
        addPlayerSlots(playerInventory, 8, 51);
    }

    public boolean hasFuel() {
        for (int i = 0; i < RefineryFuelbox.SIZE; i++) {
            if (RefineryFuelbox.isFuel(player.getEntityWorld(), fuelbox.getStack(i))) {
                return true;
            }
        }
        return false;
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack original = stack.copy();
        if (index < RefineryFuelbox.SIZE) {
            if (!insertItem(stack, RefineryFuelbox.SIZE, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!RefineryFuelbox.isFuel(player.getEntityWorld(), stack) || !insertItem(stack, 0, RefineryFuelbox.SIZE, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setStack(ItemStack.EMPTY);
        } else {
            slot.markDirty();
        }
        return original;
    }

    @Override
    public boolean canUse(PlayerEntity player) {
        return fuelbox.canPlayerUse(player);
    }

    @Override
    public void onClosed(PlayerEntity player) {
        super.onClosed(player);
        fuelbox.onClose(player);
    }
}
