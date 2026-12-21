package net.sevenstars.middleearth.mixin.perf.settings;

import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.texture.GlTexture;
import net.sevenstars.middleearth.client.settings.GpuMemory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// counts each GL texture's size (all mip levels and layers) under its owner until it closes, for the F3 video memory lines
@Mixin(GlTexture.class)
public abstract class GpuTextureMemoryMixin {
    @Shadow protected boolean closed;
    @Unique private int middleearth$category = -1;
    @Unique private long middleearth$bytes;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void middleearth$count(CallbackInfo ci) {
        GpuTexture self = (GpuTexture) (Object) this;
        long bytes = 0;
        for (int mip = 0; mip < self.getMipLevels(); mip++) bytes += (long) self.getWidth(mip) * self.getHeight(mip);
        middleearth$bytes = bytes * self.getDepthOrLayers() * self.getFormat().pixelSize();
        middleearth$category = GpuMemory.categoryOf(self.getLabel(), true);
        GpuMemory.add(middleearth$category, middleearth$bytes);
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void middleearth$uncount(CallbackInfo ci) {
        if (closed || middleearth$category < 0) return;
        GpuMemory.remove(middleearth$category, middleearth$bytes);
        middleearth$category = -1;
    }
}
