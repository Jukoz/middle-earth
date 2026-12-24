package net.sevenstars.middleearth.features.wildlife.saddlebags;

import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.slot.Slot;
import net.minecraft.server.world.ServerWorld;

/**
 * The bag slot under the saddle and armour slots on a mount's own screen. On the server it reads and writes the
 * fitted bags directly: placing bags fits them, taking them lifts them off with their contents. The client only
 * mirrors what the server sends.
 */
public class SaddlebagSlot extends Slot {
    public static final int X = 8, Y = 54;
    private final AbstractHorseEntity mount;

    public SaddlebagSlot(AbstractHorseEntity mount) {
        super(mount.getEntityWorld() instanceof ServerWorld world ? new Fitted(world, mount) : new SimpleInventory(1), 0, X, Y);
        this.mount = mount;
    }

    @Override
    public boolean canInsert(ItemStack stack) {
        return stack.isOf(Saddlebags.SADDLEBAGS) && Saddlebags.canFit(mount);
    }

    @Override
    public int getMaxItemCount() {
        return 1;
    }

    /** One slot standing for the bags on the mount. */
    private record Fitted(ServerWorld world, AbstractHorseEntity mount) implements Inventory {
        @Override
        public int size() {
            return 1;
        }

        @Override
        public boolean isEmpty() {
            return getStack(0).isEmpty();
        }

        @Override
        public ItemStack getStack(int slot) {
            ItemStack bags = mount.getAttached(Saddlebags.BAGS);
            return bags == null ? ItemStack.EMPTY : bags;
        }

        @Override
        public ItemStack removeStack(int slot, int amount) {
            return amount > 0 ? Saddlebags.detach(world, mount) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeStack(int slot) {
            return Saddlebags.detach(world, mount);
        }

        @Override
        public void setStack(int slot, ItemStack stack) {
            // an empty set follows a shift-click that already moved the bags elsewhere, so nothing is dropped
            if (stack.isEmpty()) {
                Saddlebags.detach(world, mount);
            } else if (!Saddlebags.fit(mount, stack)) {
                mount.dropStack(world, stack);
            }
        }

        @Override
        public void markDirty() {
        }

        @Override
        public boolean canPlayerUse(PlayerEntity player) {
            return mount.isAlive();
        }

        @Override
        public void clear() {
        }
    }
}
