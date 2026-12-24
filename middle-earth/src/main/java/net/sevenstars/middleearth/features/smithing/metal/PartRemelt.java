package net.sevenstars.middleearth.features.smithing.metal;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryWrapper;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.item.ResourceItemsME;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Smithing parts melting back into the metal they took. A part is worth the stock piece it was shaped from (a blade
 * from a rod is a rod's two ingots); mail and scales are worth the nuggets their recipes use. Values are in mB, 144 to
 * the ingot and 16 to the nugget. Finished gear never melts, only parts. A load mixing parts with ingots or nuggets
 * melts the same way, as long as every piece is the same metal.
 */
public final class PartRemelt {
    public static final int INGOT = 144;
    public static final int NUGGET = INGOT / 9;

    private static final Map<Item, Integer> VALUES = Map.ofEntries(
        // stock, and the parts shaped from it
        Map.entry(ResourceItemsME.ROD, 2 * INGOT),
        Map.entry(ResourceItemsME.LARGE_ROD, 3 * INGOT),
        Map.entry(ResourceItemsME.ARMOR_PLATE, 2 * INGOT),
        Map.entry(ResourceItemsME.BLADE, 2 * INGOT),
        Map.entry(ResourceItemsME.HOE_HEAD, 2 * INGOT),
        Map.entry(ResourceItemsME.LONG_BLADE, 3 * INGOT),
        Map.entry(ResourceItemsME.AXE_HEAD, 3 * INGOT),
        Map.entry(ResourceItemsME.PICKAXE_HEAD, 3 * INGOT),
        Map.entry(ResourceItemsME.HELMET_PLATE, 2 * INGOT),
        Map.entry(ResourceItemsME.SHIELD_PLATE, 2 * INGOT),
        // shaped straight from one ingot
        Map.entry(ResourceItemsME.SHORT_BLADE, INGOT),
        Map.entry(ResourceItemsME.SHOVEL_HEAD, INGOT),
        Map.entry(ResourceItemsME.SWORD_HILT, INGOT),
        Map.entry(ResourceItemsME.SHIELD_BORDER, INGOT),
        // 4 nuggets make 4 rings, 7 nuggets make 5 scales; mail is 5 rings, scale mail 5 scales and 4 rings.
        // A loose scale is 1.4 nuggets (22.4 mB), kept whole in mB: 22, the odd 0.4 mB lost.
        Map.entry(ResourceItemsME.MAIL_RING, NUGGET),
        Map.entry(ResourceItemsME.SCALE, 7 * NUGGET / 5),
        Map.entry(ResourceItemsME.MAIL, 5 * NUGGET),
        Map.entry(ResourceItemsME.SCALE_MAIL, 11 * NUGGET));

    private PartRemelt() {}

    public static boolean isPart(ItemStack stack) {
        return VALUES.containsKey(stack.getItem());
    }

    /** The metal one piece (a part, ingot or nugget) gives back, in mB; 0 for anything else. */
    public static int value(RegistryWrapper.WrapperLookup lookup, ItemStack stack) {
        Integer part = VALUES.get(stack.getItem());
        if (part != null) return part;
        SmithingMetal metal = SmithingMetal.of(lookup, stack);
        if (metal == null) return 0;
        if (stack.isOf(metal.ingot())) return INGOT;
        return metal.nugget().filter(stack::isOf).isPresent() ? NUGGET : 0;
    }

    /** The metal a piece is made of, or null if it has none the pot knows. */
    public static @Nullable MetalTypes metal(RegistryWrapper.WrapperLookup lookup, ItemStack stack) {
        SmithingMetal metal = SmithingMetal.of(lookup, stack);
        if (metal == null) return null;
        MetalTypes type = MetalTypes.getMetalByIngot(metal.ingot());
        return type == null || type == MetalTypes.EMPTY ? null : type;
    }

    /**
     * The one metal a load of pieces melts into, when it has at least one part and every piece is a part, ingot or
     * nugget of that same metal; null otherwise (plain ingot loads go by their melting recipes).
     */
    public static @Nullable MetalTypes loadMetal(RegistryWrapper.WrapperLookup lookup, List<ItemStack> items) {
        MetalTypes common = null;
        boolean part = false;
        for (ItemStack item : items) {
            if (value(lookup, item) <= 0) return null;
            MetalTypes metal = metal(lookup, item);
            if (metal == null || common != null && metal != common) return null;
            common = metal;
            part |= isPart(item);
        }
        return part ? common : null;
    }

    /** The mB one round of the load gives: one piece from each slot. */
    public static int round(RegistryWrapper.WrapperLookup lookup, List<ItemStack> items) {
        int sum = 0;
        for (ItemStack item : items) sum += value(lookup, item);
        return sum;
    }
}
