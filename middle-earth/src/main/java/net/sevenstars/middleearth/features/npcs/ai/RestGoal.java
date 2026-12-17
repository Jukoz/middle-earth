package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.block.BedBlock;
import net.minecraft.block.BlockState;
import net.minecraft.entity.ai.brain.Activity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.settlement.Residents;

import java.util.EnumSet;
import java.util.Optional;

// Holds move, look and jump while it runs: vanilla's goals go on running under a sleeper
public class RestGoal extends Goal {
    // Blocks from the bed's middle at which it lies down: the walk ends beside the bed, or on its other half
    private static final double REACH = 2.5;

    private final NpcEntity npc;

    public RestGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK, Control.JUMP));
    }

    // Not while it has someone to fight
    private boolean resting() {
        return npc.getTarget() == null && NpcSchedule.activity(npc).equals(Optional.of(Activity.REST));
    }

    private boolean near(BlockPos bed) {
        return npc.getEntityPos().squaredDistanceTo(Vec3d.ofCenter(bed)) < REACH * REACH;
    }

    // Not taken by someone else, and still its own: a bed a player has put in the place of it is not slept in
    private boolean free(BlockPos bed) {
        BlockState state = npc.getEntityWorld().getBlockState(bed);
        return state.getBlock() instanceof BedBlock && !state.get(BedBlock.OCCUPIED) && Residents.tagged(npc.getEntityWorld(), bed);
    }

    // Asleep also when loaded that way: the sleep outlives the goal
    @Override
    public boolean canStart() {
        if(npc.isSleeping())
            return true;
        // Resting means it has a bed
        if(!resting())
            return false;
        BlockPos bed = npc.household().bed().orElseThrow();
        // Not for 40 ticks after a blow, which woke it
        return npc.getRecentDamageSource() == null && near(bed) && free(bed);
    }

    @Override
    public boolean shouldContinue() {
        return npc.isSleeping();
    }

    @Override
    public void start() {
        if(!npc.isSleeping()) {
            npc.getNavigation().stop();
            npc.sleep(npc.household().bed().orElseThrow());
        }
    }

    @Override
    public void tick() {
        if(resting())
            return;
        npc.wakeUp();
        // Wounds heal overnight, not for one called to a fight
        if(npc.getTarget() == null)
            npc.setHealth(npc.getMaxHealth());
    }

    // A fight can push this goal aside before it has woken the sleeper
    @Override
    public void stop() {
        if(npc.isSleeping())
            npc.wakeUp();
    }
}
