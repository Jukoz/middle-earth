package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.StructureShield;
import org.spongepowered.asm.mixin.Debug;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(ChunkGenerator.class)
public class ChunkGeneratorMixin {

    @Debug(export = true)
    @ModifyArgs(method = "generateFeatures", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/math/ChunkPos;stream(Lnet/minecraft/util/math/ChunkPos;I)Ljava/util/stream/Stream;"))
    private void generateFeatures(Args args) {
        args.set(1, 4);
    }

    @WrapOperation(method = "generateFeatures", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/math/random/ChunkRandom;setDecoratorSeed(JII)V"))
    private void trackStep(ChunkRandom random, long populationSeed, int index, int step, Operation<Void> original) {
        StructureShield.setStep(step);
        original.call(random, populationSeed, index, step);
    }
}
