package net.sevenstars.middleearth.perf;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.entity.Entity;
import net.minecraft.entity.Leashable;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.ChunkPos;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * A mob that is idle (standing on the ground, not pathing, not fighting, not hurt, burning, swimming, leashed or
 * riding) and more than 32 blocks from every player ticks one tick in four; anything else ticks every tick. Idle far
 * mobs are most of a populated world, and nothing a player can see changes: a mob that starts walking ticks fully
 * from then on. -Dmiddleearth.activationRange=false ticks every mob every tick.
 */
public final class ActivationRange {
    public static final boolean ENABLED = PerfSettings.flag("activationRange", true);
    private static final double RANGE = 32.0;
    private static final int EVERY = 4;

    private static final Map<ServerWorld, Grid> GRIDS = new WeakHashMap<>();

    private ActivationRange() {
    }

    /** True when this tick of the entity can be skipped. Server thread. */
    public static boolean skip(ServerWorld world, Entity entity) {
        if (!(entity instanceof MobEntity mob)) return false;
        if (((world.getTime() + entity.getId()) % EVERY) == 0) return false;
        if (!mob.isOnGround() || mob.getTarget() != null || mob.isAttacking() || mob.hurtTime > 0 || mob.getAttacker() != null
                || mob.isOnFire() || mob.isTouchingWater() || mob.isInLava() || mob.hasVehicle() || mob.hasPassengers()
                || (mob instanceof Leashable leashable && leashable.isLeashed()) || !mob.getNavigation().isIdle()
                || mob.getVelocity().horizontalLengthSquared() > 1.0E-6) return false;
        return !grid(world).anyNear(entity.getX(), entity.getZ());
    }

    private static Grid grid(ServerWorld world) {
        Grid grid = GRIDS.computeIfAbsent(world, w -> new Grid());
        if (grid.time != world.getTime()) grid.rebuild(world);
        return grid;
    }

    private static final class Grid {
        long time = Long.MIN_VALUE;
        final Long2ObjectOpenHashMap<List<ServerPlayerEntity>> cells = new Long2ObjectOpenHashMap<>();

        void rebuild(ServerWorld world) {
            time = world.getTime();
            cells.clear();
            for (ServerPlayerEntity player : world.getPlayers()) {
                if (player.isSpectator()) continue;
                cells.computeIfAbsent(key(player.getX(), player.getZ()), k -> new ArrayList<>(4)).add(player);
            }
        }

        boolean anyNear(double x, double z) {
            int cx = (int) Math.floor(x / RANGE), cz = (int) Math.floor(z / RANGE);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    List<ServerPlayerEntity> players = cells.get(ChunkPos.toLong(cx + dx, cz + dz));
                    if (players == null) continue;
                    for (ServerPlayerEntity player : players) {
                        double ox = x - player.getX(), oz = z - player.getZ();
                        if (ox * ox + oz * oz <= RANGE * RANGE) return true;
                    }
                }
            }
            return false;
        }

        static long key(double x, double z) {
            return ChunkPos.toLong((int) Math.floor(x / RANGE), (int) Math.floor(z / RANGE));
        }
    }
}
