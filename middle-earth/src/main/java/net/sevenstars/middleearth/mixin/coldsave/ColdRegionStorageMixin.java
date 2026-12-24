package net.sevenstars.middleearth.mixin.coldsave;

import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.storage.RegionBasedStorage;
import net.minecraft.world.storage.RegionFile;
import net.sevenstars.middleearth.perf.coldsave.ColdSaves;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;

// every read and save of a region passes here first: one that is being packed has its packing called off
@Mixin(RegionBasedStorage.class)
public abstract class ColdRegionStorageMixin {
    @Shadow @Final private Path directory;

    @Inject(method = "getRegionFile", at = @At("HEAD"))
    private void middleearth$touchCold(ChunkPos pos, CallbackInfoReturnable<RegionFile> cir) {
        ColdSaves.touch(directory, pos.getRegionX(), pos.getRegionZ());
    }
}
