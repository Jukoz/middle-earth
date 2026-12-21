package net.sevenstars.middleearth.mixin.trees;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.feature.ConfiguredFeature;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.TreeAgeing;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Procedural trees grown from a sapling lean young, and are grown from a stored seed so bonemeal can age them later.
// In Middle-earth the vanilla oak sapling grows ME's oak instead
@Mixin(SaplingGenerator.class)
public abstract class SaplingGrowthMixin {
    @Inject(method = "generate", at = @At("HEAD"))
    private void middleearth$startSapling(CallbackInfoReturnable<Boolean> cir) {
        Growth.setGrowingSapling(true);
    }

    @Inject(method = "generate", at = @At("RETURN"))
    private void middleearth$endSapling(CallbackInfoReturnable<Boolean> cir) {
        Growth.setGrowingSapling(false);
    }

    @WrapOperation(method = "generate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/gen/feature/ConfiguredFeature;generate(Lnet/minecraft/world/StructureWorldAccess;Lnet/minecraft/world/gen/chunk/ChunkGenerator;Lnet/minecraft/util/math/random/Random;Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean middleearth$growRecorded(ConfiguredFeature<?, ?> feature, StructureWorldAccess world, ChunkGenerator generator,
                                             Random random, BlockPos pos, Operation<Boolean> original) {
        if (world instanceof ServerWorld server) {
            feature = TreeAgeing.middleEarthStandIn(server, feature);
            if (TreeAgeing.isProcedural(feature)) return TreeAgeing.growSapling(server, feature, random, pos);
        }
        return original.call(feature, world, generator, random, pos);
    }
}
