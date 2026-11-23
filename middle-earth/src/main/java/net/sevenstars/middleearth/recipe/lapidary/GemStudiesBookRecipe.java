package net.sevenstars.middleearth.recipe.lapidary;

import net.sevenstars.middleearth.item.items.gems.GemNotesItem;

import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.recipe.RecipeSerializerRegistryME;

import java.util.HashMap;
import java.util.Map;

import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.resources.datas.gems.GemType;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.SpecialCraftingRecipe;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.sevenstars.middleearth.item.items.gems.LapidaryScrollItem;

/** Binds gem notes and lapidary scrolls into the Player Book; only matches if something new is taught. */
public class GemStudiesBookRecipe extends SpecialCraftingRecipe {
    public GemStudiesBookRecipe(CraftingRecipeCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingRecipeInput input, World world) {
        return !craft(input, null).isEmpty();
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup registries) {
        ItemStack book = ItemStack.EMPTY;
        Map<Identifier, StudyGrade> learned = new HashMap<>();
        Set<String> scrolls = new LinkedHashSet<>();
        for (ItemStack stack : input.getStacks()) {
            if (stack.isEmpty()) {
                continue;
            }
            if (GemStudies.isPlayerBook(stack)) {
                if (!book.isEmpty()) {
                    return ItemStack.EMPTY;
                }
                book = stack;
            } else if (stack.getItem() instanceof GemNotesItem notes) {
                RegistryKey<GemType> gem = stack.get(DataComponentTypesME.GEM_TYPE);
                if (gem == null) {
                    return ItemStack.EMPTY;
                }
                learned.merge(gem.getValue(), notes.getGrade(), StudyGrade::best);
            } else if (stack.getItem() instanceof LapidaryScrollItem scroll) {
                scrolls.add(scroll.tools().id());
            } else {
                return ItemStack.EMPTY;
            }
        }
        if (book.isEmpty() || (learned.isEmpty() && scrolls.isEmpty())) {
            return ItemStack.EMPTY;
        }
        Map<Identifier, StudyGrade> studies = new HashMap<>(book.getOrDefault(DataComponentTypesME.GEM_STUDIES, Map.of()));
        boolean improved = false;
        for (Map.Entry<Identifier, StudyGrade> entry : learned.entrySet()) {
            StudyGrade before = studies.get(entry.getKey());
            if (before == null || !before.atLeast(entry.getValue())) {
                studies.put(entry.getKey(), entry.getValue());
                improved = true;
            }
        }
        List<String> pages = new ArrayList<>(book.getOrDefault(DataComponentTypesME.LAPIDARY_PAGES, List.of()));
        for (String scroll : scrolls) {
            if (!pages.contains(scroll)) {
                pages.add(scroll);
                improved = true;
            }
        }
        if (!improved) {
            return ItemStack.EMPTY;
        }
        ItemStack result = book.copyWithCount(1);
        result.set(DataComponentTypesME.GEM_STUDIES, Map.copyOf(studies));
        if (!pages.isEmpty()) {
            result.set(DataComponentTypesME.LAPIDARY_PAGES, List.copyOf(pages));
        }
        return result;
    }

    @Override
    public RecipeSerializer<GemStudiesBookRecipe> getSerializer() {
        return RecipeSerializerRegistryME.GEM_STUDIES_BOOK;
    }
}
