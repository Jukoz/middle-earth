package net.sevenstars.middleearth.features.remedies;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;
import net.sevenstars.middleearth.item.ResourceItemsME;

/** One herb paste and one fabric, anywhere in the grid: four poultices carrying the paste's herbs. */
public class PoulticeRecipe extends SpecialCraftingRecipe {
    public static final int YIELD = 4;

    public PoulticeRecipe(CraftingRecipeCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingRecipeInput input, World world) {
        return find(input, true) != null && find(input, false) != null && input.getStackCount() == 2;
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        ItemStack paste = find(input, true);
        if (paste == null) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(Remedies.POULTICE, YIELD);
        out.set(Remedies.HERBS, RemedyItem.herbs(paste));
        return out;
    }

    private static ItemStack find(CraftingRecipeInput input, boolean paste) {
        for (ItemStack stack : input.getStacks()) {
            if (paste ? stack.isOf(Remedies.HERB_PASTE) : stack.isOf(ResourceItemsME.FABRIC)) return stack;
        }
        return null;
    }

    @Override
    public RecipeSerializer<PoulticeRecipe> getSerializer() {
        return Remedies.POULTICE_RECIPE;
    }
}
