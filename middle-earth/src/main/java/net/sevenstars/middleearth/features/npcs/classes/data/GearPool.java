package net.sevenstars.middleearth.features.npcs.classes.data;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.EquippableComponent;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.util.collection.Weighted;
import net.minecraft.util.collection.WeightedPool;
import net.sevenstars.middleearth.item.EquipmentItemsME;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// What one gear slot can hold. A row is the stacks an item's looks make, one is picked evenly
public class GearPool {
    private static final int MAX_WEIGHT = 1000;
    private static final List<ItemStack> EMPTY_ROW = List.of(ItemStack.EMPTY);

    private final List<Weighted<List<ItemStack>>> rows = new ArrayList<>();

    GearPool() {
    }

    public GearPool add(ItemConvertible item, GearLook... looks) {
        return add(item, 1, looks);
    }

    public GearPool add(ItemConvertible item, int weight, GearLook... looks) {
        return addRow(stacksOf(item, looks), weight, "Gear row for " + item);
    }

    // One row of weight 1 for each of the looks in the list, after the other looks
    public GearPool addEach(ItemConvertible item, List<GearLook> each, GearLook... looks) {
        for(GearLook look : each) {
            GearLook[] withLook = Arrays.copyOf(looks, looks.length + 1);
            withLook[looks.length] = look;
            add(item, withLook);
        }
        return this;
    }

    // The legs the orcs share, in each of the given colours
    public GearPool addOrcLegs(List<Integer> colors) {
        return add(EquipmentItemsME.ORCISH_STRIP_LEATHER_SKIRT, GearLook.colors(colors))
                .add(EquipmentItemsME.ORCISH_LEATHER_SKIRT, GearLook.colors(colors))
                .add(EquipmentItemsME.ORCISH_LEG_BRACER, GearLook.colors(colors));
    }

    // Empty slot
    public GearPool none() {
        return none(1);
    }

    public GearPool none(int weight) {
        return addRow(EMPTY_ROW, weight, "Empty gear row");
    }

    private static List<ItemStack> stacksOf(ItemConvertible item, GearLook[] looks) {
        List<ItemStack> stacks = List.of(new ItemStack(item));
        for(GearLook look : looks)
            stacks = stacks.stream().flatMap(stack -> look.variants(stack).stream()).toList();
        return stacks;
    }

    private GearPool addRow(List<ItemStack> stacks, int weight, String what) {
        checkWeight(weight);
        for(Weighted<List<ItemStack>> row : rows) {
            if(ItemStack.stacksEqual(row.value(), stacks))
                throw new IllegalArgumentException(what + " is written twice, give it a weight instead");
        }
        rows.add(new Weighted<>(stacks, weight));
        return this;
    }

    // A bare colour written where the weight goes
    private static void checkWeight(int weight) {
        if(weight < 1 || weight > MAX_WEIGHT)
            throw new IllegalArgumentException("Gear weight " + weight + " is out of range");
    }

    WeightedPool<List<ItemStack>> build(EquipmentSlot slot) {
        for(Weighted<List<ItemStack>> row : rows) {
            for(ItemStack stack : row.value()) {
                // Items that cannot be worn, like weapons and tools, fit any slot
                EquippableComponent equippable = stack.get(DataComponentTypes.EQUIPPABLE);
                if(equippable != null && equippable.slot() != slot)
                    throw new IllegalArgumentException(stack.getItem() + " is worn in " + equippable.slot().asString() + ", not " + slot.asString());
            }
        }
        return WeightedPool.of(rows);
    }
}
