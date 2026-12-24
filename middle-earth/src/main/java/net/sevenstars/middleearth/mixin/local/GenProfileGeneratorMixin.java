package net.sevenstars.middleearth.mixin.local;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.noise.NoiseConfig;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.StructureShield;
import net.sevenstars.middleearth.features.generation.chunkgen.profile.GenProfile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Stage timers in the Middle-earth chunk generator
@Mixin(MiddleEarthChunkGenerator.class)
public class GenProfileGeneratorMixin {
    @Inject(method = "buildSurface", at = @At("HEAD"))
    private void me$surfaceStart(ChunkRegion region, StructureAccessor structures, NoiseConfig noiseConfig, Chunk chunk, CallbackInfo ci) {
        GenProfile.push();
    }

    @Inject(method = "buildSurface", at = @At("RETURN"))
    private void me$surfaceEnd(ChunkRegion region, StructureAccessor structures, NoiseConfig noiseConfig, Chunk chunk, CallbackInfo ci) {
        GenProfile.pop("STAGE terrain+caves (buildSurface)");
    }

    @Inject(method = "generateFeatures", at = @At("HEAD"))
    private void me$featuresStart(StructureWorldAccess world, Chunk chunk, StructureAccessor accessor, CallbackInfo ci) {
        GenProfile.push();
    }

    @Inject(method = "generateFeatures", at = @At("RETURN"))
    private void me$featuresEnd(StructureWorldAccess world, Chunk chunk, StructureAccessor accessor, CallbackInfo ci) {
        GenProfile.pop("STAGE features+structure placing (generateFeatures)");
    }

    @WrapOperation(method = "generateFeatures", at = @At(value = "INVOKE",
            target = "Lnet/sevenstars/middleearth/features/generation/chunkgen/StructureShield;around(Lnet/minecraft/world/StructureWorldAccess;Lnet/minecraft/util/math/ChunkPos;Ljava/lang/Runnable;)V"))
    private void me$shieldToggle(StructureWorldAccess world, ChunkPos center, Runnable decorate, Operation<Void> original) {
        if (GenProfile.shieldOff) decorate.run();
        else original.call(world, center, decorate);
    }
}
