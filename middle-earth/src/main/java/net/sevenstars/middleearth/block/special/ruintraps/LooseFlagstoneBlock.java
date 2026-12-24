package net.sevenstars.middleearth.block.special.ruintraps;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

// A flagstone that sits a hair proud of its neighbours, with a crack across it. The first player to step on it springs
// its trap once: it creaks and puffs dust, the traps it works give their own tell, and a second later the floor around
// it drops into the pit below, the dart slits nearby fire, or the sluice grates open. Afterwards it lies sunken
public class LooseFlagstoneBlock extends Block {
    public static final MapCodec<LooseFlagstoneBlock> CODEC = createCodec(LooseFlagstoneBlock::new);
    public static final EnumProperty<Trap> TRAP = EnumProperty.of("trap", Trap.class);
    public static final BooleanProperty SPRUNG = BooleanProperty.of("sprung");
    private static final VoxelShape SUNKEN = Block.createCuboidShape(0, 0, 0, 16, 15, 16);
    private static final int DROP_RADIUS = 1;
    private static final int DART_REACH = 8;
    private static final int SLUICE_REACH = 10;
    private static final int TRIGGER_HEIGHT = 6;
    private static final int WARNING = 20;

    public enum Trap implements StringIdentifiable {
        DROP("drop"), DARTS("darts"), SLUICE("sluice");

        private final String name;

        Trap(String name) {
            this.name = name;
        }

        @Override
        public String asString() {
            return name;
        }
    }

    public LooseFlagstoneBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(TRAP, Trap.DROP).with(SPRUNG, false));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(TRAP, SPRUNG);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(SPRUNG) ? SUNKEN : super.getOutlineShape(state, world, pos, context);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(SPRUNG) ? SUNKEN : super.getCollisionShape(state, world, pos, context);
    }

    @Override
    public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
        if (world instanceof ServerWorld server && !state.get(SPRUNG) && entity instanceof PlayerEntity player && !player.isSpectator()) {
            world.setBlockState(pos, state.with(SPRUNG, true), Block.NOTIFY_ALL);
            world.playSound(null, pos, SoundEvents.BLOCK_STONE_BUTTON_CLICK_ON, SoundCategory.BLOCKS, 1.0f, 0.5f);
            world.playSound(null, pos, SoundEvents.BLOCK_GRINDSTONE_USE, SoundCategory.BLOCKS, 0.6f, 0.5f);
            server.spawnParticles(new BlockStateParticleEffect(ParticleTypes.FALLING_DUST, state), pos.getX() + 0.5, pos.getY() + 1.05, pos.getZ() + 0.5,
                    12, 0.6, 0.0, 0.6, 0.0);
            switch (state.get(TRAP)) {
                case DARTS -> warn(server, pos, DART_REACH, RuinTrapBlocks.DART_SLIT);
                case SLUICE -> warn(server, pos, SLUICE_REACH, RuinTrapBlocks.SLUICE_GRATE);
                default -> { }
            }
            server.scheduleBlockTick(pos, this, WARNING);
        }
        super.onSteppedOn(world, pos, state, entity);
    }

    // the stepped-on stone springs its trap once the warning has run
    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.get(SPRUNG)) return;
        switch (state.get(TRAP)) {
            case DROP -> drop(world, pos);
            case DARTS -> trigger(world, pos, DART_REACH, RuinTrapBlocks.DART_SLIT);
            case SLUICE -> trigger(world, pos, SLUICE_REACH, RuinTrapBlocks.SLUICE_GRATE);
        }
    }

    // the floor round the stone (and the stone) falls away wherever there is nothing under it; over the pit's ladder it
    // crumbles in place, so the ladder leads out through the hole. Containers and unbreakable blocks stay put, and
    // anything less than a full block (a torch, a carpet) breaks and drops rather than falling
    private static void drop(ServerWorld world, BlockPos pos) {
        world.playSound(null, pos, SoundEvents.BLOCK_GRAVEL_BREAK, SoundCategory.BLOCKS, 1.5f, 0.6f);
        for (BlockPos at : BlockPos.iterate(pos.add(-DROP_RADIUS, 0, -DROP_RADIUS), pos.add(DROP_RADIUS, 0, DROP_RADIUS))) {
            BlockState below = world.getBlockState(at.down());
            BlockState floor = world.getBlockState(at);
            if (floor.isAir() || floor.hasBlockEntity() || floor.getHardness(world, at) < 0) continue;
            if (below.isIn(BlockTags.CLIMBABLE)) world.breakBlock(at, false);
            else if (below.isAir() || !below.getFluidState().isEmpty()) {
                if (floor.isFullCube(world, at)) FallingBlockEntity.spawnFromBlock(world, at.toImmutable(), floor).dropItem = false;
                else world.breakBlock(at, true);
            }
        }
    }

    private static void trigger(ServerWorld world, BlockPos pos, int reach, Block target) {
        for (BlockPos at : BlockPos.iterate(pos.add(-reach, -1, -reach), pos.add(reach, TRIGGER_HEIGHT, reach))) {
            BlockState state = world.getBlockState(at);
            if (state.isOf(target) && target instanceof TrapTarget trap) trap.spring(world, at.toImmutable(), state);
        }
    }

    private static void warn(ServerWorld world, BlockPos pos, int reach, Block target) {
        for (BlockPos at : BlockPos.iterate(pos.add(-reach, -1, -reach), pos.add(reach, TRIGGER_HEIGHT, reach))) {
            BlockState state = world.getBlockState(at);
            if (state.isOf(target) && target instanceof TrapTarget trap) trap.warn(world, at.toImmutable(), state);
        }
    }

    interface TrapTarget {
        void spring(ServerWorld world, BlockPos pos, BlockState state);

        // the tell a moment before it springs
        void warn(ServerWorld world, BlockPos pos, BlockState state);
    }
}
