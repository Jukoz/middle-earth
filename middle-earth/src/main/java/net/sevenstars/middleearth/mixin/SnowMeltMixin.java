package net.sevenstars.middleearth.mixin;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.SnowBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.common.weather.Climate;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Lying snow melts a layer at a time when the air it sits in is above freezing, faster the warmer it is,
// sooner by a fire; below freezing it stays. Ground whose mean never thaws (the caps) keeps its snow
@Mixin(SnowBlock.class)
public abstract class SnowMeltMixin {
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void middleearth$melt(BlockState state, ServerWorld world, BlockPos pos, Random random, CallbackInfo ci) {
        if (!DimensionRegistryME.isInMiddleEarth(world)) return;
        float t = Climate.at(world, pos);
        if (t <= 0.5f) {
            ci.cancel();
            return;
        }
        if (random.nextFloat() < Math.min(1, t / 8f)) {
            int layers = state.get(SnowBlock.LAYERS);
            // the last layer thaws back to sticky snow where it can cling, so the cover goes as it came
            if (layers <= 1) world.setBlockState(pos, net.minecraft.block.MultifaceBlock.canGrowOn(world, net.minecraft.util.math.Direction.DOWN, pos.down(), world.getBlockState(pos.down()))
                    ? net.sevenstars.middleearth.block.registration.NatureBlockRegistryME.STICKY_SNOW.getDefaultState().with(net.minecraft.block.MultifaceBlock.getProperty(net.minecraft.util.math.Direction.DOWN), true)
                    : Blocks.AIR.getDefaultState());
            else world.setBlockState(pos, state.with(SnowBlock.LAYERS, layers - 1));
        }
        ci.cancel();
    }
}
