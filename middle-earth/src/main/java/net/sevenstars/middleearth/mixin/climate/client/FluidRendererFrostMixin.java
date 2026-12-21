package net.sevenstars.middleearth.mixin.climate.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.block.FluidRenderer;
import net.minecraft.fluid.FluidState;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.BlockRenderView;
import net.sevenstars.middleearth.common.weather.Climate;
import net.sevenstars.middleearth.features.water.RiverFlow;
import net.sevenstars.middleearth.features.water.ice.RiverIce;
import net.sevenstars.middleearth.features.water.ice.RiverIceBlocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Frost rim: surface water touching a bank or ice turns pale as the air nears that water's freezing limit. A vertex
// tint set when the chunk is meshed, so it costs nothing per frame
@Mixin(FluidRenderer.class)
public abstract class FluidRendererFrostMixin {
    private static final float[] FROST = {0.93f, 0.97f, 1.0f};
    private static final ThreadLocal<float[]> middleEarth$frost = ThreadLocal.withInitial(() -> new float[1]);
    // per thread: a few recent (cell, kind, minute) temperatures, as neighbouring water blocks share their air
    private static final ThreadLocal<long[]> middleEarth$keys = ThreadLocal.withInitial(() -> {
        long[] k = new long[16];
        java.util.Arrays.fill(k, Long.MIN_VALUE);
        return k;
    });
    private static final ThreadLocal<float[]> middleEarth$temps = ThreadLocal.withInitial(() -> new float[16]);

    @Inject(method = "render", at = @At("HEAD"))
    private void middleEarth$frostStart(BlockRenderView world, BlockPos pos, VertexConsumer consumer, BlockState block, FluidState fluid, CallbackInfo ci) {
        middleEarth$frost.get()[0] = RiverFlow.clientInMiddleEarth && fluid.isIn(FluidTags.WATER) ? middleEarth$rim(world, pos, fluid) : 0;
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void middleEarth$frostEnd(BlockRenderView world, BlockPos pos, VertexConsumer consumer, BlockState block, FluidState fluid, CallbackInfo ci) {
        middleEarth$frost.get()[0] = 0;
    }

    @WrapOperation(method = "vertex", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/VertexConsumer;color(FFFF)Lnet/minecraft/client/render/VertexConsumer;"))
    private VertexConsumer middleEarth$frostTint(VertexConsumer consumer, float r, float g, float b, float a, Operation<VertexConsumer> original) {
        float f = middleEarth$frost.get()[0];
        if (f > 0) {
            r += (FROST[0] - r) * f;
            g += (FROST[1] - g) * f;
            b += (FROST[2] - b) * f;
        }
        return original.call(consumer, r, g, b, a);
    }

    private static float middleEarth$rim(BlockRenderView world, BlockPos pos, FluidState fluid) {
        if (world.getFluidState(pos.up()).isIn(FluidTags.WATER)) return 0;
        int x = pos.getX(), z = pos.getZ();
        RiverIce.Water kind = fluid.isStill() ? RiverIce.classify(x, z) : RiverIce.Water.RAPIDS;
        if (kind == null) return 0;
        float near = (RiverIce.limit(kind) + RiverIce.FROST_RIM - middleEarth$temp(x, pos.getY(), z, kind)) / RiverIce.FROST_RIM;
        if (near <= 0) return 0;
        for (Direction d : Direction.Type.HORIZONTAL) {
            BlockPos n = pos.offset(d);
            BlockState s = world.getBlockState(n);
            if (!s.getFluidState().isIn(FluidTags.WATER) || s.isOf(RiverIceBlocks.SHEET_ICE) || world.getBlockState(n.up()).isOf(RiverIceBlocks.ICE_PAN))
                return 0.6f * Math.min(1, near);
        }
        return 0;
    }

    private static float middleEarth$temp(int x, int y, int z, RiverIce.Water kind) {
        long minute = Climate.clockTick() / 1200;
        long key = ((((long) (x >> 3) * 31 + (z >> 3)) * 31 + (y >> 3)) * 8 + kind.ordinal()) * 1_000_003L + minute;
        int slot = (int) (it.unimi.dsi.fastutil.HashCommon.mix(key) & 15);
        long[] keys = middleEarth$keys.get();
        float[] temps = middleEarth$temps.get();
        if (keys[slot] != key) {
            keys[slot] = key;
            temps[slot] = RiverIce.waterTemp(x + 0.5, y, z + 0.5, kind, Climate.clockTick(), Climate.clockTimeOfDay(), false);
        }
        return temps[slot];
    }
}
