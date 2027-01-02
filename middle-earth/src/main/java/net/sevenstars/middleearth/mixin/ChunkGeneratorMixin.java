package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.ChunkRandom;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.PlacedFeature;
import net.sevenstars.middleearth.world.chunkgen.ShieldedRegion;
import net.sevenstars.middleearth.world.chunkgen.StructureShield;
import org.spongepowered.asm.mixin.Debug;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

import java.util.List;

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
    private void trackStep(ChunkRandom random, long populationSeed, int index, int step, Operation<Void> original, @Share("step") LocalIntRef currentStep) {
        currentStep.set(step);
        original.call(random, populationSeed, index, step);
    }

    @WrapOperation(method = "generateFeatures", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/gen/feature/PlacedFeature;generate(Lnet/minecraft/world/StructureWorldAccess;Lnet/minecraft/world/gen/chunk/ChunkGenerator;Lnet/minecraft/util/math/random/Random;Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean shieldDecoration(PlacedFeature feature, StructureWorldAccess world, ChunkGenerator generator, Random random, BlockPos pos, Operation<Boolean> original, @Share("step") LocalIntRef currentStep) {
        if (!(world instanceof ShieldedRegion region)) {
            return original.call(feature, world, generator, random, pos);
        }
        region.middleEarth$setShielded(StructureShield.shielded(world, region.middleEarth$getPieces(), feature, currentStep.get()));
        try {
            return original.call(feature, world, generator, random, pos);
        } finally {
            region.middleEarth$setShielded(List.of());
        }
    }
}
