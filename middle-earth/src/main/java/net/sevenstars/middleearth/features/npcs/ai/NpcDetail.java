package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.sevenstars.middleearth.entity.ai.brain.MemoryModulesME;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.world.performance.PerformancePreset;
import org.jetbrains.annotations.Nullable;

/**
 * How much an NPC thinks, by distance from the nearest player, with the edges taken from the Performance preset:
 * full detail close by, reduced detail (a think every 20 ticks and short path hops) further out, held in place beyond.
 * NPCs that are fighting, fleeing, recently hurt, raiding, hunting, escorting, imprisoned or riding always get full
 * detail, and a follower takes its leader's band so a party stays together. Sleepers think every 20 ticks wherever they are.
 */
public final class NpcDetail {
    public enum Band { FULL, REDUCED, HELD }

    public static final int RECHECK_TICKS = 20;
    public static final int FULL_THINK_TICKS = 2;
    public static final int SLOW_THINK_TICKS = 20;
    public static final int HOP_LENGTH = 16;
    public static final int HURT_TICKS = 20 * 30;

    private NpcDetail() {}

    public static Band byDistance(double squaredDistance, PerformancePreset preset) {
        if (squaredDistance <= (double) preset.fullDetailRange * preset.fullDetailRange)
            return Band.FULL;
        if (squaredDistance <= (double) preset.reducedDetailRange * preset.reducedDetailRange)
            return Band.REDUCED;
        return Band.HELD;
    }

    /** The band from distance, unless an exception or the party leader's band decides it. */
    public static Band choose(double squaredDistance, PerformancePreset preset, boolean alwaysFull, @Nullable Band leaderBand) {
        if (alwaysFull)
            return Band.FULL;
        return leaderBand != null ? leaderBand : byDistance(squaredDistance, preset);
    }

    public static Band choose(NpcEntity npc, PerformancePreset preset) {
        if (alwaysFull(npc))
            return Band.FULL;
        Band leaderBand = null;
        if (npc.getPartyLeader() != null && npc.getEntityWorld() instanceof ServerWorld world) {
            var leader = world.getEntity(npc.getPartyLeader());
            if (leader instanceof PlayerEntity)
                return Band.FULL;
            if (leader instanceof NpcEntity leaderNpc && leaderNpc.isAlive())
                leaderBand = leaderNpc.getDetail();
        }
        return choose(nearestPlayerSquared(npc), preset, false, leaderBand);
    }

    public static boolean alwaysFull(NpcEntity npc) {
        return npc.getTarget() != null || npc.getHuntTarget() != null || npc.age - npc.getLastAttackedTime() < HURT_TICKS && npc.getLastAttackedTime() > 0
                || npc.isPrisoner() || npc.isConfined() || npc.isEscorting() || npc.hasVehicle() || npc.hasPassengers()
                || npc.getBrain().hasMemoryModule(MemoryModulesME.FLEEING_FROM) || NpcBrain.isRaidRunning(npc);
    }

    public static double nearestPlayerSquared(NpcEntity npc) {
        double nearest = Double.MAX_VALUE;
        for (PlayerEntity player : npc.getEntityWorld().getPlayers())
            if (!player.isSpectator())
                nearest = Math.min(nearest, npc.squaredDistanceTo(player));
        return nearest;
    }

    public static int thinkEvery(NpcEntity npc) {
        return npc.isSleeping() || npc.getDetail() == Band.REDUCED ? SLOW_THINK_TICKS : FULL_THINK_TICKS;
    }
}
