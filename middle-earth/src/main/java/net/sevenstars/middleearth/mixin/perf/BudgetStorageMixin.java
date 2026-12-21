package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.render.WorldRenderer;
import net.sevenstars.middleearth.client.render.SectionBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// The section storage keeps the player's own render distance, so a budget step never reloads (rebuilds) the world
@Mixin(WorldRenderer.class)
public abstract class BudgetStorageMixin {
    @WrapOperation(method = {"reload", "updateCamera"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/GameOptions;getClampedViewDistance()I"))
    private int middleearth$fullDistance(GameOptions options, Operation<Integer> original) {
        SectionBudget.beginBypass();
        try {
            return original.call(options);
        } finally {
            SectionBudget.endBypass();
        }
    }
}
