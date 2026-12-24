package net.sevenstars.middleearth.features.smithing.block.crucible;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.item.equipment.trim.ArmorTrim;
import net.minecraft.item.equipment.trim.ArmorTrimMaterial;
import net.minecraft.item.equipment.trim.ArmorTrimPattern;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.smithing.SmithingRecipes;
import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;
import net.sevenstars.middleearth.features.smithing.item.TemperatureDataComponent;
import net.sevenstars.middleearth.features.smithing.metal.PartRemelt;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.sevenstars.middleearth.features.smithing.recipe.AlloyingRecipe;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.ResourceItemsME;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

/**
 * The crucible's use of the alloying and melting recipes (middle-earth:alloying), matched in any slot order, and what
 * a pour into each mould casts. Server only.
 */
public final class CrucibleRecipes {
    private CrucibleRecipes() {}

    public static Collection<RecipeEntry<AlloyingRecipe>> all(ServerWorld world) {
        return world.getRecipeManager().getAllOfType(SmithingRecipes.FORGE);
    }

    /** The recipes a Foundry of this style may make (null: a crucible in a forge hearth, ungated recipes only). */
    public static List<RecipeEntry<AlloyingRecipe>> all(ServerWorld world, @Nullable SmithingStyle style) {
        return all(world).stream().filter(entry -> entry.value().allows(style)).toList();
    }

    public static @Nullable MetalTypes metal(AlloyingRecipe recipe) {
        return MetalTypes.fromValue(recipe.output.toLowerCase(java.util.Locale.ROOT));
    }

    /** Whether each item can take a different one of the ingredients (items may be fewer than ingredients). */
    public static boolean assignable(List<ItemStack> items, List<Ingredient> inputs) {
        return items.size() <= inputs.size() && assign(items, 0, inputs, new boolean[inputs.size()]);
    }

    private static boolean assign(List<ItemStack> items, int i, List<Ingredient> inputs, boolean[] used) {
        if (i == items.size()) return true;
        for (int j = 0; j < inputs.size(); j++) {
            if (!used[j] && inputs.get(j).test(items.get(i))) {
                used[j] = true;
                if (assign(items, i + 1, inputs, used)) return true;
                used[j] = false;
            }
        }
        return false;
    }

    /** The recipe the slots' items make exactly, the richest one if several do. */
    public static @Nullable RecipeEntry<AlloyingRecipe> match(ServerWorld world, List<ItemStack> items, @Nullable SmithingStyle style) {
        if (items.isEmpty()) return null;
        RecipeEntry<AlloyingRecipe> parts = partRemelt(world, items);
        if (parts != null) return parts;
        RecipeEntry<AlloyingRecipe> best = null;
        for (RecipeEntry<AlloyingRecipe> entry : all(world, style)) {
            AlloyingRecipe recipe = entry.value();
            if (recipe.inputs.size() == items.size() && assignable(items, recipe.inputs)
                && (best == null || recipe.amount > best.value().amount)) {
                best = entry;
            }
        }
        return best;
    }

    /** Whether the items (one per filled slot) can still grow into a recipe, making the metal already molten if any. */
    public static boolean canGrow(ServerWorld world, List<ItemStack> items, MetalTypes molten, @Nullable SmithingStyle style) {
        if (items.size() <= CrucibleBlockEntity.INPUTS) {
            MetalTypes parts = PartRemelt.loadMetal(world.getRegistryManager(), items);
            if (parts != null && (molten == MetalTypes.EMPTY || parts == molten)) return true;
        }
        for (RecipeEntry<AlloyingRecipe> entry : all(world, style)) {
            AlloyingRecipe recipe = entry.value();
            if ((molten == MetalTypes.EMPTY || metal(recipe) == molten) && assignable(items, recipe.inputs)) return true;
        }
        return false;
    }

    /** The most metal (mB) one item makes in any recipe these items can still grow into, making {@code molten} if set; 0 if none. */
    public static int perItem(ServerWorld world, List<ItemStack> items, MetalTypes molten, @Nullable SmithingStyle style) {
        int best = 0;
        MetalTypes parts = PartRemelt.loadMetal(world.getRegistryManager(), items);
        if (parts != null && (molten == MetalTypes.EMPTY || parts == molten)) {
            // the richest piece, so the room left is never overestimated
            for (ItemStack item : items) best = Math.max(best, PartRemelt.value(world.getRegistryManager(), item));
        }
        for (RecipeEntry<AlloyingRecipe> entry : all(world, style)) {
            AlloyingRecipe recipe = entry.value();
            if ((molten == MetalTypes.EMPTY || metal(recipe) == molten) && assignable(items, recipe.inputs)) {
                best = Math.max(best, recipe.amount / recipe.inputs.size());
            }
        }
        return best;
    }

    /**
     * Smithing parts (with ingots or nuggets of their metal, if any) melting back: a melt made for this load, one piece
     * from each slot per round, giving back what those pieces took (see {@link PartRemelt}). Null if it isn't such a load.
     */
    private static @Nullable RecipeEntry<AlloyingRecipe> partRemelt(ServerWorld world, List<ItemStack> items) {
        MetalTypes metal = PartRemelt.loadMetal(world.getRegistryManager(), items);
        if (metal == null) return null;
        List<Ingredient> inputs = items.stream().map(item -> Ingredient.ofItem(item.getItem())).toList();
        AlloyingRecipe melt = new AlloyingRecipe("", CraftingRecipeCategory.MISC, metal.getName(), inputs,
            PartRemelt.round(world.getRegistryManager(), items), 0);
        return new RecipeEntry<>(RegistryKey.of(RegistryKeys.RECIPE, MiddleEarth.id("part_remelt/" + metal.getName())), melt);
    }

    /** What one pour of this metal into the mould casts (several for the nugget mould), hot; empty if it can't. */
    public static ItemStack cast(World world, MetalTypes metal, CrucibleMould mould) {
        if (metal == null || metal == MetalTypes.EMPTY) return ItemStack.EMPTY;
        // a powder (ithildin) only takes the nugget mould and comes out cold
        if (metal.isPowder()) return mould == CrucibleMould.NUGGET ? new ItemStack(metal.getNugget(), 9) : ItemStack.EMPTY;
        ItemStack out;
        if (metal == MetalTypes.CHICKEN_NUGGY) {
            out = switch (mould) {
                case NUGGET -> food(new ItemStack(ResourceItemsME.PTEROSAUR_NUGGET, 9), 1, 0.5F);
                case INGOT -> food(new ItemStack(ResourceItemsME.THERAPOD_NUGGET), 7, 0.8F);
                case ROD -> food(new ItemStack(ResourceItemsME.CERATOPSIAN_NUGGET), 10, 0.8F);
                case ARMOR_PLATE -> food(new ItemStack(ResourceItemsME.THYREOPHORAN_NUGGET), 10, 0.8F);
                case LARGE_ROD -> food(new ItemStack(ResourceItemsME.SAUROPOD_NUGGET), 14, 0.85F);
            };
        } else {
            out = switch (mould) {
                case NUGGET -> metal.getNugget() == null ? ItemStack.EMPTY : new ItemStack(metal.getNugget(), 9);
                case INGOT -> new ItemStack(metal.getIngot());
                case ROD -> part(world, new ItemStack(ResourceItemsME.ROD), metal);
                case ARMOR_PLATE -> part(world, new ItemStack(ResourceItemsME.ARMOR_PLATE), metal);
                case LARGE_ROD -> part(world, new ItemStack(ResourceItemsME.LARGE_ROD), metal);
            };
        }
        if (!out.isEmpty()) out.set(DataComponentTypesME.TEMPERATURE_DATA, new TemperatureDataComponent(100));
        return out;
    }

    private static ItemStack food(ItemStack stack, int nutrition, float saturation) {
        stack.set(DataComponentTypes.FOOD, new FoodComponent(nutrition, saturation, false));
        stack.set(DataComponentTypes.CONSUMABLE, ConsumableComponents.FOOD);
        return stack;
    }

    // smithing parts carry their metal as an armour trim material on the smithing_part pattern
    private static ItemStack part(World world, ItemStack stack, MetalTypes metal) {
        RegistryWrapper.Impl<ArmorTrimMaterial> materials = world.getRegistryManager().getOrThrow(RegistryKeys.TRIM_MATERIAL);
        RegistryWrapper.Impl<ArmorTrimPattern> patterns = world.getRegistryManager().getOrThrow(RegistryKeys.TRIM_PATTERN);
        Identifier material = metal.isVanilla() ? Identifier.ofVanilla(metal.getName()) : MiddleEarth.id(metal.getName());
        stack.set(DataComponentTypes.TRIM, new ArmorTrim(materials.getOrThrow(RegistryKey.of(RegistryKeys.TRIM_MATERIAL, material)),
            patterns.getOrThrow(RegistryKey.of(RegistryKeys.TRIM_PATTERN, MiddleEarth.id("smithing_part")))));
        return stack;
    }
}
