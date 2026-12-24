package net.sevenstars.middleearth.mixin.world;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.SpawnHelper;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.generation.DeepSpawner;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// vanilla spawning stops at the deeps: it picks no spots below DeepSpawner.TOP and doesn't count mobs living there
@Mixin(SpawnHelper.class)
public class DeepSpawnMixin {
    @WrapOperation(method = "getRandomPosInChunkSection", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/World;getBottomY()I"))
    private static int middleearth$aboveDeeps(World world, Operation<Integer> original) {
        int bottom = original.call(world);
        return world.getRegistryKey() == DimensionRegistryME.ME_WORLD_KEY ? Math.max(bottom, DeepSpawner.TOP) : bottom;
    }

    // a column whose top lies below DeepSpawner.TOP leaves no room above the deeps: pick TOP, which the spawn checks
    // then turn down, instead of asking for a random number in an empty range
    @WrapOperation(method = "getRandomPosInChunkSection", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/MathHelper;nextBetween(Lnet/minecraft/util/math/random/Random;II)I"))
    private static int middleearth$roomAboveDeeps(Random random, int min, int max, Operation<Integer> original) {
        return max < min ? min : original.call(random, min, max);
    }

    @WrapOperation(method = "setupSpawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/EntityType;getSpawnGroup()Lnet/minecraft/entity/SpawnGroup;"))
    private static SpawnGroup middleearth$uncountedDeeps(EntityType<?> type, Operation<SpawnGroup> original, @Local Entity entity) {
        return DeepSpawner.isDeep(entity) ? SpawnGroup.MISC : original.call(type);
    }
}
