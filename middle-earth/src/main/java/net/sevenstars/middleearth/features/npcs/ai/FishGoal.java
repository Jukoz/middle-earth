package net.sevenstars.middleearth.features.npcs.ai;

import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.settlement.Duties;
import net.sevenstars.middleearth.features.npcs.settlement.Errands;

// On a bank it casts, waits and reels in, with nothing on the line. There is no bobber: vanilla's needs a player
public class FishGoal extends WorkGoal {
    private static final int BOUT = 500;
    // Ticks the line is out, and between two casts
    private static final int WAIT = 100, WAIT_SPREAD = 80, REST = 30;

    private BlockPos water;
    private boolean cast;

    public FishGoal(NpcEntity npc) {
        super(npc, BOUT);
    }

    @Override
    protected boolean finds() {
        water = npc.duties().doing(Duties.Kind.FISH) ? Errands.water(npc.getEntityWorld(), link).orElse(null) : null;
        return water != null;
    }

    @Override
    protected boolean lasts() {
        return npc.getEntityWorld().getFluidState(water).isIn(FluidTags.WATER);
    }

    @Override
    protected Vec3d aim() {
        return Vec3d.ofCenter(water);
    }

    @Override
    public void start() {
        super.start();
        cast = false;
    }

    @Override
    protected int stroke(ServerWorld world) {
        cast = !cast;
        npc.swingHand(Hand.MAIN_HAND);
        play(world, npc.getBlockPos(), cast ? SoundEvents.ENTITY_FISHING_BOBBER_THROW : SoundEvents.ENTITY_FISHING_BOBBER_RETRIEVE, 0.5f);
        play(world, water, SoundEvents.ENTITY_FISHING_BOBBER_SPLASH, 0.15f);
        world.spawnParticles(ParticleTypes.SPLASH, water.getX() + 0.5, water.getY() + 1, water.getZ() + 0.5, 8, 0.1, 0, 0.1, 0);
        return cast ? WAIT + npc.getRandom().nextInt(WAIT_SPREAD + 1) : REST;
    }

    private static void play(ServerWorld world, BlockPos pos, SoundEvent sound, float volume) {
        world.playSound(null, pos, sound, SoundCategory.NEUTRAL, volume, 1);
    }
}
