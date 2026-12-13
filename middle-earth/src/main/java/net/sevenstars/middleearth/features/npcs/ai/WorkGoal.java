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
import net.sevenstars.middleearth.features.npcs.NpcIdentity;
import net.sevenstars.middleearth.features.npcs.NpcSchedule;
import net.sevenstars.middleearth.features.npcs.classes.data.StationKind;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.List;
import java.util.Optional;

// At its station in work hours it faces the block and works it, a stroke on an interval, and only for a job with station kinds. Nothing is made.
// A stall is linked by the cell its animal was put in: the stables master faces that cell and works the floor under it, while an animal is still about
// A goal and not a look set once a second: the look control turns back to the body after two ticks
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

    // Once a second, and one try in three: a pause between bouts of a few seconds, in which it can glance at someone passing
    @Override
    public boolean canStart() {
        if((npc.age + npc.getId()) % 20 != 0 || npc.getRandom().nextInt(3) != 0 || npc.getTarget() != null || npc.hasVehicle())
            return false;
        // The anchor is the link only once setHome has moved it there
        Optional<BlockPos> current = NpcSchedule.link(npc);
        if(current.isEmpty() || !npc.getPositionTarget().equals(current.get()) || !npc.isInPositionTargetRange())
            return false;
        List<StationKind> stations = npc.getIdentity().flatMap(NpcIdentity::job).map(job -> job.value().stations()).orElse(List.of());
        if(stations.isEmpty())
            return false;
        link = current.get();
        World world = npc.getEntityWorld();
        // The job says it is a stall, the link does not: a cell with nothing to bump into is one, air or water or grass
        boolean stall = stations.contains(StationKind.STALL) && world.getBlockState(link).getCollisionShape(world, link).isEmpty();
        if(stall && world.getEntitiesByClass(AnimalEntity.class, new Box(link).expand(STALL_REACH), Entity::isAlive).isEmpty())
            return false;
        block = stall ? link.down() : link;
        return !world.getBlockState(block).isAir();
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
        long now = npc.getEntityWorld().getTime();
        end = now + BOUT + npc.getRandom().nextInt(BOUT_SPREAD + 1);
        next = now + STROKE;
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
