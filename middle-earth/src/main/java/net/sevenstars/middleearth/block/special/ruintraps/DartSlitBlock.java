package net.sevenstars.middleearth.block.special.ruintraps;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.projectile.ArrowEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

// Gneiss brickwork with a dark slit in it. When a loose flagstone nearby is sprung it looses a short volley of burning
// darts out of its face, one every few ticks. A moment before, the mechanism behind it rattles and breathes dust
public class DartSlitBlock extends Block implements LooseFlagstoneBlock.TrapTarget {
    public static final MapCodec<DartSlitBlock> CODEC = createCodec(DartSlitBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final IntProperty SHOTS = IntProperty.of("shots", 0, 5);
    private static final int VOLLEY = 5;
    private static final int INTERVAL = 8;
    private static final float SPEED = 1.6f;
    private static final float SPREAD = 4.0f;
    private static final float BURN_SECONDS = 4.0f;

    public DartSlitBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(SHOTS, 0));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, SHOTS);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext context) {
        return getDefaultState().with(FACING, context.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override
    public void spring(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.get(SHOTS) > 0) return;
        world.setBlockState(pos, state.with(SHOTS, VOLLEY), Block.NOTIFY_LISTENERS);
        world.scheduleBlockTick(pos, this, 1);
    }

    @Override
    public void warn(ServerWorld world, BlockPos pos, BlockState state) {
        if (state.get(SHOTS) > 0) return;
        Direction facing = state.get(FACING);
        world.playSound(null, pos, SoundEvents.BLOCK_CHAIN_STEP, SoundCategory.BLOCKS, 1.2f, 0.6f);
        world.playSound(null, pos, SoundEvents.BLOCK_DISPENSER_FAIL, SoundCategory.BLOCKS, 0.6f, 0.7f);
        world.spawnParticles(ParticleTypes.SMOKE, pos.getX() + 0.5 + facing.getOffsetX() * 0.55, pos.getY() + 0.5, pos.getZ() + 0.5 + facing.getOffsetZ() * 0.55,
                6, 0.05, 0.1, 0.05, 0.01);
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int shots = state.get(SHOTS);
        if (shots == 0) return;
        Direction facing = state.get(FACING);
        double x = pos.getX() + 0.5 + facing.getOffsetX() * 0.7;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5 + facing.getOffsetZ() * 0.7;
        ArrowEntity dart = new ArrowEntity(world, x, y, z, new ItemStack(Items.ARROW), null);
        dart.pickupType = PersistentProjectileEntity.PickupPermission.DISALLOWED;
        dart.setOnFireFor(BURN_SECONDS);
        dart.setVelocity(facing.getOffsetX(), 0.02, facing.getOffsetZ(), SPEED, SPREAD);
        world.spawnEntity(dart);
        world.playSound(null, pos, SoundEvents.BLOCK_DISPENSER_LAUNCH, SoundCategory.BLOCKS, 1.0f, 1.2f);
        world.setBlockState(pos, state.with(SHOTS, shots - 1), Block.NOTIFY_LISTENERS);
        if (shots > 1) world.scheduleBlockTick(pos, this, INTERVAL);
    }
}
