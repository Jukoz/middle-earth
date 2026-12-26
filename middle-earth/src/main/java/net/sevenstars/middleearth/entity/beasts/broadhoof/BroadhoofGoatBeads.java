package net.sevenstars.middleearth.entity.beasts.broadhoof;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.function.ValueLists;
import net.sevenstars.middleearth.item.ResourceItemsME;
import org.jetbrains.annotations.Nullable;

import java.util.function.IntFunction;

public enum BroadhoofGoatBeads {
    NONE(0, Items.AIR),
    LEATHER(1, Items.LEATHER),
    COAL(2, Items.COAL),
    COPPER(3, Items.COPPER_INGOT),
    GOLD(4, Items.GOLD_NUGGET),
    ALMANDINE(5, ResourceItemsME.RED_AGATE_SHARD);

    @Nullable
    public static BroadhoofGoatBeads getBeads(ItemStack stack) {
        for(BroadhoofGoatBeads beads : values()) {
            if(beads != NONE && stack.isOf(beads.material)) {
                return beads;
            }
        }
        return null;
    }

    private static final IntFunction<BroadhoofGoatBeads> INDEX_MAPPER = ValueLists.createIndexToValueFunction(
            BroadhoofGoatBeads::getIndex, values(), ValueLists.OutOfBoundsHandling.WRAP
    );
    private final int index;
    private final Item material;

    private BroadhoofGoatBeads(final int index, Item material) {
        this.index = index;
        this.material = material;
    }

    public int getIndex() {
        return this.index;
    }

    public Item getMaterial() {
        return this.material;
    }

    public static BroadhoofGoatBeads byIndex(int index) {
        return (BroadhoofGoatBeads)INDEX_MAPPER.apply(index);
    }
}
