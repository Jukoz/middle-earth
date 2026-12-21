package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.option.GameOptions;
import net.sevenstars.middleearth.client.render.SectionBudget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Video memory budget: the render distance everything draws by, capped while chunk meshes are over budget
@Mixin(GameOptions.class)
public abstract class BudgetViewDistanceMixin {
    @ModifyReturnValue(method = "getClampedViewDistance", at = @At("RETURN"))
    private int middleearth$budgetCap(int clamped) {
        return SectionBudget.cap(clamped);
    }
}
