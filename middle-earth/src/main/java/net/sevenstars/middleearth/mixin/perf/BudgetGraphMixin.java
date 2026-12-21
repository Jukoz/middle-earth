package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.render.ChunkRenderingDataPreparer;
import net.sevenstars.middleearth.client.render.SectionBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The visible-section search stops at the budget's drawn distance, so sections past it are neither drawn nor rebuilt
@Mixin(ChunkRenderingDataPreparer.class)
public abstract class BudgetGraphMixin {
    @ModifyExpressionValue(method = "isWithinViewDistance", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/BuiltChunkStorage;getViewDistance()I"))
    private int middleearth$budgetRadius(int storageRadius) {
        return SectionBudget.graphRadius(storageRadius);
    }
}
