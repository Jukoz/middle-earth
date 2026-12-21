package net.sevenstars.middleearth.mixin.climate;

import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkRegion;
import net.minecraft.world.gen.feature.TreeFeature;
import net.minecraft.world.gen.feature.TreeFeatureConfig;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.sevenstars.middleearth.common.weather.TreeHardiness;
import net.sevenstars.middleearth.features.generation.worldfeatures.tree.procedural.Growth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Worldgen trees stay inside their species' cold limit (TreeHardiness); saplings and /place are left alone
@Mixin(TreeFeature.class)
public abstract class TreeHardinessMixin {
    @Inject(method = "generate(Lnet/minecraft/world/gen/feature/util/FeatureContext;)Z", at = @At("HEAD"), cancellable = true)
    private void middleearth$hardiness(FeatureContext<TreeFeatureConfig> context, CallbackInfoReturnable<Boolean> cir) {
        if (!(context.getWorld() instanceof ChunkRegion)) return;
        BlockPos o = context.getOrigin();
        BlockState log = context.getConfig().trunkProvider.get(net.minecraft.util.math.random.Random.create(o.asLong()), o); // own random: the tree's shape keeps its sequence
        if (!TreeHardiness.survives(log, o.getX(), o.getY(), o.getZ())) {
            Growth.setForestMaturity(null);
            cir.setReturnValue(false);
        }
    }
}
