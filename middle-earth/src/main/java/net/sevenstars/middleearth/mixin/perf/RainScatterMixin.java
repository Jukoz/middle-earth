package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.WeatherRendering;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

// Vanilla draws rain as one camera-facing strip a block wide on every column's centre, so neighbouring strips overlap
// or gap in step and line up into bright and dark vertical bands at some view angles. Each column's strip gets its own
// fixed sideways nudge and width, from the column's position, so the overlaps scatter instead of lining up.
@Mixin(WeatherRendering.class)
public abstract class RainScatterMixin {
    // locals of renderPieces: 10/11 the strip centre, 16/17 its half-width along x/z, 18/19 and 22/23 its edges
    @ModifyVariable(method = "renderPieces", at = @At(value = "STORE"), index = 16)
    private float middleearth$widthX(float half, @Local(index = 10) float x, @Local(index = 11) float z, @Local(argsOnly = true) Vec3d cam) {
        return half * middleearth$width(x, z, cam);
    }

    @ModifyVariable(method = "renderPieces", at = @At(value = "STORE"), index = 17)
    private float middleearth$widthZ(float half, @Local(index = 10) float x, @Local(index = 11) float z, @Local(argsOnly = true) Vec3d cam) {
        return half * middleearth$width(x, z, cam);
    }

    @ModifyVariable(method = "renderPieces", at = @At(value = "STORE"), index = 18)
    private float middleearth$west(float edge, @Local(index = 10) float x, @Local(index = 11) float z, @Local(argsOnly = true) Vec3d cam) {
        return edge + middleearth$nudge(x, z, cam, 0);
    }

    @ModifyVariable(method = "renderPieces", at = @At(value = "STORE"), index = 19)
    private float middleearth$east(float edge, @Local(index = 10) float x, @Local(index = 11) float z, @Local(argsOnly = true) Vec3d cam) {
        return edge + middleearth$nudge(x, z, cam, 0);
    }

    @ModifyVariable(method = "renderPieces", at = @At(value = "STORE"), index = 22)
    private float middleearth$north(float edge, @Local(index = 10) float x, @Local(index = 11) float z, @Local(argsOnly = true) Vec3d cam) {
        return edge + middleearth$nudge(x, z, cam, 1);
    }

    @ModifyVariable(method = "renderPieces", at = @At(value = "STORE"), index = 23)
    private float middleearth$south(float edge, @Local(index = 10) float x, @Local(index = 11) float z, @Local(argsOnly = true) Vec3d cam) {
        return edge + middleearth$nudge(x, z, cam, 1);
    }

    @Unique
    private static float middleearth$width(float x, float z, Vec3d cam) {
        return 0.7f + 0.4f * middleearth$hash(x, z, cam, 2);
    }

    @Unique
    private static float middleearth$nudge(float x, float z, Vec3d cam, int axis) {
        return (middleearth$hash(x, z, cam, axis) - 0.5f) * 0.6f;
    }

    // 0..1 from the strip's block column (x and z are its centre relative to the camera) and a salt
    @Unique
    private static float middleearth$hash(float x, float z, Vec3d cam, int salt) {
        long cx = MathHelper.floor(x + cam.x), cz = MathHelper.floor(z + cam.z);
        long h = cx * 0x9E3779B97F4A7C15L ^ cz * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 31)) * 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h & 0xFFFF) / 65535f;
    }
}
