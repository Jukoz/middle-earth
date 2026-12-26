package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.block.CrafterBlock;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.utils.ItemUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(CrafterBlock.class)
public class CrafterBlockMixin {

    // The Crafter's screen asks here too, for its preview
    @ModifyReturnValue(method = "getCraftingRecipe", at = @At("RETURN"))
    private static Optional<RecipeEntry<CraftingRecipe>> banGoldenFood(Optional<RecipeEntry<CraftingRecipe>> recipe, ServerWorld world, CraftingRecipeInput input) {
        return recipe.filter(entry -> !ItemUtil.isBannedGoldenFood(entry.value().craft(input, world.getRegistryManager()), world));
    }
}
