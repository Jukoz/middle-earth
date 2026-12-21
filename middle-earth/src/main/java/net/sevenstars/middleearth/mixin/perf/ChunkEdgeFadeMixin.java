package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.render.WorldRenderer;
import net.sevenstars.middleearth.client.lod.LodRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Packs the long views' edge band into each section's visibility, so terrain.fsh can dissolve the
// world's last ring into the far land instead of ending it on a chunk line
@Mixin(WorldRenderer.class)
public abstract class ChunkEdgeFadeMixin {
    // optional: a renderer that rewrites this method simply loses the fade
    @ModifyExpressionValue(method = "renderBlockLayers", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/chunk/ChunkBuilder$BuiltChunk;method_76298(J)F"))
    private float middleearth$edgeFade(float fade) {
        return LodRenderer.packChunkFade(fade);
    }
}
