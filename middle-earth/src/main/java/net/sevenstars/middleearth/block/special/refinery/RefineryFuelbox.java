package net.sevenstars.middleearth.block.special.refinery;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The Refinery Kiln's store: five slots of any furnace fuel, each worth its furnace burn time in
 * coal (coal = 1). Fuel only burns while a melt is running; while any is in, the fire shows in the bars.
 */
public class RefineryFuelbox implements Inventory {
    public static final int SIZE = 5;
    private static final double COAL_TICKS = 1600;

    private final DefaultedList<ItemStack> stacks = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);
    private final Runnable changed;
    private final Predicate<PlayerEntity> usable;
    private final Supplier<World> world;

    public RefineryFuelbox(Runnable changed, Predicate<PlayerEntity> usable, Supplier<World> world) {
        this.changed = changed;
        this.usable = usable;
        this.world = world;
    }

    public static boolean isFuel(@Nullable World world, ItemStack stack) {
        return world != null && !stack.isEmpty() && world.getFuelRegistry().isFuel(stack);
    }

    public static double worth(@Nullable World world, ItemStack stack) {
        return world == null ? 0 : world.getFuelRegistry().getFuelTicks(stack) / COAL_TICKS;
    }

    /** Coal-equivalents of everything in the store. */
    public double total() {
        double sum = 0;
        for (ItemStack stack : stacks) {
            sum += worth(world.get(), stack) * stack.getCount();
        }
        return sum;
    }

    private boolean isFuel(ItemStack stack) {
        return isFuel(world.get(), stack);
    }

    public DefaultedList<ItemStack> stacks() {
        return stacks;
    }

    public boolean hasFuel() {
        for (ItemStack stack : stacks) {
            if (isFuel(stack)) {
                return true;
            }
        }
        return false;
    }

    public int insert(ItemStack held) {
        if (!isFuel(held)) {
            return 0;
        }
        int moved = 0;
        for (int i = 0; i < SIZE && !held.isEmpty(); i++) {
            ItemStack slot = stacks.get(i);
            if (slot.isEmpty()) {
                int n = Math.min(held.getCount(), held.getMaxCount());
                stacks.set(i, held.split(n));
                moved += n;
            } else if (ItemStack.areItemsAndComponentsEqual(slot, held) && slot.getCount() < slot.getMaxCount()) {
                int n = Math.min(held.getCount(), slot.getMaxCount() - slot.getCount());
                slot.increment(n);
                held.decrement(n);
                moved += n;
            }
        }
        if (moved > 0) {
            markDirty();
        }
        return moved;
    }

    public boolean accepts(ItemStack stack) {
        if (!isFuel(stack)) {
            return false;
        }
        for (ItemStack slot : stacks) {
            if (slot.isEmpty() || ItemStack.areItemsAndComponentsEqual(slot, stack) && slot.getCount() < slot.getMaxCount()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int size() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : stacks) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getStack(int slot) {
        return stacks.get(slot);
    }

    @Override
    public ItemStack removeStack(int slot, int amount) {
        ItemStack taken = Inventories.splitStack(stacks, slot, amount);
        if (!taken.isEmpty()) {
            markDirty();
        }
        return taken;
    }

    @Override
    public ItemStack removeStack(int slot) {
        ItemStack taken = Inventories.removeStack(stacks, slot);
        markDirty();
        return taken;
    }

    @Override
    public void setStack(int slot, ItemStack stack) {
        stacks.set(slot, stack);
        markDirty();
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return isFuel(stack);
    }

    @Override
    public void markDirty() {
        changed.run();
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return usable.test(player);
    }

    @Override
    public void clear() {
        stacks.clear();
        markDirty();
    }
}
