package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AnimalEntity;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.features.npcs.settlement.Spots;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

// Strikes the block of its station or its errand. Nothing is made
// A stall is the cell its animal stands in: the stables master faces it and works the floor under it, while an animal is about
public class WorkGoal extends BoutGoal {
    private static final int BOUT = 100;
    // Ticks between strokes, and after one in this many, at which it rests
    private static final int QUICK = 10, REST = 25, REST_MAX = 45, RUN = 6;
    // A stall with no animal this near its cell is not worked
    private static final int STALL_REACH = 3;

    // The block the strokes fall on: the one it went to, or the floor of a stall
    private @Nullable BlockPos block;
    private Item tool;

    public WorkGoal(NpcEntity npc) {
        super(npc, BOUT);
    }

    @Override
    protected boolean finds() {
        World world = npc.getEntityWorld();
        Optional<Item> held = npc.duties().tool(npc, world.getBlockState(place));
        if(held.isEmpty())
            return false;
        block = struck(world);
        tool = held.get();
        return block != null;
    }

    @Override
    protected boolean lasts() {
        return !npc.getEntityWorld().getBlockState(block).isAir();
    }

    @Override
    protected Vec3d aim() {
        return Vec3d.ofCenter(place);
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
        return npc.getRandom().nextInt(RUN) == 0 ? npc.getRandom().nextBetween(REST, REST_MAX) : QUICK;
    }

    // The animal can stand in a cell that holds a block. Null with no animal about
    private @Nullable BlockPos struck(World world) {
        if(!npc.duties().doing(Duties.Kind.TEND))
            return place;
        if(world.getEntitiesByClass(AnimalEntity.class, new Box(place).expand(STALL_REACH), Entity::isAlive).isEmpty())
            return null;
        return Spots.isClear(world, place) ? place.down() : place;
    }
}
