package net.sevenstars.middleearth.mixin.client;

import net.minecraft.client.render.item.property.numeric.CompassState;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.item.ItemStack;
import net.minecraft.util.HeldItemContext;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.features.world.taurnufuin.TaurNuFuin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// inside Taur-nu-Fuin a compass wanders as it does in the Nether
@Mixin(CompassState.class)
public abstract class CompassStateMixin {
    @Shadow
    protected abstract float getAimlessAngle(int seed, long time);

    @Inject(method = "getAngle", at = @At("HEAD"), cancellable = true)
    private void middleearth$bewilder(ItemStack stack, ClientWorld world, int seed, HeldItemContext context, CallbackInfoReturnable<Float> cir) {
        if (context != null && world != null && TaurNuFuin.bewilders(world, BlockPos.ofFloored(context.getEntityPos()))) {
            cir.setReturnValue(getAimlessAngle(seed, world.getTime()));
        }
    }
}
