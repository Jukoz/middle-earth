package net.sevenstars.middleearth.block.special.ruintraps;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;
import net.minecraft.registry.Registries;
import net.sevenstars.middleearth.MiddleEarth;

// The keystone of a cracked ceiling patch. Every half second it looks for a player in the column of air under the patch;
// on finding one it trickles dust and grinds for a second and a half, then the keystone and every cracked block
// joined to it (within the patch radius) fall as rubble that hurts what it lands on
public class CrackedCeilingBlockEntity extends BlockEntity {
    private static final int LOOK_EVERY = 10;
    private static final int WARNING = 30;
    private static final int PATCH = 1;
    private static final int REACH_DOWN = 7;
    private static final float HURT_PER_BLOCK = 1.6f;
    private static final int HURT_MAX = 8;

    private int warning = -1;

    public CrackedCeilingBlockEntity(BlockPos pos, BlockState state) {
        super(RuinTrapBlocks.CRACKED_CEILING_ENTITY, pos, state);
    }

    public static void tick(World world, BlockPos pos, BlockState state, CrackedCeilingBlockEntity entity) {
        if (!(world instanceof ServerWorld server)) return;
        if (entity.warning < 0) {
            if (world.getTime() % LOOK_EVERY != Math.floorMod(pos.asLong(), LOOK_EVERY)) return;
            Box below = new Box(pos.getX() - PATCH, pos.getY() - REACH_DOWN, pos.getZ() - PATCH, pos.getX() + PATCH + 1, pos.getY(), pos.getZ() + PATCH + 1);
            if (world.getEntitiesByClass(PlayerEntity.class, below, player -> !player.isSpectator() && !player.isCreative()).isEmpty()) return;
            entity.warning = WARNING;
            world.playSound(null, pos, SoundEvents.BLOCK_GRINDSTONE_USE, SoundCategory.BLOCKS, 0.8f, 0.4f);
        }
        if (entity.warning % 4 == 0) {
            server.spawnParticles(new BlockStateParticleEffect(ParticleTypes.FALLING_DUST, state), pos.getX() + 0.5, pos.getY() - 0.05, pos.getZ() + 0.5,
                    6, PATCH + 0.3, 0.0, PATCH + 0.3, 0.0);
        }
        if (entity.warning-- > 0) return;
        collapse(server, pos);
    }

    private static void collapse(ServerWorld world, BlockPos pos) {
        BlockState rubble = Registries.BLOCK.get(MiddleEarth.id("cobbled_gneiss")).getDefaultState();
        world.playSound(null, pos, SoundEvents.BLOCK_DRIPSTONE_BLOCK_BREAK, SoundCategory.BLOCKS, 2.0f, 0.5f);
        for (BlockPos at : BlockPos.iterate(pos.add(-PATCH, 0, -PATCH), pos.add(PATCH, 0, PATCH))) {
            BlockState state = world.getBlockState(at);
            BlockState under = world.getBlockState(at.down());
            if (!state.isOf(RuinTrapBlocks.CRACKED_CEILING) || !(under.isAir() || !under.getFluidState().isEmpty())) continue;
            FallingBlockEntity stone = FallingBlockEntity.spawnFromBlock(world, at.toImmutable(), rubble);
            stone.setHurtEntities(HURT_PER_BLOCK, HURT_MAX);
            stone.dropItem = false;
        }
    }

    @Override
    protected void readData(ReadView view) {
        super.readData(view);
        warning = view.getInt("Warning", -1);
    }

    @Override
    protected void writeData(WriteView view) {
        super.writeData(view);
        if (warning >= 0) view.putInt("Warning", warning);
    }
}
