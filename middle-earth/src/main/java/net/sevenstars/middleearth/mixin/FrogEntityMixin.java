package net.sevenstars.middleearth.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.entity.passive.FrogEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.sevenstars.of_beasts_and_wild_things.world.gen.EntitySpawnsWT;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(FrogEntity.class)
public abstract class FrogEntityMixin extends AnimalEntity {
    protected FrogEntityMixin(EntityType<? extends AnimalEntity> entityType, World world) {
        super(entityType, world);
    }

    @ModifyReturnValue(method = "canSpawn(Lnet/minecraft/entity/EntityType;Lnet/minecraft/world/WorldAccess;Lnet/minecraft/entity/SpawnReason;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/math/random/Random;)Z", at = @At("RETURN"))
    private static boolean allowDarkCaves(boolean canSpawn, @Local(argsOnly = true) WorldAccess world, @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) Random random) {
        return canSpawn || EntitySpawnsWT.canSpawnInDarkCave(world, pos, random);
    }

    // The normal check fails in the dark
    @Override
    public boolean canSpawn(WorldAccess world, SpawnReason spawnReason) {
        return super.canSpawn(world, spawnReason) || EntitySpawnsWT.isDarkCaveFloor(world, this.getBlockPos());
    }
}
