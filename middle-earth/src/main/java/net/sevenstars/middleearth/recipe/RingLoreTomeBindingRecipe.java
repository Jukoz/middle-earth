package net.sevenstars.middleearth.recipe;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.world.World;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.items.rings.RingLore;
import net.sevenstars.middleearth.item.items.rings.RingLoreTomeItem;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;

import java.util.ArrayList;
import java.util.List;

/**
 * Shapeless: one Ring Lore Tome and any of its own lost pages bind those pages in. Any page from another tome, already
 * bound, or given twice spoils the recipe.
 */
public class RingLoreTomeBindingRecipe extends SpecialCraftingRecipe {
    public RingLoreTomeBindingRecipe(CraftingRecipeCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingRecipeInput input, World world) {
        return !craft(input, world.getRegistryManager()).isEmpty();
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        ItemStack tome = ItemStack.EMPTY;
        List<RegistryKey<RingLorePage>> pages = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof RingLoreTomeItem) {
                if (!tome.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                tome = stack;
                continue;
            }
            RegistryKey<RingLorePage> page = RingLore.page(stack);
            if (page == null || pages.contains(page)) {
                return ItemStack.EMPTY;
            }
            pages.add(page);
        }
        if (tome.isEmpty() || pages.isEmpty()) {
            return ItemStack.EMPTY;
        }
        for (RegistryKey<RingLorePage> page : pages) {
            if (!RingLore.canBind(tome, page, lookup)) {
                return ItemStack.EMPTY;
            }
        }
        ItemStack result = tome.copyWithCount(1);
        RingLore.bind(result, pages);
        result.set(DataComponentTypesME.JUST_BOUND_PAGES, List.copyOf(pages));
        return result;
    }

    @Override
    public RecipeSerializer<RingLoreTomeBindingRecipe> getSerializer() {
        return RecipeSerializerRegistryME.RING_LORE_TOME_BINDING;
    }
}
