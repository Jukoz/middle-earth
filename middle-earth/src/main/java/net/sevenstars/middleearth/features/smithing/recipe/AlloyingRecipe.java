package net.sevenstars.middleearth.features.smithing.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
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
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

import java.util.List;
import java.util.Locale;

public class AlloyingRecipe implements Recipe<MultipleStackRecipeInput> {
    public final String output;
    public final int amount;
    public final List<Ingredient> inputs;
    private final CraftingRecipeCategory category;
    private final String group;
    private final int xp;

    private IngredientPlacement ingredientPlacement;

    public AlloyingRecipe(String group, CraftingRecipeCategory category, String output, List<Ingredient> recipeItems, int amount, int xp) {
        this.output = output;
        this.group = group;
        this.inputs = recipeItems;
        this.amount = amount;
        this.category = category;
        this.xp = xp;
    }

    public DefaultedList<Ingredient> getIngredients() {
        DefaultedList<Ingredient> defaultedList = DefaultedList.of();
        defaultedList.addAll(this.inputs);
        return defaultedList;
    }

    public String getGroup() {
        return this.group;
    }

    @Override
    public boolean isIgnoredInRecipeBook() {
        return true;
    }

    public CraftingRecipeCategory getCategory() {
        return this.category;
    }

    @Override
    public boolean matches(MultipleStackRecipeInput input, World world) {
        if(world.isClient()) return false;
        int i = 0;
        for (int j = 0; j < input.size(); j++) {
            ItemStack itemStack = input.getStackInSlot(j);
            if (itemStack.isEmpty()) continue;
            i++;
        }
        if(i != this.inputs.size()) return false;

        for (int j = 0; j < inputs.size(); j++) {
            if(!inputs.get(j).test(input.getStackInSlot(j))) return false;
        }
        return true;
    }

    @Override
    public ItemStack craft(MultipleStackRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return null;
    }

    public String craftAlloy(MultipleStackRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return output;
    }

    public String getAlloyResult() {
        return output;
    }

    public int getAmount() {
        return amount;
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
                    Codec.STRING.flatXmap(Serializer::checkMetal, Serializer::checkMetal).fieldOf("output").forGetter(recipe -> recipe.output),
                    Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.inputs),
                    Codec.INT.fieldOf("amount").forGetter(recipe -> recipe.amount),
                    Codec.INT.fieldOf("xp").forGetter(recipe -> recipe.xp)
                    ).apply(instance, AlloyingRecipe::new));

            this.packetCodec = PacketCodec.ofStatic(Serializer::write, Serializer::read);
        }

        private static DataResult<String> checkMetal(String output) {
            if(MetalTypes.fromValue(output.toLowerCase(Locale.ROOT)) == MetalTypes.EMPTY)
                return DataResult.error(() -> "Unknown metal: " + output);
            return DataResult.success(output.toLowerCase(Locale.ROOT));
        }

        @Override
        public MapCodec<AlloyingRecipe> codec() {
            return this.codec;
        }

        @Override
        public PacketCodec<RegistryByteBuf, AlloyingRecipe> packetCodec() {
            return this.packetCodec;
        }

        private static AlloyingRecipe read(RegistryByteBuf buf) {
            String string = buf.readString();
            CraftingRecipeCategory craftingRecipeCategory = (CraftingRecipeCategory)buf.readEnumConstant(CraftingRecipeCategory.class);
            String output = PacketCodecs.STRING.decode(buf);
            int amount = PacketCodecs.INTEGER.decode(buf);
            int i = buf.readVarInt();
            DefaultedList<Ingredient> defaultedList = DefaultedList.ofSize(i);
            defaultedList.replaceAll(empty -> Ingredient.PACKET_CODEC.decode(buf));
            int xp = buf.readVarInt();
            return new AlloyingRecipe(string, craftingRecipeCategory, output, defaultedList, amount, xp);
        }

        private static void write(RegistryByteBuf buf, AlloyingRecipe recipe) {
            buf.writeString(recipe.group);
            buf.writeEnumConstant(recipe.category);
            PacketCodecs.STRING.encode(buf, recipe.output);
            PacketCodecs.INTEGER.encode(buf, recipe.amount);
            buf.writeVarInt(recipe.inputs.size());
            for (Ingredient ingredient : recipe.inputs) {
                Ingredient.PACKET_CODEC.encode(buf, ingredient);
            }
            buf.writeVarInt(recipe.xp);
        }
    }
}
