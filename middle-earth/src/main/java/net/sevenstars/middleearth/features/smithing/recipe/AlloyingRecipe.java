package net.sevenstars.middleearth.features.smithing.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.minecraft.recipe.*;
import net.minecraft.recipe.book.RecipeBookCategories;
import net.minecraft.recipe.book.RecipeBookCategory;
import net.sevenstars.middleearth.common.recipe.MultipleStackRecipeInput;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.dynamic.Codecs;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

public class AlloyingRecipe implements Recipe<MultipleStackRecipeInput> {
    public final MetalTypes output;
    public final int amount;
    public final List<Ingredient> inputs;
    private final CraftingRecipeCategory category;
    private final String group;
    private final int xp;

    private IngredientPlacement ingredientPlacement;

    public AlloyingRecipe(String group, CraftingRecipeCategory category, MetalTypes output, List<Ingredient> recipeItems, int amount, int xp) {
        this.output = output;
        this.group = group;
        this.inputs = recipeItems;
        this.amount = amount;
        this.category = category;
        this.xp = xp;
    }

    public String getGroup() {
        return this.group;
    }

    @Override
    public boolean isIgnoredInRecipeBook() {
        return true;
    }

    @Override
    public boolean matches(MultipleStackRecipeInput input, World world) {
        if(world.isClient()) return false;
        // Empty slots don't matter, the order does
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < input.size(); i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (!stack.isEmpty()) stacks.add(stack);
        }
        if(stacks.size() != this.inputs.size()) return false;

        for (int i = 0; i < inputs.size(); i++) {
            if(!inputs.get(i).test(stacks.get(i))) return false;
        }
        return true;
    }

    @Override
    public ItemStack craft(MultipleStackRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return ItemStack.EMPTY;
    }

    public int getXp() {
        return xp;
    }

    @Override
    public RecipeSerializer<? extends Recipe<MultipleStackRecipeInput>> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public RecipeType<? extends Recipe<MultipleStackRecipeInput>> getType() {
        return Type.INSTANCE;
    }

    @Override
    public IngredientPlacement getIngredientPlacement() {
        if (this.ingredientPlacement == null) {
            this.ingredientPlacement = IngredientPlacement.forShapeless(this.inputs);
        }

        return this.ingredientPlacement;
    }

    @Override
    public RecipeBookCategory getRecipeBookCategory() {
        return RecipeBookCategories.FURNACE_MISC;
    }

    public static class Type implements RecipeType<AlloyingRecipe> {
        private Type() {}
        public static final Type INSTANCE = new Type();
        public static final String ID = "alloying";
    }

    public static class Serializer implements RecipeSerializer<AlloyingRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        public static final String ID = "alloying";
        private final MapCodec<AlloyingRecipe> codec;
        private final PacketCodec<RegistryByteBuf, AlloyingRecipe> packetCodec;

        protected Serializer() {
            this.codec = RecordCodecBuilder.mapCodec((instance) -> instance.group(
                    Codec.STRING.optionalFieldOf("group", "").forGetter(recipe -> recipe.group),
                    CraftingRecipeCategory.CODEC.fieldOf("category").orElse(CraftingRecipeCategory.MISC).forGetter(recipe -> recipe.category),
                    MetalTypes.CODEC.fieldOf("output").forGetter(recipe -> recipe.output),
                    Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.inputs),
                    Codecs.POSITIVE_INT.fieldOf("amount").forGetter(recipe -> recipe.amount),
                    Codec.INT.fieldOf("xp").forGetter(recipe -> recipe.xp)
                    ).apply(instance, AlloyingRecipe::new));

            this.packetCodec = PacketCodec.tuple(
                    PacketCodecs.STRING, recipe -> recipe.group,
                    CraftingRecipeCategory.PACKET_CODEC, recipe -> recipe.category,
                    MetalTypes.PACKET_CODEC, recipe -> recipe.output,
                    Ingredient.PACKET_CODEC.collect(PacketCodecs.toList()), recipe -> recipe.inputs,
                    PacketCodecs.INTEGER, recipe -> recipe.amount,
                    PacketCodecs.VAR_INT, recipe -> recipe.xp,
                    AlloyingRecipe::new);
        }

        @Override
        public MapCodec<AlloyingRecipe> codec() {
            return this.codec;
        }

        @Override
        public PacketCodec<RegistryByteBuf, AlloyingRecipe> packetCodec() {
            return this.packetCodec;
        }
    }
}
