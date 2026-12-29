package net.sevenstars.middleearth.features.artisan.datagen;

import net.fabricmc.fabric.impl.recipe.ingredient.builtin.ComponentsIngredient;
import net.minecraft.data.recipe.CraftingRecipeJsonBuilder;
import net.minecraft.data.recipe.RecipeExporter;
import net.minecraft.recipe.Recipe;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.Registries;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.artisan.recipe.ArtisanRecipe;
import net.sevenstars.middleearth.resources.datas.common.DispositionType;
import net.minecraft.advancement.Advancement;
import net.minecraft.advancement.AdvancementCriterion;
import net.minecraft.advancement.AdvancementRequirements;
import net.minecraft.advancement.AdvancementRewards;
import net.minecraft.advancement.criterion.RecipeUnlockedCriterion;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.book.RecipeCategory;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.collection.DefaultedList;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public class ArtisanTableRecipeJsonBuilder implements CraftingRecipeJsonBuilder {

    private final RecipeCategory category;
    private final String tab;
    private final DefaultedList<Ingredient> inputs = DefaultedList.of();
    private final ItemStack output;
    private final DispositionType dispositionType;
    private final Map<String, AdvancementCriterion<?>> criteria = new LinkedHashMap<>();
    private final int xp;
    private String group;

    private final RegistryEntryLookup<Item> registryLookup;

    public ArtisanTableRecipeJsonBuilder(RegistryEntryLookup<Item> registryLookup, RecipeCategory category, ItemStack output,
                                         String tab, DispositionType dispositionType, int xp) {
        this.registryLookup = registryLookup;
        this.category = category;
        this.output = output;
        this.tab = tab;
        this.dispositionType = dispositionType;
        this.xp = xp;
    }

    @Override
    public CraftingRecipeJsonBuilder group(@Nullable String group) {
        this.group = group;
        return this;
    }

    @Override
    public Item getOutputItem() {
        return this.output.getItem();
    }

    // The default id is the output item's id, which would replace that item's crafting table recipe
    @Override
    public void offerTo(RecipeExporter exporter) {
        this.offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, MiddleEarth.id(Registries.ITEM.getId(this.getOutputItem()).getPath() + "_artisan")));
    }

    // The vanilla default would put a bare path in the minecraft namespace
    @Override
    public void offerTo(RecipeExporter exporter, String recipePath) {
        this.offerTo(exporter, RegistryKey.of(RegistryKeys.RECIPE, MiddleEarth.id(recipePath)));
    }

    @Override
    public void offerTo(RecipeExporter exporter, RegistryKey<Recipe<?>> recipeKey) {
        this.validate(recipeKey);
        Advancement.Builder builder = exporter.getAdvancementBuilder().criterion("has_the_recipe", RecipeUnlockedCriterion.create(recipeKey)).rewards(AdvancementRewards.Builder.recipe(recipeKey)).criteriaMerger(AdvancementRequirements.CriterionMerger.OR);
        Objects.requireNonNull(builder);
        this.criteria.forEach(builder::criterion);
        ArtisanRecipe artisanRecipe = new ArtisanRecipe(this.tab, this.output, this.inputs, this.dispositionType.toString().toLowerCase(Locale.ROOT), this.xp);
        exporter.accept(recipeKey, artisanRecipe, builder.build(recipeKey.getValue().withPrefixedPath("recipes/" + this.category.getName() + "/")));
    }

    public static ArtisanTableRecipeJsonBuilder createArtisanRecipe(RegistryEntryLookup<Item> registryLookup, RecipeCategory category,
                                                                    ItemStack output, String tab, DispositionType dispositionType, int xp) {
        return new ArtisanTableRecipeJsonBuilder(registryLookup, category, output, tab, dispositionType, xp);
    }

    public static ArtisanTableRecipeJsonBuilder createArtisanRecipe(RegistryEntryLookup<Item> registryLookup, RecipeCategory category,
                                                                    ItemStack output, String tab, DispositionType dispositionType) {
        return new ArtisanTableRecipeJsonBuilder(registryLookup, category, output, tab, dispositionType, 0);
    }

    public static ArtisanTableRecipeJsonBuilder createArtisanRecipe(RegistryEntryLookup<Item> registryLookup, RecipeCategory category, ItemStack output, String tab) {
        return new ArtisanTableRecipeJsonBuilder(registryLookup, category, output, tab, null, 0);
    }

    public ArtisanTableRecipeJsonBuilder input(TagKey<Item> tag) {
        return this.input(Ingredient.ofTag(this.registryLookup.getOrThrow(tag)));
    }

    public ArtisanTableRecipeJsonBuilder input(ItemConvertible itemProvider) {
        return this.input(itemProvider, 1);
    }

    public ArtisanTableRecipeJsonBuilder componentInput(ComponentsIngredient ingredient) {
        return this.input(ingredient.toVanilla(), 1);
    }

    public ArtisanTableRecipeJsonBuilder input(ItemConvertible itemProvider, int size) {
        for(int i = 0; i < size; ++i) {
            this.input(Ingredient.ofItems(itemProvider));
        }
        return this;
    }

    public ArtisanTableRecipeJsonBuilder input(Ingredient ingredient) {
        return this.input(ingredient, 1);
    }

    public ArtisanTableRecipeJsonBuilder input(Ingredient ingredient, int size) {
        for(int i = 0; i < size; ++i) {
            this.inputs.add(ingredient);
        }
        return this;
    }

    @Override
    public ArtisanTableRecipeJsonBuilder criterion(String string, AdvancementCriterion<?> advancementCriterion) {
        this.criteria.put(string, advancementCriterion);
        return this;
    }

    private void validate(RegistryKey<Recipe<?>> recipeId) {
        if (this.criteria.isEmpty()) {
            throw new IllegalStateException("No way of obtaining recipe " + String.valueOf(recipeId));
        }
    }
}
