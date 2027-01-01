package net.sevenstars.middleearth.features.smithing.recipe;

import net.sevenstars.middleearth.features.smithing.SmithingBlocks;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.recipe.*;
import net.minecraft.recipe.book.RecipeBookCategory;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;

import java.util.List;

public class AnvilShapingRecipe implements Recipe<SingleStackRecipeInput> {
    protected final Ingredient input;
    protected final ItemStack output;
    protected final int amount;

    private IngredientPlacement ingredientPlacement;
    public static final PacketCodec<ByteBuf, List<String>> STRING_LIST_CODEC =
            PacketCodecs.STRING.collect(PacketCodecs.toList());

    public AnvilShapingRecipe(Ingredient input, ItemStack output, int amount) {
        this.output = output;
        this.input = input;
        this.amount = amount;
    }

    // Its order is what the anvil's chosen index counts in
    public static List<RecipeEntry<AnvilShapingRecipe>> findAll(ServerWorld world, ItemStack input) {
        return world.getRecipeManager().getAllMatches(Type.INSTANCE, new SingleStackRecipeInput(input), world).toList();
    }

    public ItemStack createIcon() {
        return new ItemStack(SmithingBlocks.TREATED_ANVIL);
    }

    @Override
    public boolean matches(SingleStackRecipeInput input, World world) {
        if(input.item().isEmpty()) return false;
        //if(input.item().get(DataComponentTypesME.TEMPERATURE_DATA) == null) return false;
        return this.input.test(input.item());
    }

    @Override
    public ItemStack craft(SingleStackRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return this.output.copy();
    }

    public ItemStack getOutput() {
        return output;
    }

    public Ingredient getIngredient() {
        return this.input;
    }

    public int getAmount() {
        return this.amount;
    }

    @Override
    public RecipeSerializer<? extends Recipe<SingleStackRecipeInput>> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public RecipeType<? extends Recipe<SingleStackRecipeInput>> getType() {
        return Type.INSTANCE;
    }

    @Override
    public IngredientPlacement getIngredientPlacement() {
        if (this.ingredientPlacement == null) {
            this.ingredientPlacement = IngredientPlacement.forSingleSlot(this.input);
        }

        return this.ingredientPlacement;
    }

    @Override
    public RecipeBookCategory getRecipeBookCategory() {
        return null;
    }

    public static class Type implements RecipeType<AnvilShapingRecipe> {
        private Type() {}
        public static final Type INSTANCE = new Type();
        public static final String ID = "anvil_shaping";
    }

    @Override
    public boolean isIgnoredInRecipeBook() {
        return true;
    }

    public static class Serializer implements RecipeSerializer<AnvilShapingRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        public static final String ID = "anvil_shaping";
        private final MapCodec<AnvilShapingRecipe> codec;
        private final PacketCodec<RegistryByteBuf, AnvilShapingRecipe> packetCodec;

        protected Serializer() {
            this.codec = RecordCodecBuilder.mapCodec((instance) -> instance.group(
                    Ingredient.CODEC.fieldOf("ingredient").forGetter(recipe -> recipe.input),
                    ItemStack.CODEC.fieldOf("output").forGetter(recipe -> recipe.output),
                    CODEC.INT.fieldOf("amount").forGetter(recipe -> recipe.amount)
            ).apply(instance, AnvilShapingRecipe::new));

            this.packetCodec = PacketCodec.ofStatic(Serializer::write, Serializer::read);
        }

        @Override
        public MapCodec<AnvilShapingRecipe> codec() {
            return this.codec;
        }

        @Override
        public PacketCodec<RegistryByteBuf, AnvilShapingRecipe> packetCodec() {
            return this.packetCodec;
        }

        private static AnvilShapingRecipe read(RegistryByteBuf buf) {
            Ingredient input = Ingredient.PACKET_CODEC.decode(buf);
            ItemStack output = ItemStack.PACKET_CODEC.decode(buf);
            int amount = PacketCodecs.INTEGER.decode(buf);
            return new AnvilShapingRecipe(input,output, amount);
        }

        private static void write(RegistryByteBuf buf, AnvilShapingRecipe recipe) {
            Ingredient.PACKET_CODEC.encode(buf, recipe.input);
            ItemStack.PACKET_CODEC.encode(buf, recipe.output);
            PacketCodecs.INTEGER.encode(buf, recipe.amount);
        }
    }
}
