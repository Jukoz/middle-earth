package net.sevenstars.middleearth.features.npcs;

import net.minecraft.entity.EntityType;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.fluid.FluidState;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

// The bobber on an NPC's line: vanilla's removes itself without a player. It catches nothing
public class NpcBobberEntity extends ProjectileEntity {
    // Ticks in the air, and what it falls by in each
    private static final int FLIGHT = 14;
    private static final double GRAVITY = 0.03;
    // Blocks it rises and sinks on the water
    private static final double BOB = 0.05;

    public NpcBobberEntity(EntityType<? extends NpcBobberEntity> type, World world) {
        super(type, world);
    }

    // Thrown so that it comes down on the water
    public static NpcBobberEntity cast(NpcEntity npc, BlockPos water) {
        World world = npc.getEntityWorld();
        NpcBobberEntity bobber = new NpcBobberEntity(NpcEntityTypes.BOBBER, world);
        bobber.setOwner(npc);
        bobber.setPosition(npc.getEyePos());
        Vec3d way = Vec3d.ofCenter(water).subtract(npc.getEyePos());
        bobber.setVelocity(way.multiply(1.0 / FLIGHT).add(0, GRAVITY * (FLIGHT + 1) / 2, 0));
        world.spawnEntity(bobber);
        return bobber;
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {}

    // A current would move it each tick, and each move counts as a new splash
    @Override
    public boolean isPushedByFluids() {
        return false;
    }

    // On both sides, so that it flies and bobs between the server's updates
    @Override
    public void tick() {
        super.tick();
        World world = getEntityWorld();
        if(!world.isClient() && !(getOwner() instanceof NpcEntity npc && npc.isAlive() && npc.getMainHandStack().isOf(Items.FISHING_ROD))) {
            discard();
            return;
        }
        BlockPos pos = getBlockPos();
        FluidState fluid = world.getFluidState(pos);
        if(!fluid.isIn(FluidTags.WATER)) {
            setVelocity(getVelocity().add(0, -GRAVITY, 0));
            setPosition(getEntityPos().add(getVelocity()));
            return;
        }
        if(getVelocity().lengthSquared() > 0 && world instanceof ServerWorld server) {
            playSound(SoundEvents.ENTITY_FISHING_BOBBER_SPLASH, 0.15f, 1);
            server.spawnParticles(ParticleTypes.SPLASH, getX(), pos.getY() + 1, getZ(), 8, 0.1, 0, 0.1, 0);
        }
        setVelocity(Vec3d.ZERO);
        double depth = fluid.getHeight(world, pos) - BOB * (1.5 + MathHelper.sin(world.getTime() * 0.15f));
        // Not below the block, as in the shallowest water it would sink into the ground
        setPosition(getX(), pos.getY() + Math.max(depth, 0), getZ());
    }
}
