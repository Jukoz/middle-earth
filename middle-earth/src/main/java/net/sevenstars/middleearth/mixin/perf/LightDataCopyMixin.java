package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.chunk.ChunkNibbleArray;
import net.sevenstars.middleearth.perf.LightSnapshotSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Block and sky light publish their snapshot through copy(); its full section-map clone becomes an incremental one. */
@Mixin(targets = {"net.minecraft.world.chunk.light.BlockLightStorage$Data", "net.minecraft.world.chunk.light.SkyLightStorage$Data"})
public abstract class LightDataCopyMixin {
    @WrapOperation(method = "copy", at = @At(value = "INVOKE",
            target = "Lit/unimi/dsi/fastutil/longs/Long2ObjectOpenHashMap;clone()Lit/unimi/dsi/fastutil/longs/Long2ObjectOpenHashMap;"))
    private Long2ObjectOpenHashMap<ChunkNibbleArray> middleearth$incrementalSnapshot(Long2ObjectOpenHashMap<ChunkNibbleArray> live,
                                                                                    Operation<Long2ObjectOpenHashMap<ChunkNibbleArray>> original) {
        return ((LightSnapshotSource) (Object) this).middleearth$snapshot(live);
    }
}
