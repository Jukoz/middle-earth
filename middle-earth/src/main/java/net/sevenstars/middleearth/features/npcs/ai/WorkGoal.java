package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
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
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

// Strikes the block of its station, for a job with work, or with no station the block of its errand. Nothing is made
// A stall is linked by the cell its animal stands in: the stables master faces it and works the floor under it, while an animal is about
public class WorkGoal extends BoutGoal {
    private static final int BOUT = 100;
    // Ticks between strokes, and after one in this many, at which it rests
    private static final int QUICK = 12, REST = 50, REST_SPREAD = 30, RUN = 4;
    // A stall with no animal this near its cell is not worked
    private static final int STALL_REACH = 3;

    // The block the strokes fall on: the link, or the floor of a stall
    private @Nullable BlockPos block;
    private Item tool = Items.AIR;

    public WorkGoal(NpcEntity npc) {
        super(npc, BOUT);
    }

    @Override
    protected boolean finds(BlockPos place) {
        World world = npc.getEntityWorld();
        if(NpcSchedule.atTrade(npc)) {
            Optional<NpcJob.Work> work = npc.identity().job().flatMap(job -> job.value().work());
            block = work.map(found -> struck(world, place, found.stall())).orElse(null);
            tool = work.map(NpcJob.Work::tool).orElse(Items.AIR);
        } else {
            block = npc.duties().worksAt(world.getBlockState(place)) ? place : null;
            tool = npc.duties().doing(Duties.Kind.CHOP) ? Items.IRON_AXE : Items.AIR;
        }
        return block != null;
    }

    @Override
    protected boolean lasts() {
        return !npc.getEntityWorld().getBlockState(block).isAir();
    }

    @Override
    protected Vec3d aim() {
        return Vec3d.ofCenter(link);
    }

    @Override
    protected Item tool() {
        return tool;
    }

    @Override
    protected int stroke(ServerWorld world) {
        npc.swingHand(Hand.MAIN_HAND);
        BlockSoundGroup sound = world.getBlockState(block).getSoundGroup();
        // As vanilla's hit while mining
        world.playSound(null, block, sound.getHitSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1) / 8, sound.getPitch() * 0.5f);
        return npc.getRandom().nextInt(RUN) == 0 ? REST + npc.getRandom().nextInt(REST_SPREAD + 1) : QUICK;
    }

    // The job says it is a stall, the link does not: a cell with nothing to bump into is one, air or water or grass. Null with no animal about
    private static @Nullable BlockPos struck(World world, BlockPos place, boolean stall) {
        if(!stall || !world.getBlockState(place).getCollisionShape(world, place).isEmpty())
            return place;
        return world.getEntitiesByClass(AnimalEntity.class, new Box(place).expand(STALL_REACH), Entity::isAlive).isEmpty() ? null : place.down();
    }
}
