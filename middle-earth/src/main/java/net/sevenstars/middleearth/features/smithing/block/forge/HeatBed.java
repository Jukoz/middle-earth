package net.sevenstars.middleearth.features.smithing.block.forge;

import net.minecraft.item.ItemStack;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.heat.Cooling;
import net.sevenstars.middleearth.features.smithing.heat.HeatSource;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;

/**
 * The pieces set down in a forge to heat, one per slot, each warming on its own to the bed's cap (at most
 * {@link HeatSource#KEPT_MAX}) while the
 * fire burns and cooling as usual once it is out. Heat is kept unrounded here; the stacks carry it in whole degrees.
 */
public final class HeatBed {
    private final DefaultedList<ItemStack> pieces;
    private final float[] heat;
    private final float cap;

    public HeatBed(int size) {
        this(size, HeatSource.KEPT_MAX);
    }

    public HeatBed(int size, float cap) {
        pieces = DefaultedList.ofSize(size, ItemStack.EMPTY);
        heat = new float[size];
        this.cap = cap;
    }

    public int size() {
        return pieces.size();
    }

    public ItemStack get(int slot) {
        return pieces.get(slot);
    }

    public DefaultedList<ItemStack> pieces() {
        return pieces;
    }

    public int free() {
        for (int i = 0; i < pieces.size(); i++) if (pieces.get(i).isEmpty()) return i;
        return -1;
    }

    /** Lays one of {@code stack} in the first free slot; false when full or it cannot be heated. */
    public boolean place(ItemStack stack) {
        int slot = free();
        if (slot < 0 || !RefineryTongsItem.heatable(stack)) return false;
        pieces.set(slot, stack.split(1));
        heat[slot] = RefineryTongsItem.temperature(pieces.get(slot));
        return true;
    }

    /** The hottest piece, left in place; empty when there is none. */
    public ItemStack hottest() {
        int best = hottestSlot();
        return best < 0 ? ItemStack.EMPTY : pieces.get(best);
    }

    private int hottestSlot() {
        int best = -1;
        for (int i = 0; i < pieces.size(); i++) {
            if (!pieces.get(i).isEmpty() && (best < 0 || heat[i] > heat[best])) best = i;
        }
        return best;
    }

    /** The hottest piece, taken out; empty when there is none. */
    public ItemStack takeHottest() {
        int best = hottestSlot();
        if (best < 0) return ItemStack.EMPTY;
        ItemStack out = pieces.get(best);
        pieces.set(best, ItemStack.EMPTY);
        heat[best] = 0;
        return out;
    }

    /** A piece still short of full heat. */
    public boolean wantsHeat() {
        for (int i = 0; i < pieces.size(); i++) {
            if (!pieces.get(i).isEmpty() && heat[i] < cap) return true;
        }
        return false;
    }

    /** One tick in the fire at {@code rate} degrees a tick; true when any piece's whole degrees changed. */
    public boolean heat(float rate) {
        boolean changed = false;
        for (int i = 0; i < pieces.size(); i++) {
            ItemStack piece = pieces.get(i);
            if (piece.isEmpty()) continue;
            // a piece already hotter than this bed keeps its heat
            float now = Math.max(heat[i], RefineryTongsItem.temperature(piece));
            heat[i] = now >= cap ? now : Math.min(cap, now + rate);
            int whole = (int) heat[i];
            if (whole != RefineryTongsItem.temperature(piece)) {
                piece.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(whole));
                changed = true;
            }
        }
        return changed;
    }

    /** One second out of the fire. */
    public boolean cool(World world) {
        boolean changed = false;
        for (int i = 0; i < pieces.size(); i++) {
            if (Cooling.cool(world, pieces.get(i))) {
                heat[i] = RefineryTongsItem.temperature(pieces.get(i));
                changed = true;
            }
        }
        return changed;
    }

    public void write(WriteView view) {
        WriteView.ListAppender<ItemStack> list = view.getListAppender("pieces", ItemStack.OPTIONAL_CODEC);
        pieces.forEach(list::add);
    }

    public void read(ReadView view) {
        pieces.replaceAll(stack -> ItemStack.EMPTY);
        int i = 0;
        for (ItemStack stack : view.getTypedListView("pieces", ItemStack.OPTIONAL_CODEC)) {
            if (i >= pieces.size()) break;
            pieces.set(i, stack);
            heat[i] = RefineryTongsItem.temperature(stack);
            i++;
        }
    }
}
