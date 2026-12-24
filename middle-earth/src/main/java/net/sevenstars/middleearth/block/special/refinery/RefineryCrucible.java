package net.sevenstars.middleearth.block.special.refinery;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import java.util.function.Supplier;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.registry.tag.TagKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.item.ResourceItemsME;
import org.jetbrains.annotations.Nullable;
import java.util.function.Function;

/**
 * What the pot holds before a melt: four metal slots and two catalyst slots, one item each. A full load is one of:
 * four ingots of one ring metal (ring mode), four raw or ore pieces of one metal (ore mode, an ore block counting as one
 * raw piece), or the ingredients of one of ME's forge alloys (alloy mode). Only the server knows the alloy recipes, so
 * the client copy lets anything into the metal slots and leaves the check to the server.
 */
public class RefineryCrucible extends SimpleInventory {
    public static final int METALS = 4, CATALYSTS = 2, SIZE = METALS + CATALYSTS;
    public static final TagKey<Item> CATALYST = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("refinery_catalysts"));

    public enum Mode { RING, ORE, ALLOY }

    /** A full load: its mode and the metal it gives (the ring's metal, the ore's metal or the alloy). */
    public record Melt(Mode mode, MetalTypes metal) {
    }

    private record Source(MetalTypes metal, boolean ring, Item raw, TagKey<Item> ores) {
    }

    private static final List<Source> SOURCES = List.of(
        new Source(MetalTypes.COPPER, true, Items.RAW_COPPER, ItemTags.COPPER_ORES),
        new Source(MetalTypes.IRON, true, Items.RAW_IRON, ItemTags.IRON_ORES),
        new Source(MetalTypes.SILVER, true, ResourceItemsME.RAW_SILVER, meTag("silver_ores")),
        new Source(MetalTypes.GOLD, true, Items.RAW_GOLD, ItemTags.GOLD_ORES),
        new Source(MetalTypes.MITHRIL, true, ResourceItemsME.RAW_MITHRIL, meTag("mithril_ores")),
        new Source(MetalTypes.TIN, false, ResourceItemsME.RAW_TIN, meTag("tin_ores")),
        new Source(MetalTypes.LEAD, false, ResourceItemsME.RAW_LEAD, meTag("lead_ores")));

    private final Runnable changed;
    private final Predicate<PlayerEntity> usable;
    private final @Nullable Supplier<List<AlloyingRecipe>> alloys;

    /** {@code alloys} is null on the client, where recipes aren't known. */
    public RefineryCrucible(Runnable changed, Predicate<PlayerEntity> usable, @Nullable Supplier<List<AlloyingRecipe>> alloys) {
        super(SIZE);
        this.changed = changed;
        this.usable = usable;
        this.alloys = alloys;
    }

    private static TagKey<Item> meTag(String name) {
        return TagKey.of(RegistryKeys.ITEM, MiddleEarth.id(name));
    }

    public static @Nullable MetalTypes ringIngot(ItemStack stack) {
        for (Source source : SOURCES) {
            if (source.ring && !stack.isEmpty() && stack.isOf(source.metal.getIngot())) {
                return source.metal;
            }
        }
        return null;
    }

    public static List<MetalTypes> oreMetals() {
        return SOURCES.stream().map(Source::metal).toList();
    }

    public static @Nullable Item raw(MetalTypes metal) {
        for (Source source : SOURCES) {
            if (source.metal == metal) {
                return source.raw;
            }
        }
        return null;
    }

    public static @Nullable MetalTypes ore(ItemStack stack) {
        for (Source source : SOURCES) {
            if (!stack.isEmpty() && (stack.isOf(source.raw) || stack.isIn(source.ores))) {
                return source.metal;
            }
        }
        return null;
    }

    /** The metal named by an alloy recipe's output, or null (without ME's lookup, which prints on a miss). */
    public static @Nullable MetalTypes metal(String name) {
        for (MetalTypes metal : MetalTypes.values()) {
            if (metal.getName().equals(name)) {
                return metal;
            }
        }
        return null;
    }

    /** The metal a piece is: any ingot or nugget ME knows, or a raw piece or ore block; null for anything else. */
    public static @Nullable MetalTypes metalOf(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        if (stack.isOf(Items.COPPER_NUGGET)) {
            return MetalTypes.COPPER;
        }
        for (MetalTypes metal : MetalTypes.values()) {
            // ithildin dust never melts back
            if (metal == MetalTypes.EMPTY || metal == MetalTypes.CHICKEN_NUGGY || metal.isPowder()) {
                continue;
            }
            if (metal.getIngot() != null && stack.isOf(metal.getIngot()) || metal.getNugget() != null && stack.isOf(metal.getNugget())) {
                return metal;
            }
        }
        return ore(stack);
    }

    public int alloyCount() {
        List<ItemStack> items = metalsExcept(-1);
        AlloyingRecipe recipe = items.size() == METALS ? alloy(items, true) : null;
        return recipe == null ? 0 : Math.max(1, recipe.getAmount() / 144);
    }

    public static boolean isCatalyst(ItemStack stack) {
        return stack.isIn(CATALYST);
    }

    private List<ItemStack> metalsExcept(int skip) {
        List<ItemStack> items = new ArrayList<>();
        for (int i = 0; i < METALS; i++) {
            if (i != skip && !getStack(i).isEmpty()) {
                items.add(getStack(i));
            }
        }
        return items;
    }

    /** True when every piece in the metal slots is an ingot of the same ring metal, or there are none. */
    public boolean ringMould() {
        MetalTypes metal = null;
        for (ItemStack stack : metalsExcept(-1)) {
            MetalTypes ring = ringIngot(stack);
            if (ring == null || metal != null && metal != ring) {
                return false;
            }
            metal = ring;
        }
        return true;
    }

    /** Whether {@code items} can still grow into a full load of some mode. */
    private boolean fits(List<ItemStack> items) {
        if (alloys == null) {
            return true;
        }
        return same(items, RefineryCrucible::ringIngot) != null || same(items, RefineryCrucible::ore) != null || alloy(items, false) != null;
    }

    private static @Nullable MetalTypes same(List<ItemStack> items, Function<ItemStack, MetalTypes> metal) {
        MetalTypes found = null;
        for (ItemStack stack : items) {
            MetalTypes m = metal.apply(stack);
            if (m == null || found != null && found != m) {
                return null;
            }
            found = m;
        }
        return found;
    }

    /** An alloy whose ingredients hold {@code items} (all of them when {@code exact}), or null. */
    private @Nullable AlloyingRecipe alloy(List<ItemStack> items, boolean exact) {
        if (alloys == null) {
            return null;
        }
        for (AlloyingRecipe recipe : alloys.get()) {
            if ((exact ? recipe.inputs.size() == items.size() : recipe.inputs.size() >= items.size())
                && assign(items, 0, recipe.inputs, new boolean[recipe.inputs.size()])) {
                return recipe;
            }
        }
        return null;
    }

    // each item takes a different ingredient it matches; at most four of each, so trying every way is cheap
    private static boolean assign(List<ItemStack> items, int k, List<Ingredient> inputs, boolean[] used) {
        if (k == items.size()) {
            return true;
        }
        for (int i = 0; i < inputs.size(); i++) {
            if (!used[i] && matches(inputs.get(i), items.get(k))) {
                used[i] = true;
                if (assign(items, k + 1, inputs, used)) {
                    return true;
                }
                used[i] = false;
            }
        }
        return false;
    }

    /** An alloy ingredient takes the piece itself, or a raw piece or ore block in place of its metal's ingot. */
    static boolean matches(Ingredient input, ItemStack stack) {
        if (input.test(stack)) {
            return true;
        }
        MetalTypes metal = ore(stack);
        return metal != null && metal.getIngot() != null && input.test(new ItemStack(metal.getIngot()));
    }

    public boolean hasOre() {
        for (ItemStack stack : metalsExcept(-1)) {
            if (ore(stack) != null) {
                return true;
            }
        }
        return false;
    }

    public boolean metalsFull() {
        return metalsExcept(-1).size() == METALS;
    }

    public @Nullable MetalTypes ringLoad() {
        List<ItemStack> items = metalsExcept(-1);
        return items.size() == METALS ? same(items, RefineryCrucible::ringIngot) : null;
    }

    /** What a full load makes; null until all four metal slots hold a valid load (and always null on the client). */
    public @Nullable Melt melt() {
        List<ItemStack> items = metalsExcept(-1);
        if (items.size() != METALS || alloys == null) {
            return null;
        }
        MetalTypes ring = same(items, RefineryCrucible::ringIngot);
        if (ring != null) {
            return new Melt(Mode.RING, ring);
        }
        MetalTypes ore = same(items, RefineryCrucible::ore);
        if (ore != null) {
            return new Melt(Mode.ORE, ore);
        }
        AlloyingRecipe recipe = alloy(items, true);
        MetalTypes output = recipe == null ? null : metal(recipe.getAlloyResult());
        return output == null ? null : new Melt(Mode.ALLOY, output);
    }

    /** An ingot or nugget of a metal the alloy recipes make (bronze, steel...): never purified or remelted here. */
    private boolean alloyMetal(ItemStack stack) {
        if (alloys == null || ore(stack) != null) {
            return false;
        }
        MetalTypes metal = metalOf(stack);
        if (metal == null) {
            return false;
        }
        for (AlloyingRecipe recipe : alloys.get()) {
            if (metal(recipe.getAlloyResult()) == metal) {
                return true;
            }
        }
        return false;
    }

    // an alloy's own metal stays out, unless another alloy calls for it (edhel steel in ithildin)
    private boolean alloyIngredient(ItemStack stack) {
        for (AlloyingRecipe recipe : alloys.get()) {
            for (Ingredient input : recipe.inputs) {
                if (input.test(stack)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        if (slot >= METALS) {
            return isCatalyst(stack);
        }
        if (alloyMetal(stack) && !alloyIngredient(stack)) {
            return false;
        }
        List<ItemStack> items = metalsExcept(slot);
        items.add(stack);
        return fits(items);
    }

    @Override
    public int getMaxCountPerStack() {
        return 1;
    }

    /** The empty slot one {@code stack} would go into, or -1. */
    public int slotFor(ItemStack stack) {
        boolean catalyst = isCatalyst(stack);
        boolean toMetal = !catalyst || !metalsExcept(-1).isEmpty() && alloys != null;
        if (toMetal) {
            for (int i = 0; i < METALS; i++) {
                if (getStack(i).isEmpty() && isValid(i, stack)) {
                    return i;
                }
            }
        }
        if (catalyst) {
            for (int i = METALS; i < SIZE; i++) {
                if (getStack(i).isEmpty()) {
                    return i;
                }
            }
        }
        return -1;
    }

    public boolean addOne(ItemStack held) {
        int slot = slotFor(held);
        if (slot < 0) {
            return false;
        }
        setStack(slot, held.split(1));
        return true;
    }

    @Override
    public void markDirty() {
        super.markDirty();
        changed.run();
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return usable.test(player);
    }
}
