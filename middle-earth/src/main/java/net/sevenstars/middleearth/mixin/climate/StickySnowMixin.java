package net.sevenstars.middleearth.mixin.climate;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.MultifaceBlock;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.WorldView;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.common.weather.Climate;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Falling snow first lies as sticky snow, the thin frost-and-patches cover; only in real cold
// (below STICK_C) does it build into layers. Near freezing, wet snow often doesn't settle at all. Sticky snow thaws
// away above freezing; a last layer melts back to sticky snow (SnowMeltMixin), so the cover goes as it came.
@Mixin(value = ServerWorld.class, priority = 900)
public abstract class StickySnowMixin {
    private static final float STICK_C = -1.5f;

    @Inject(method = "tickIceAndSnow", at = @At("HEAD"))
    private void middleearth$thawSticky(BlockPos pos, CallbackInfo ci) {
        ServerWorld world = (ServerWorld) (Object) this;
        if (!DimensionRegistryME.isInMiddleEarth(world)) return;
        BlockPos top = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING, pos);
        if (!world.getBlockState(top).isOf(NatureBlockRegistryME.STICKY_SNOW)) return;
        float t = Climate.at(world, top);
        if (t > 0.5f && world.random.nextFloat() < Math.min(1, t / 6f)) world.setBlockState(top, Blocks.AIR.getDefaultState());
    }

    // sticky snow lying in real cold may take a snow layer on top of it
    @WrapOperation(method = "tickIceAndSnow", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/biome/Biome;canSetSnow(Lnet/minecraft/world/WorldView;Lnet/minecraft/util/math/BlockPos;)Z"))
    private boolean middleearth$layerOnSticky(Biome biome, WorldView world, BlockPos pos, Operation<Boolean> original) {
        if (original.call(biome, world, pos)) return true;
        return world.getBlockState(pos).isOf(NatureBlockRegistryME.STICKY_SNOW) && biome.getPrecipitation(pos, world.getSeaLevel()) == Biome.Precipitation.SNOW
                && world.getLightLevel(net.minecraft.world.LightType.BLOCK, pos) < 10 && Blocks.SNOW.getDefaultState().canPlaceAt(world, pos);
    }

    @WrapOperation(method = "tickIceAndSnow", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/world/ServerWorld;setBlockState(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;)Z", ordinal = 2))
    private boolean middleearth$stickyFirst(ServerWorld world, BlockPos pos, BlockState snow, Operation<Boolean> original) {
        if (!DimensionRegistryME.isInMiddleEarth(world)) return original.call(world, pos, snow);
        float t = Climate.at(world, pos);
        if (world.getBlockState(pos).isOf(NatureBlockRegistryME.STICKY_SNOW)) {
            return t < STICK_C && original.call(world, pos, snow);
        }
        // wet snow near freezing: the warmer, the likelier it melts on landing
        if (t > -1 && world.random.nextFloat() > (0.5f - t) / 1.5f) return false;
        if (!MultifaceBlock.canGrowOn(world, Direction.DOWN, pos.down(), world.getBlockState(pos.down()))) return original.call(world, pos, snow);
        return world.setBlockState(pos, NatureBlockRegistryME.STICKY_SNOW.getDefaultState().with(MultifaceBlock.getProperty(Direction.DOWN), true));
    }
}
