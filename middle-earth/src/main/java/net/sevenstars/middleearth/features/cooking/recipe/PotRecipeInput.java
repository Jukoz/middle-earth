package net.sevenstars.middleearth.features.cooking.recipe;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.input.RecipeInput;
import net.minecraft.util.Identifier;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** What a pot cooks: the ingredients in it, its liquid (a brew's id, or null for water) and how many servings of it. */
public record PotRecipeInput(List<ItemStack> items, @Nullable Identifier liquid, int servings) implements RecipeInput {
    @Override
    public ItemStack getStackInSlot(int slot) {
        return items.get(slot);
    }

    @Override
    public int size() {
        return items.size();
    }
}
