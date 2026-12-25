package net.sevenstars.middleearth.features.storage.gui.wood_pile;

import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.sevenstars.middleearth.features.storage.block.wood_pile.WoodPileBlockEntity;

public class WoodPileSlot extends Slot {
    public WoodPileSlot(Inventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        return WoodPileBlockEntity.isWood(stack);
    }

    @Override
    public int getMaxItemCount(ItemStack stack) {
        return super.getMaxItemCount(stack);
    }
}
