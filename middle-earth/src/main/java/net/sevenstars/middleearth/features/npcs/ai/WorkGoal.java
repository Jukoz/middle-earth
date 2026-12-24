package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.utils.BlockTagsME;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

// Strikes the block of its station, for a job with work, or with no station the block of its errand. Nothing is made
// A stall is linked by the cell its animal stands in: the stables master faces it and works the floor under it, while an animal is about
public class WorkGoal extends BoutGoal {
    private static final int BOUT = 100;
    private static final int STROKE_SPREAD = 10;
    // A stall with no animal this near its cell is not worked
    private static final int STALL_REACH = 3;

    // The block the strokes fall on: the link, or the floor of a stall
    private @Nullable BlockPos block;

    public WorkGoal(NpcEntity npc) {
        super(npc, BOUT);
    }

    @Override
    protected boolean finds(BlockPos place) {
        block = toWork(npc.getEntityWorld(), place);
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
        if(npc.household().links().isEmpty())
            return npc.duties().doing(Duties.Kind.CHOP) ? Items.IRON_AXE : Items.AIR;
        return work().map(NpcJob.Work::tool).orElse(Items.AIR);
    }

    @Override
    protected int stroke(ServerWorld world) {
        npc.swingHand(Hand.MAIN_HAND);
        BlockSoundGroup sound = world.getBlockState(block).getSoundGroup();
        // As vanilla's hit while mining
        world.playSound(null, block, sound.getHitSound(), SoundCategory.BLOCKS, (sound.getVolume() + 1) / 8, sound.getPitch() * 0.5f);
        return STROKE + npc.getRandom().nextInt(STROKE_SPREAD + 1);
    }

    // Null when there is none
    private @Nullable BlockPos toWork(World world, BlockPos place) {
        BlockState state = world.getBlockState(place);
        if(npc.household().links().isEmpty())
            return npc.duties().doing(Duties.Kind.CHORE, Duties.Kind.GATHER, Duties.Kind.CHOP) && isErrand(state) ? place : null;
        Optional<NpcJob.Work> work = work();
        // In its free time it is somewhere else
        if(work.isEmpty() || !npc.household().links().contains(place))
            return null;
        // The job says it is a stall, the link does not: a cell with nothing to bump into is one, air or water or grass
        if(!work.get().stall() || !state.getCollisionShape(world, place).isEmpty())
            return place;
        return world.getEntitiesByClass(AnimalEntity.class, new Box(place).expand(STALL_REACH), Entity::isAlive).isEmpty() ? null : place.down();
    }

    // The block can be gone or another since the errand was chosen
    private static boolean isErrand(BlockState state) {
        return state.isIn(BlockTagsME.NPC_CHORES) || state.isIn(BlockTagsME.NPC_FORAGE) || state.isIn(BlockTags.LOGS);
    }

    private Optional<NpcJob.Work> work() {
        return npc.identity().job().flatMap(job -> job.value().work());
    }
}
