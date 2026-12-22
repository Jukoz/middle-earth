package net.sevenstars.middleearth.features.inscription.datagen;

import net.minecraft.advancement.AdvancementCriterion;
import net.minecraft.data.recipe.CraftingRecipeJsonBuilder;
import net.minecraft.data.recipe.RecipeExporter;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.item.Item;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.book.RecipeCategory;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.features.inscription.recipe.InscriptionRecipe;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class InscriptionRecipeJsonBuilder implements CraftingRecipeJsonBuilder {

    private final RecipeCategory category;
    public RegistryEntry<Enchantment> enchant;
    public int level;
    private List<String> inputWords;
    private Ingredient chiselInput;
    private int levelCost;
    private String group;

    private final RegistryEntryLookup<Item> registryLookup;

    public InscriptionRecipeJsonBuilder(RegistryEntryLookup<Item> registryLookup, RecipeCategory category, RegistryEntry<Enchantment> enchant, int level, int levelCost) {
        this.registryLookup = registryLookup;
        this.category = category;
        this.enchant = enchant;
        this.level = level;
        this.chiselInput = chiselInput;
        this.levelCost = levelCost;

        this.inputWords = new ArrayList<>();
    }

    public InscriptionRecipeJsonBuilder chisel(TagKey<Item> tag) {
        this.chiselInput = Ingredient.ofTag(this.registryLookup.getOrThrow(tag));
        return this;
    }

    @Override
    public CraftingRecipeJsonBuilder group(@Nullable String group) {
        this.group = group;
        return this;
    }

    @Override
    public Item getOutputItem() {
        return ToolItemsME.MITHRIL_CHISEL;
    }

    @Override
    public void offerTo(RecipeExporter exporter, RegistryKey<Recipe<?>> recipeKey) {
        // No unlock advancement, the recipe book ignores these
        exporter.accept(recipeKey, new InscriptionRecipe(this.enchant, this.level, this.inputWords, this.chiselInput, this.levelCost), null);
    }

    public static InscriptionRecipeJsonBuilder createInscriptionRecipe(RegistryEntryLookup<Item> registryLookup, RecipeCategory category, RegistryEntry<Enchantment> enchant, int level, int levelCost) {
        return new InscriptionRecipeJsonBuilder(registryLookup, category, enchant, level, levelCost);
    }

    public InscriptionRecipeJsonBuilder addWord(String word) {
        this.inputWords.add(word);

        return this;
    }

    @Override
    public InscriptionRecipeJsonBuilder criterion(String string, AdvancementCriterion<?> advancementCriterion) {
        return this;
    }
}
