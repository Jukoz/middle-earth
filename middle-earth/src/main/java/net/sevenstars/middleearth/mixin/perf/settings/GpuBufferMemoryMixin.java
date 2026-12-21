package net.sevenstars.middleearth.mixin.perf.settings;

import com.mojang.blaze3d.buffers.GpuBuffer;
import net.minecraft.client.gl.GlGpuBuffer;
import net.sevenstars.middleearth.client.settings.GpuMemory;
import java.util.function.Supplier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// counts each GL buffer's size under its owner (from the debug label) until it closes, for the F3 video memory lines
@Mixin(GlGpuBuffer.class)
public abstract class GpuBufferMemoryMixin {
    @Shadow protected boolean closed;
    @Shadow @Final protected Supplier<String> debugLabelSupplier;
    @Unique private int middleearth$category = -1;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void middleearth$count(CallbackInfo ci) {
        middleearth$category = GpuMemory.categoryOf(debugLabelSupplier == null ? null : debugLabelSupplier.get(), false);
        if (middleearth$category >= 0) GpuMemory.add(middleearth$category, ((GpuBuffer) (Object) this).size());
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void middleearth$uncount(CallbackInfo ci) {
        if (closed || middleearth$category < 0) return;
        GpuMemory.remove(middleearth$category, ((GpuBuffer) (Object) this).size());
        middleearth$category = -1;
    }
}
