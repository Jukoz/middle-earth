package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.block.BlockState;
import net.minecraft.command.argument.EntityAnchorArgumentType.EntityAnchor;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.utils.BlockTagsME;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Optional;

// At its station in work hours it faces the block and works it, a stroke on an interval, for a job with work. Nothing is made
// One with no station does the same at the chore it found
// A stall is linked by the cell its animal stands in: the stables master faces it and works the floor under it, while an animal is about
// A goal and not a look set once a second, as the look control turns back to the body after two ticks
public class WorkGoal extends Goal {
    // Ticks a bout lasts, and between one stroke and the next
    private static final int BOUT = 100, BOUT_SPREAD = 100;
    private static final int STROKE = 30, STROKE_SPREAD = 10;
    // A stall with no animal this near its cell is not worked
    private static final int STALL_REACH = 3;

    private final NpcEntity npc;
    private @Nullable BlockPos link;
    // The block the strokes fall on: the link, or the floor of a stall
    private @Nullable BlockPos block;
    private long end, next;

    public WorkGoal(NpcEntity npc) {
        this.npc = npc;
        setControls(EnumSet.of(Control.MOVE, Control.LOOK));
    }

    @Override
    public boolean canStart() {
        if(!npc.startsBout() || !npc.isInPositionTargetRange())
            return false;
        link = npc.getPositionTarget();
        block = toWork(npc.getEntityWorld(), link);
        return block != null && !npc.getEntityWorld().getBlockState(block).isAir();
    }

    // The block to work at the place it holds, null when there is none
    private @Nullable BlockPos toWork(World world, BlockPos link) {
        if(!NpcSchedule.atPlace(npc))
            return null;
        if(npc.household().links().isEmpty())
            return npc.duties().doing(Duties.Kind.CHORE) && world.getBlockState(link).isIn(BlockTagsME.NPC_CHORES) ? link : null;
        Optional<NpcJob.Work> work = npc.identity().job().flatMap(job -> job.value().work());
        if(work.isEmpty())
            return null;
        // The job says it is a stall, the link does not: a cell with nothing to bump into is one, air or water or grass
        if(!work.get().stall() || !world.getBlockState(link).getCollisionShape(world, link).isEmpty())
            return link;
        return world.getEntitiesByClass(AnimalEntity.class, new Box(link).expand(STALL_REACH), Entity::isAlive).isEmpty() ? null : link.down();
    }

    @Override
    public boolean shouldContinue() {
        return npc.getEntityWorld().getTime() < end && npc.getTarget() == null && npc.hasPositionTarget() && npc.getPositionTarget().equals(link)
                && npc.isInPositionTargetRange() && !npc.getEntityWorld().getBlockState(block).isAir();
    }

    @Override
    public void start() {
        npc.getNavigation().stop();
        // Turned to the block at once, the head and the body, and then held by the look control
        npc.lookAt(EntityAnchor.EYES, Vec3d.ofCenter(link));
        npc.setBodyYaw(npc.getYaw());
        npc.holdTool(true);
        long now = npc.getEntityWorld().getTime();
        end = now + BOUT + npc.getRandom().nextInt(BOUT_SPREAD + 1);
        next = now + STROKE;
    }

    @Override
    public void stop() {
        npc.holdTool(false);
    }

    // Every second tick, so the time is the world's and not a count of goal ticks
    @Override
    public void tick() {
        Vec3d at = Vec3d.ofCenter(link);
        npc.getLookControl().lookAt(at.x, at.y, at.z);
        ServerWorld world = getServerWorld(npc);
        if(world.getTime() < next)
            return;
        next = world.getTime() + STROKE + npc.getRandom().nextInt(STROKE_SPREAD + 1);
        npc.swingHand(Hand.MAIN_HAND);
        BlockState state = world.getBlockState(block);
        BlockSoundGroup sound = state.getSoundGroup();
        // As vanilla's hit while mining
        world.playSound(null, block, sound.getHitSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1) / 8, sound.getPitch() * 0.5f);
    }
}
