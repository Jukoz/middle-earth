package net.sevenstars.middleearth.mixin.perf;

import net.minecraft.client.render.chunk.BlockBufferBuilderPool;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Each build holds a buffer until the render thread uploads it, so builds per frame never exceed the pool; twice the
// cores keeps the builder threads fed between uploads
@Mixin(BlockBufferBuilderPool.class)
public abstract class BuildBufferPoolMixin {
    @ModifyVariable(method = "allocate", at = @At("HEAD"), argsOnly = true)
    private static int middleearth$morePool(int max) {
        return max * 2;
    }
}
