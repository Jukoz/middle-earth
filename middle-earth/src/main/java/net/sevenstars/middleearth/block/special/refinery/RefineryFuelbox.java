package net.sevenstars.middleearth.block.special.refinery;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.collection.DefaultedList;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.function.Predicate;

/**
 * The refinery's fuelbox: four slots of coal, charcoal or coal blocks (the {@code middle-earth:refinery_fuel} tag).
 * Fuel only burns while a melt is running; while any is in, the fire shows in the bars.
 */
public class RefineryFuelbox implements Inventory {
    public static final int SIZE = 4;
    public static final TagKey<Item> FUEL = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("refinery_fuel"));

    private final DefaultedList<ItemStack> stacks = DefaultedList.ofSize(SIZE, ItemStack.EMPTY);
    private final Runnable changed;
    private final Predicate<PlayerEntity> usable;

    public RefineryFuelbox(Runnable changed, Predicate<PlayerEntity> usable) {
        this.changed = changed;
        this.usable = usable;
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.isIn(FUEL);
    }

    /** Coal-equivalents one item of this fuel is worth: a coal block burns as nine coal. */
    public static int worth(ItemStack stack) {
        return stack.isOf(Items.COAL_BLOCK) ? 9 : 1;
    }

    public DefaultedList<ItemStack> stacks() {
        return stacks;
    }

    public boolean hasFuel() {
        return !isEmpty();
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
