package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.settlement.Residents;

import java.util.EnumSet;

// Holds move, look and jump while it runs: vanilla's goals go on running under a sleeper
public class RestGoal extends Goal {
    // Blocks from the bed's middle at which it lies down: the walk ends beside the bed, on its other half, or on a bunk's ladder
    private static final double REACH = 2.5;
    // Ticks of its rest in which it has to find its way. After that it is in bed the moment nobody is there to see
    private static final int LOST = 3000;
    // Blocks from a player to it and to its bed at which that goes unseen
    private static final int UNSEEN = 48;

    private final NpcEntity npc;
    // World time its rest began, -1 while it is not due in bed
    private long dueSince = -1;

    public RestGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
    }

    // Not while it has someone to fight
    private boolean resting() {
        return npc.getTarget() == null && NpcSchedule.rests(npc);
    }

    private boolean near(BlockPos bed) {
        // Wherever the walk home stops counts too: a corner cell of that ring is past the reach. Its home point can still have the day's radius
        return npc.getEntityPos().squaredDistanceTo(Vec3d.ofCenter(bed)) < REACH * REACH || NpcSchedule.atStation(npc.getBlockPos(), bed);
    }

    private boolean lost(BlockPos bed) {
        World world = npc.getEntityWorld();
        return world.getTime() - dueSince > LOST && world.isPosLoaded(bed) && !world.isPlayerInRange(npc.getX(), npc.getY(), npc.getZ(), UNSEEN)
                && !world.isPlayerInRange(bed.getX(), bed.getY(), bed.getZ(), UNSEEN);
    }

    // Not taken by someone else, and still its own: a bed a player has put in the place of it is not slept in
    // One that was not woken, as after a crash, leaves its bed marked as taken: it is free with no sleeper in it
    private boolean free(BlockPos bed) {
        World world = npc.getEntityWorld();
        BlockState state = world.getBlockState(bed);
        return state.getBlock() instanceof BedBlock && Residents.tagged(world, bed)
                && (!state.get(BedBlock.OCCUPIED) || world.getEntitiesByClass(LivingEntity.class, new Box(bed), LivingEntity::isSleeping).isEmpty());
    }

    // Asleep also when loaded that way: the sleep outlives the goal
    @Override
    public boolean canStart() {
        if(npc.isSleeping())
            return true;
        // Resting means it has a bed
        if(!resting()) {
            dueSince = -1;
            return false;
        }
        if(dueSince < 0)
            dueSince = npc.getEntityWorld().getTime();
        BlockPos bed = npc.bed();
        // Not for 40 ticks after a blow, which woke it
        return npc.getRecentDamageSource() == null && (near(bed) || lost(bed)) && free(bed);
    }

    @Override
    public boolean shouldContinue() {
        return npc.isSleeping();
    }

    @Override
    public void start() {
        dueSince = -1;
        if(!npc.isSleeping()) {
            npc.getNavigation().stop();
            npc.sleep(npc.bed());
        }
    }

    @Override
    public void tick() {
        if(!resting())
            npc.wakeUp();
    }

    // A fight can push this goal aside before it has woken the sleeper
    @Override
    public void stop() {
        if(npc.isSleeping())
            npc.wakeUp();
    }
}
