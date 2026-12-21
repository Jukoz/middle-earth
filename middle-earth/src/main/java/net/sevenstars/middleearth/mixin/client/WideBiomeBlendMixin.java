package net.sevenstars.middleearth.mixin.client;

import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.ColorResolver;
import net.sevenstars.middleearth.client.render.WideBiomeBlend;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientWorld.class)
public abstract class WideBiomeBlendMixin {
    @Inject(method = "calculateColor", at = @At("HEAD"), cancellable = true)
    private void middleearth$wideBlend(BlockPos pos, ColorResolver resolver, CallbackInfoReturnable<Integer> cir) {
        Integer color = WideBiomeBlend.color((ClientWorld) (Object) this, pos, resolver);
        if (color != null) cir.setReturnValue(color);
    }
}
