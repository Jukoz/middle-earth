package net.sevenstars.middleearth.features.cooking.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.*;
import net.minecraft.recipe.book.RecipeBookCategories;
import net.minecraft.recipe.book.RecipeBookCategory;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;
import net.minecraft.util.Identifier;

import java.util.List;
import java.util.Optional;

/**
 * A set pot dish: its ingredients in any order, the liquid they cook in (water, or a finished brew such as red wine for
 * mulled wine) and whether it needs a full pot of it (teas and mulled drinks do).
 */
public class CrockpotRecipe implements Recipe<PotRecipeInput> {
    public final int ingredientsAmount;
    public final List<Ingredient> inputs;
    public final ItemStack output;
    public final Optional<Identifier> liquid;
    public final boolean fullPot;

    private IngredientPlacement ingredientPlacement;

    public CrockpotRecipe(int ingredientsAmount, List<Ingredient> inputs, ItemStack output, Optional<Identifier> liquid, boolean fullPot) {
        this.ingredientsAmount = ingredientsAmount;
        this.inputs = inputs;
        this.output = output;
        this.liquid = liquid;
        this.fullPot = fullPot;
    }

    public DefaultedList<Ingredient> getIngredients() {
        DefaultedList<Ingredient> defaultedList = DefaultedList.of();
        defaultedList.addAll(this.inputs);
        return defaultedList;
    }

    @Override
    public boolean isIgnoredInRecipeBook() {
        return true;
    }

    /** Shapeless: each ingredient matches one item put in, in any order, with nothing left over. */
    @Override
    public boolean matches(PotRecipeInput input, World world) {
        if(world.isClient()) return false;
        if (!java.util.Objects.equals(liquid.orElse(null), input.liquid())) return false;
        if (fullPot && input.servings() < net.sevenstars.middleearth.features.cooking.pot.CookPot.MAX_SERVINGS) return false;
        java.util.List<ItemStack> left = new java.util.ArrayList<>();
        for (int j = 0; j < input.size(); j++) {
            ItemStack itemStack = input.getStackInSlot(j);
            if (!itemStack.isEmpty()) left.add(itemStack);
        }
        if(left.size() != this.inputs.size()) return false;
        return assign(0, left, new boolean[left.size()]);
    }

    // tries each item for each ingredient in turn, backing out of dead ends (tags can overlap)
    private boolean assign(int ingredient, java.util.List<ItemStack> items, boolean[] used) {
        if (ingredient == inputs.size()) return true;
        for (int i = 0; i < items.size(); i++) {
            if (used[i] || !inputs.get(ingredient).test(items.get(i))) continue;
            used[i] = true;
            if (assign(ingredient + 1, items, used)) return true;
            used[i] = false;
        }
        return false;
    }

    @Override
    public ItemStack craft(PotRecipeInput input, RegistryWrapper.WrapperLookup lookup) {
        return this.output.copy();
    }

    @Override
    public RecipeSerializer<? extends Recipe<PotRecipeInput>> getSerializer() {
        return Serializer.INSTANCE;
    }

    @Override
    public RecipeType<? extends Recipe<PotRecipeInput>> getType() {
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

    public static class Type implements RecipeType<CrockpotRecipe> {
        private Type() {}
        public static final Type INSTANCE = new Type();
        public static final String ID = "crockpot";
    }

    public static class Serializer implements RecipeSerializer<CrockpotRecipe> {
        public static final Serializer INSTANCE = new Serializer();
        public static final String ID = "crockpot";
        private final MapCodec<CrockpotRecipe> codec;
        private final PacketCodec<RegistryByteBuf, CrockpotRecipe> packetCodec;

        protected Serializer() {
            this.codec = RecordCodecBuilder.mapCodec((instance) -> instance.group(
                    Codec.INT.fieldOf("ingredients_amount").forGetter(recipe -> recipe.ingredientsAmount),
                    Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(recipe -> recipe.inputs),
                    ItemStack.CODEC.fieldOf("output").forGetter(recipe -> recipe.output),
                    Identifier.CODEC.optionalFieldOf("liquid").forGetter(recipe -> recipe.liquid),
                    Codec.BOOL.optionalFieldOf("full_pot", false).forGetter(recipe -> recipe.fullPot)
                    ).apply(instance, CrockpotRecipe::new));

            this.packetCodec = PacketCodec.ofStatic(Serializer::write, Serializer::read);
        }

        @Override
        public MapCodec<CrockpotRecipe> codec() {
            return this.codec;
        }

        @Override
        public PacketCodec<RegistryByteBuf, CrockpotRecipe> packetCodec() {
            return this.packetCodec;
        }

        private static CrockpotRecipe read(RegistryByteBuf buf) {
            int ingredientsAmount = buf.readVarInt();
            int count = buf.readVarInt();
            List<Ingredient> ingredients = new java.util.ArrayList<>(count);
            for (int i = 0; i < count; i++) ingredients.add(Ingredient.PACKET_CODEC.decode(buf));
            ItemStack output = ItemStack.PACKET_CODEC.decode(buf);
            Optional<Identifier> liquid = PacketCodecs.optional(Identifier.PACKET_CODEC).decode(buf);
            return new CrockpotRecipe(ingredientsAmount, ingredients, output, liquid, buf.readBoolean());
        }

        private static void write(RegistryByteBuf buf, CrockpotRecipe recipe) {
            buf.writeVarInt(recipe.ingredientsAmount);
            buf.writeVarInt(recipe.inputs.size());
            for (Ingredient ingredient : recipe.inputs) {
                Ingredient.PACKET_CODEC.encode(buf, ingredient);
            }
            ItemStack.PACKET_CODEC.encode(buf, recipe.output);
            PacketCodecs.optional(Identifier.PACKET_CODEC).encode(buf, recipe.liquid);
            buf.writeBoolean(recipe.fullPot);
        }
    }
}
