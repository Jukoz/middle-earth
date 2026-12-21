package net.sevenstars.middleearth.features.cooking.recipe;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.IngredientPlacement;
import net.minecraft.recipe.RecipeSerializer;
import net.minecraft.recipe.book.CraftingRecipeCategory;
import net.minecraft.recipe.display.RecipeDisplay;
import net.minecraft.recipe.display.ShapelessCraftingRecipeDisplay;
import net.minecraft.recipe.display.SlotDisplay;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;

import java.util.List;

/**
 * Cutting meat at the crafting table: a blade (any dagger) and one piece go in, the cuts come out, and the blade stays
 * in the grid one use more worn.
 */
public class ButcheringRecipe implements CraftingRecipe {
    private final Ingredient tool, input;
    private final ItemStack result;
    private IngredientPlacement placement;

    public ButcheringRecipe(Ingredient tool, Ingredient input, ItemStack result) {
        this.tool = tool;
        this.input = input;
        this.result = result;
    }

    public Ingredient tool() {
        return tool;
    }

    public Ingredient input() {
        return input;
    }

    public ItemStack result() {
        return result;
    }

    @Override
    public boolean matches(CraftingRecipeInput grid, World world) {
        if (grid.getStackCount() != 2) return false;
        boolean blade = false, piece = false;
        for (int i = 0; i < grid.size(); i++) {
            ItemStack stack = grid.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            if (!blade && tool.test(stack)) blade = true;
            else if (!piece && input.test(stack)) piece = true;
            else return false;
        }
        return blade && piece;
    }

    @Override
    public ItemStack craft(CraftingRecipeInput grid, RegistryWrapper.WrapperLookup lookup) {
        return result.copy();
    }

    @Override
    public DefaultedList<ItemStack> getRecipeRemainders(CraftingRecipeInput grid) {
        DefaultedList<ItemStack> left = CraftingRecipe.collectRecipeRemainders(grid);
        for (int i = 0; i < grid.size(); i++) {
            ItemStack stack = grid.getStackInSlot(i);
            if (stack.isEmpty() || !tool.test(stack)) continue;
            ItemStack worn = stack.copyWithCount(1);
            if (worn.isDamageable()) {
                worn.setDamage(worn.getDamage() + 1);
                if (worn.getDamage() >= worn.getMaxDamage()) worn = ItemStack.EMPTY;
            }
            left.set(i, worn);
            break;
        }
        return left;
    }

    @Override
    public IngredientPlacement getIngredientPlacement() {
        if (placement == null) placement = IngredientPlacement.forShapeless(List.of(tool, input));
        return placement;
    }

    @Override
    public List<RecipeDisplay> getDisplays() {
        return List.of(new ShapelessCraftingRecipeDisplay(List.of(tool.toDisplay(), input.toDisplay()),
            new SlotDisplay.StackSlotDisplay(result), new SlotDisplay.ItemSlotDisplay(Items.CRAFTING_TABLE)));
    }

    @Override
    public CraftingRecipeCategory getCategory() {
        return CraftingRecipeCategory.MISC;
    }

    @Override
    public RecipeSerializer<ButcheringRecipe> getSerializer() {
        return SERIALIZER;
    }

    public static final RecipeSerializer<ButcheringRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<ButcheringRecipe> codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Ingredient.CODEC.fieldOf("tool").forGetter(recipe -> recipe.tool),
            Ingredient.CODEC.fieldOf("ingredient").forGetter(recipe -> recipe.input),
            ItemStack.VALIDATED_CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
        ).apply(instance, ButcheringRecipe::new));
        private final PacketCodec<RegistryByteBuf, ButcheringRecipe> packetCodec = PacketCodec.tuple(
            Ingredient.PACKET_CODEC, recipe -> recipe.tool,
            Ingredient.PACKET_CODEC, recipe -> recipe.input,
            ItemStack.PACKET_CODEC, recipe -> recipe.result,
            ButcheringRecipe::new);

        @Override
        public MapCodec<ButcheringRecipe> codec() {
            return codec;
        }

        @Override
        public PacketCodec<RegistryByteBuf, ButcheringRecipe> packetCodec() {
            return packetCodec;
        }
    };
}
