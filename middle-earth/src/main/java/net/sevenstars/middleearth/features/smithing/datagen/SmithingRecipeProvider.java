package net.sevenstars.middleearth.features.smithing.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.data.recipe.RecipeExporter;
import net.minecraft.data.recipe.RecipeGenerator;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.book.RecipeCategory;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.TagKey;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.features.farming.FarmingItems;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeOutput;
import net.sevenstars.middleearth.item.ResourceItemsME;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class SmithingRecipeProvider extends FabricRecipeProvider {
    public SmithingRecipeProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);
    }

    private static TagKey<Item> metalTag(MetalTypes metal) {
        return TagKey.of(RegistryKeys.ITEM, MiddleEarth.id(metal.asString()));
    }

    @Override
    protected RecipeGenerator getRecipeGenerator(RegistryWrapper.WrapperLookup wrapperLookup, RecipeExporter recipeExporter) {
        return new RecipeGenerator(wrapperLookup, recipeExporter) {
            final RegistryWrapper.Impl<Item> itemLookup = registries.getOrThrow(RegistryKeys.ITEM);

            @Override
            public void generate() {
                AlloyRecipeJsonBuilder.createAlloyRecipe(itemLookup, RecipeCategory.MISC, MetalTypes.BRONZE, ForgeOutput.INGOT.getCost() * 4, 4)
                        .input(metalTag(MetalTypes.COPPER))
                        .input(metalTag(MetalTypes.COPPER))
                        .input(metalTag(MetalTypes.COPPER))
                        .input(metalTag(MetalTypes.TIN))
                        .criterion(hasItem(Items.COPPER_INGOT),
                                conditionsFromItem(Items.COPPER_INGOT))
                        .offerTo(exporter, MiddleEarth.id(MetalTypes.BRONZE.asString() + "_from_alloying").toString());

                AlloyRecipeJsonBuilder.createAlloyRecipe(itemLookup, RecipeCategory.MISC, MetalTypes.CRUDE, ForgeOutput.INGOT.getCost() * 3, 3)
                        .input(metalTag(MetalTypes.COPPER))
                        .input(metalTag(MetalTypes.COPPER))
                        .input(metalTag(MetalTypes.TIN))
                        .input(ResourceItemsME.ASH)
                        .criterion(hasItem(Items.COPPER_INGOT),
                                conditionsFromItem(Items.COPPER_INGOT))
                        .offerTo(exporter, MiddleEarth.id(MetalTypes.CRUDE.asString() + "_from_alloying").toString());

                AlloyRecipeJsonBuilder.createAlloyRecipe(itemLookup, RecipeCategory.MISC, MetalTypes.STEEL, ForgeOutput.INGOT.getCost() * 3, 3)
                        .input(metalTag(MetalTypes.IRON))
                        .input(metalTag(MetalTypes.IRON))
                        .input(metalTag(MetalTypes.IRON))
                        .input(Items.COAL)
                        .criterion(hasItem(Items.IRON_INGOT),
                                conditionsFromItem(Items.IRON_INGOT))
                        .offerTo(exporter, MiddleEarth.id(MetalTypes.STEEL.asString() + "_from_alloying_tags").toString());

                AlloyRecipeJsonBuilder.createAlloyRecipe(itemLookup, RecipeCategory.MISC, MetalTypes.KHAZAD_STEEL, ForgeOutput.INGOT.getCost() * 3, 3)
                        .input(metalTag(MetalTypes.IRON))
                        .input(metalTag(MetalTypes.IRON))
                        .input(metalTag(MetalTypes.LEAD))
                        .input(Items.COAL)
                        .criterion(hasItem(Items.IRON_INGOT),
                                conditionsFromItem(Items.IRON_INGOT))
                        .offerTo(exporter, MiddleEarth.id(MetalTypes.KHAZAD_STEEL.asString() + "_from_alloying_tags").toString());

                AlloyRecipeJsonBuilder.createAlloyRecipe(itemLookup, RecipeCategory.MISC, MetalTypes.EDHEL_STEEL, ForgeOutput.INGOT.getCost() * 3, 3)
                        .input(metalTag(MetalTypes.IRON))
                        .input(metalTag(MetalTypes.IRON))
                        .input(metalTag(MetalTypes.IRON))
                        .input(ResourceItemsME.SILVER_NUGGET)
                        .criterion(hasItem(Items.IRON_INGOT),
                                conditionsFromItem(Items.IRON_INGOT))
                        .offerTo(exporter, MiddleEarth.id(MetalTypes.EDHEL_STEEL.asString() + "_from_alloying_tags").toString());

                AlloyRecipeJsonBuilder.createAlloyRecipe(itemLookup, RecipeCategory.MISC, MetalTypes.BURZUM_STEEL, ForgeOutput.INGOT.getCost() * 3, 3)
                        .input(metalTag(MetalTypes.IRON))
                        .input(metalTag(MetalTypes.IRON))
                        .input(metalTag(MetalTypes.LEAD))
                        .input(ResourceItemsME.ASH)
                        .criterion(hasItem(Items.IRON_INGOT),
                                conditionsFromItem(Items.IRON_INGOT))
                        .offerTo(exporter, MiddleEarth.id(MetalTypes.BURZUM_STEEL.asString() + "_from_alloying_tags").toString());

                AlloyRecipeJsonBuilder.createAlloyRecipe(itemLookup, RecipeCategory.MISC, MetalTypes.CHICKEN_NUGGY, ForgeOutput.INGOT.getCost(), 1)
                        .input(Items.CHICKEN)
                        .input(Items.WHEAT)
                        .input(Items.EGG)
                        .input(FarmingItems.GARLIC)
                        .criterion(hasItem(ResourceItemsME.PTEROSAUR_NUGGET),
                                conditionsFromItem(ResourceItemsME.PTEROSAUR_NUGGET))
                        .offerTo(exporter, MiddleEarth.id(MetalTypes.CHICKEN_NUGGY.asString() + "_from_alloying").toString());

                HotMetalsModel.shapesTag.forEach(shape -> {
                    createAnvilShapingRecipeTag(exporter, shape.tagKey(), shape.output(), shape.amount());
                });
                HotMetalsModel.shapesItem.forEach(shape -> {
                    createAnvilShapingRecipeItem(exporter, shape.item(), shape.output(), shape.amount());
                });

                for (MetalTypes metal : List.of(MetalTypes.COPPER, MetalTypes.TIN, MetalTypes.LEAD, MetalTypes.SILVER,
                        MetalTypes.IRON, MetalTypes.GOLD, MetalTypes.MITHRIL)) {
                    createMeltRecipes(exporter, metal, Ingredient.ofTag(this.itemLookup.getOrThrow(metalTag(metal))), metal.asString(), SmithingItems.FORGE);
                }
                for (MetalTypes metal : List.of(MetalTypes.BRONZE, MetalTypes.CRUDE, MetalTypes.STEEL, MetalTypes.KHAZAD_STEEL,
                        MetalTypes.EDHEL_STEEL, MetalTypes.BURZUM_STEEL, MetalTypes.NETHERITE)) {
                    Item ingot = metal.getIngot();
                    createMeltRecipes(exporter, metal, Ingredient.ofItems(ingot), Registries.ITEM.getId(ingot).getPath(), ingot);
                }
            }

            private void createMeltRecipes(RecipeExporter exporter, MetalTypes metal, Ingredient input, String inputName, Item unlockItem) {
                for (int ingots = 1; ingots <= 4; ingots++) {
                    AlloyRecipeJsonBuilder.createAlloyRecipe(this.itemLookup, RecipeCategory.MISC, metal, ForgeOutput.INGOT.getCost() * ingots, 0)
                            .input(input, ingots)
                            .criterion(hasItem(unlockItem), conditionsFromItem(unlockItem))
                            .offerTo(exporter, MiddleEarth.id(metal.asString() + "_from_melting_" + ingots + "_" + inputName).toString());
                }
            }

            private void createAnvilShapingRecipeTag(RecipeExporter exporter, TagKey<Item> input, Item output, int amount) {
                AnvilShapingRecipeJsonBuilder.createAnvilShapingRecipe(this.itemLookup, RecipeCategory.MISC, output, amount)
                        .input(input)
                        .criterion(hasItem(Items.COPPER_INGOT),
                                conditionsFromItem(Items.COPPER_INGOT))
                        .offerTo(exporter);
            }

            private void createAnvilShapingRecipeItem(RecipeExporter exporter, Item input, Item output, int amount) {
                AnvilShapingRecipeJsonBuilder.createAnvilShapingRecipe(this.itemLookup, RecipeCategory.MISC, output, amount)
                        .input(input)
                        .criterion(hasItem(Items.COPPER_INGOT),
                                conditionsFromItem(Items.COPPER_INGOT))
                        .offerTo(exporter);
            }
        };
    }

    @Override
    public String getName() {
        return "SmithingRecipes";
    }
}
