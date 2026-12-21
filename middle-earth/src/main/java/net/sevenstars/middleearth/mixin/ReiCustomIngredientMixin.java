package net.sevenstars.middleearth.mixin;

import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.recipe.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * REI shows a Fabric custom ingredient as its bare items, dropping the components it asks for: a steel or mithril rod
 * or plate (a generic one whose trim is the metal) showed as a plain rod or plate. Fabric's own display of the
 * ingredient keeps the components, so REI is given that. Only applies when REI is installed.
 */
@Pseudo
@Mixin(targets = "me.shedaniel.rei.fabric.PlatformAdapterImpl", remap = false)
public class ReiCustomIngredientMixin {
    // REI internals may change between versions; then REI keeps its own display
    @Inject(method = "fromIngredient", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void middleEarth$keepComponents(Ingredient ingredient, CallbackInfoReturnable<EntryIngredient> cir) {
        if (ingredient.getCustomIngredient() != null) {
            EntryIngredient shown = EntryIngredients.ofSlotDisplay(ingredient.toDisplay());
            if (!shown.isEmpty()) {
                cir.setReturnValue(shown);
            }
        }
    }
}
