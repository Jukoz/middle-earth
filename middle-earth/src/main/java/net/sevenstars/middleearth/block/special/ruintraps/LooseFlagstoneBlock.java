package net.sevenstars.middleearth.block.special.ruintraps;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.Entity;
import net.minecraft.entity.FallingBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

// A flagstone that sits a hair proud of its neighbours, with a crack across it. The first player to step on it springs
// its trap once: the floor around it drops into the pit below, the dart slits nearby fire, or the sluice grates open.
// Afterwards it lies sunken
public class LooseFlagstoneBlock extends Block {
    public static final MapCodec<LooseFlagstoneBlock> CODEC = createCodec(LooseFlagstoneBlock::new);
    public static final EnumProperty<Trap> TRAP = EnumProperty.of("trap", Trap.class);
    public static final BooleanProperty SPRUNG = BooleanProperty.of("sprung");
    private static final VoxelShape SUNKEN = Block.createCuboidShape(0, 0, 0, 16, 15, 16);
    private static final int DROP_RADIUS = 1;
    private static final int DART_REACH = 8;
    private static final int SLUICE_REACH = 10;
    private static final int TRIGGER_HEIGHT = 6;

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
    public void onSteppedOn(World world, BlockPos pos, BlockState state, Entity entity) {
        if (world instanceof ServerWorld server && !state.get(SPRUNG) && entity instanceof PlayerEntity player && !player.isSpectator()) {
            world.setBlockState(pos, state.with(SPRUNG, true), Block.NOTIFY_ALL);
            world.playSound(null, pos, SoundEvents.BLOCK_STONE_BUTTON_CLICK_ON, SoundCategory.BLOCKS, 1.0f, 0.5f);
            switch (state.get(TRAP)) {
                case DROP -> drop(server, pos);
                case DARTS -> trigger(server, pos, DART_REACH, RuinTrapBlocks.DART_SLIT);
                case SLUICE -> trigger(server, pos, SLUICE_REACH, RuinTrapBlocks.SLUICE_GRATE);
            }
        }
        super.onSteppedOn(world, pos, state, entity);
    }

    // the floor round the stone (and the stone) falls away wherever there is nothing under it
    private static void drop(ServerWorld world, BlockPos pos) {
        world.playSound(null, pos, SoundEvents.BLOCK_GRAVEL_BREAK, SoundCategory.BLOCKS, 1.5f, 0.6f);
        for (BlockPos at : BlockPos.iterate(pos.add(-DROP_RADIUS, 0, -DROP_RADIUS), pos.add(DROP_RADIUS, 0, DROP_RADIUS))) {
            BlockState below = world.getBlockState(at.down());
            BlockState floor = world.getBlockState(at);
            if (floor.isAir() || !(below.isAir() || !below.getFluidState().isEmpty())) continue;
            FallingBlockEntity.spawnFromBlock(world, at.toImmutable(), floor).dropItem = false;
        }
    }

    private static void trigger(ServerWorld world, BlockPos pos, int reach, Block target) {
        for (BlockPos at : BlockPos.iterate(pos.add(-reach, -1, -reach), pos.add(reach, TRIGGER_HEIGHT, reach))) {
            BlockState state = world.getBlockState(at);
            if (state.isOf(target) && target instanceof TrapTarget trap) trap.spring(world, at.toImmutable(), state);
        }
    }

    interface TrapTarget {
        void spring(ServerWorld world, BlockPos pos, BlockState state);
    }
}
