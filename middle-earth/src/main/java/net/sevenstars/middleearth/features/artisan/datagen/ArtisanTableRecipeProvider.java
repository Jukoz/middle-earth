package net.sevenstars.middleearth.features.artisan.datagen;

import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryWrapper;
import net.sevenstars.middleearth.common.metal.MetalTypes;
import net.sevenstars.middleearth.datageneration.providers.recipes.RecipeProvider;
import net.sevenstars.middleearth.item.utils.SmithingTrimPatternsME;

import java.util.concurrent.CompletableFuture;

public abstract class ArtisanTableRecipeProvider extends RecipeProvider {
    private final CompletableFuture<RegistryWrapper.WrapperLookup> registryLookup;

    protected ArtisanTableRecipeProvider(FabricDataOutput output, CompletableFuture<RegistryWrapper.WrapperLookup> registriesFuture) {
        super(output, registriesFuture);

        this.registryLookup = registriesFuture;
    }

    protected ItemStack part(Item item, MetalTypes metal) {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponentTypes.TRIM, SmithingTrimPatternsME.smithingPart(this.registryLookup.join(), metal.getTrimMaterial()));
        return stack;
    }
}
