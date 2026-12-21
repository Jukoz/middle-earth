package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.item.CrucibleLoad;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Loading and melting a crucible away from the Foundry (a standing Crucible, one on the Large Forge), on its CrucibleLoad
 * by the Foundry's rules: up to four slots, a click gives an item its own slot while a recipe can still take it, crouching
 * fills every slot it can and tops up, and the load plus what is molten stays within a full pot.
 */
public final class CrucibleInputs {
    private CrucibleInputs() {}

    /** The load with {@code held} added (taken from it unless {@code creative}), or null if none of it fits. */
    public static @Nullable CrucibleLoad insert(ServerWorld world, CrucibleLoad load, ItemStack held, boolean all, boolean creative) {
        if (held.isEmpty()) return null;
        List<ItemStack> slots = new ArrayList<>(CrucibleBlockEntity.INPUTS);
        for (ItemStack in : load.inputs()) slots.add(in.copy());
        MetalTypes molten = molten(load);
        ItemStack source = creative ? held.copy() : held;
        int added = 0;
        if (!all || slotOf(slots, source) < 0) {
            while (!source.isEmpty() && slots.size() < CrucibleBlockEntity.INPUTS && canAdd(world, slots, source, molten)
                && room(world, slots, source, load.storage(), molten) > 0) {
                slots.add(source.split(1));
                added++;
                if (!all) break;
            }
        }
        while (!source.isEmpty() && (all || added == 0) && room(world, slots, source, load.storage(), molten) > 0) {
            int slot = leastOf(slots, source);
            if (slot < 0) break;
            slots.get(slot).increment(1);
            source.decrement(1);
            added++;
        }
        return added == 0 ? null : new CrucibleLoad(List.copyOf(slots), load.storage(), load.metal(), load.heat(), load.since());
    }

    /** The recipe its inputs make, if what it makes fits with what is molten. */
    public static @Nullable RecipeEntry<AlloyingRecipe> meltable(ServerWorld world, CrucibleLoad load) {
        if (load.inputs().isEmpty()) return null;
        RecipeEntry<AlloyingRecipe> entry = CrucibleRecipes.match(world, load.inputs(), null);
        if (entry == null) return null;
        MetalTypes out = CrucibleRecipes.metal(entry.value()), molten = molten(load);
        boolean fits = out != null && load.storage() + entry.value().amount <= CrucibleBlockEntity.maxStorage()
            && (molten == MetalTypes.EMPTY || out == molten);
        return fits ? entry : null;
    }

    /** One round of {@code entry} melted: an item from each slot into the molten metal, with its xp at {@code at}. */
    public static CrucibleLoad meltRound(ServerWorld world, CrucibleLoad load, RecipeEntry<AlloyingRecipe> entry, Vec3d at) {
        List<ItemStack> left = new ArrayList<>();
        for (ItemStack in : load.inputs()) {
            if (in.getCount() > 1) left.add(in.copyWithCount(in.getCount() - 1));
        }
        AlloyingRecipe made = entry.value();
        MetalTypes metal = CrucibleRecipes.metal(made);
        ExperienceOrbEntity.spawn(world, at, made.getXp());
        return new CrucibleLoad(List.copyOf(left), load.storage() + made.amount, metal == null ? load.metal() : metal.getName(), load.heat(),
            load.since());
    }

    private static MetalTypes molten(CrucibleLoad load) {
        MetalTypes metal = load.storage() > 0 ? MetalTypes.fromValue(load.metal()) : null;
        return metal == null ? MetalTypes.EMPTY : metal;
    }

    // how many more items fit with this one among the slots, at the richest yield they could still make
    private static int room(ServerWorld world, List<ItemStack> slots, ItemStack item, int storage, MetalTypes molten) {
        List<ItemStack> kinds = new ArrayList<>();
        int items = 0;
        for (ItemStack in : slots) {
            kinds.add(in.copyWithCount(1));
            items += in.getCount();
        }
        if (slotOf(slots, item) < 0) kinds.add(item.copyWithCount(1));
        int per = CrucibleRecipes.perItem(world, kinds, molten, null);
        return per <= 0 ? 0 : (CrucibleBlockEntity.maxStorage() - storage) / per - items;
    }

    private static boolean canAdd(ServerWorld world, List<ItemStack> slots, ItemStack item, MetalTypes molten) {
        List<ItemStack> grown = new ArrayList<>(slots);
        grown.add(item.copyWithCount(1));
        return CrucibleRecipes.canGrow(world, grown, molten, null);
    }

    private static int slotOf(List<ItemStack> slots, ItemStack item) {
        for (int i = 0; i < slots.size(); i++) {
            if (ItemStack.areItemsAndComponentsEqual(slots.get(i), item)) return i;
        }
        return -1;
    }

    private static int leastOf(List<ItemStack> slots, ItemStack item) {
        int best = -1;
        for (int i = 0; i < slots.size(); i++) {
            ItemStack in = slots.get(i);
            if (ItemStack.areItemsAndComponentsEqual(in, item) && in.getCount() < Math.min(CrucibleBlockEntity.SLOT_MAX, in.getMaxCount())
                && (best < 0 || in.getCount() < slots.get(best).getCount())) {
                best = i;
            }
        }
        return best;
    }
}
