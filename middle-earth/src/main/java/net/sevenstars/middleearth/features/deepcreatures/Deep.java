package net.sevenstars.middleearth.features.deepcreatures;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.sevenstars.middleearth.light.HeldLights;

// Shared checks for the deep creatures: light, held lights, their own death-message damage.
public final class Deep {
    public static final int LIT = 7;

    private Deep() {
    }

    public static int blockLight(World world, BlockPos pos) {
        return world.getLightLevel(LightType.BLOCK, pos);
    }

    public static boolean carriesLight(PlayerEntity player) {
        return HeldLights.held(player) != null || HeldLights.active(player.getEntityWorld(), player.getMainHandStack()) != null;
    }

    // block light where it stands, or a player carrying a light close by
    public static boolean inLight(Entity entity, double carriedRange) {
        World world = entity.getEntityWorld();
        if (blockLight(world, entity.getBlockPos()) >= LIT || blockLight(world, BlockPos.ofFloored(entity.getEyePos())) >= LIT) return true;
        Box near = entity.getBoundingBox().expand(carriedRange);
        return !world.getEntitiesByClass(PlayerEntity.class, near, p -> !p.isSpectator() && carriesLight(p)).isEmpty();
    }

    public static boolean isBreakableLight(BlockState state) {
        return state.isIn(DeepCreatures.BREAKABLE_LIGHTS);
    }

    // torches and candles are snuffed out with nothing left
    public static boolean snuffedOut(BlockState state) {
        return state.isIn(DeepCreatures.STEALABLE_TORCHES) || state.isIn(BlockTags.CANDLES);
    }

    public static DamageSource source(ServerWorld world, RegistryKey<DamageType> key, Entity attacker) {
        return new DamageSource(world.getRegistryManager().getOrThrow(RegistryKeys.DAMAGE_TYPE).getOrThrow(key), attacker);
    }

    public static boolean hit(ServerWorld world, LivingEntity attacker, Entity target, RegistryKey<DamageType> key, float amount) {
        boolean hit = target.damage(world, source(world, key, attacker), amount);
        if (hit) attacker.onAttacking(target);
        return hit;
    }
}
