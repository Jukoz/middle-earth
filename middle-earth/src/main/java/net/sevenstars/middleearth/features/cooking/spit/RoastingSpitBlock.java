package net.sevenstars.middleearth.features.cooking.spit;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.features.cooking.CookingBlockEntities;
import net.sevenstars.middleearth.features.smithing.block.coalforge.CoalForgeBlock;
import org.jetbrains.annotations.Nullable;

/**
 * A two-block roasting spit over its own stone fire bed. The head (the crank end, facing the cook) keeps the fuel and
 * the roast; the tail only carries the far end. Either half's clicks go to the head; holding use at the crank turns it.
 */
public class RoastingSpitBlock extends BlockWithEntity {
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final EnumProperty<CoalForgeBlock.Fire> FIRE = CoalForgeBlock.FIRE;
    public static final EnumProperty<Part> PART = EnumProperty.of("part", Part.class);
    // the fire bed, and the rod with the roast on it above
    private static final VoxelShape SHAPE_NS = net.minecraft.util.shape.VoxelShapes.union(Block.createCuboidShape(0, 0, 0, 16, 8, 16),
        Block.createCuboidShape(4, 8, 0, 12, 18, 16));
    private static final VoxelShape SHAPE_EW = net.minecraft.util.shape.VoxelShapes.union(Block.createCuboidShape(0, 0, 0, 16, 8, 16),
        Block.createCuboidShape(0, 8, 4, 16, 18, 12));
    // the head also outlines its crank, which reaches half a block out in front, so it can be aimed at; it never collides
    private static final java.util.Map<Direction, VoxelShape> HEAD_SHAPES = new java.util.EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Type.HORIZONTAL) {
            VoxelShape crank = switch (facing) {
                case SOUTH -> Block.createCuboidShape(5, 8, 16, 11, 18, 24);
                case WEST -> Block.createCuboidShape(-8, 8, 5, 0, 18, 11);
                case EAST -> Block.createCuboidShape(16, 8, 5, 24, 18, 11);
                default -> Block.createCuboidShape(5, 8, -8, 11, 18, 0);
            };
            HEAD_SHAPES.put(facing, net.minecraft.util.shape.VoxelShapes.union(facing.getAxis() == Direction.Axis.Z ? SHAPE_NS : SHAPE_EW, crank));
        }
    }

    public enum Part implements StringIdentifiable {
        HEAD, TAIL;

        @Override
        public String asString() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    /** The hover HUD: the fuel when looking at the fire bed (or with nothing on the spit), else the roast. */
    public static void register() {
        net.sevenstars.middleearth.wheel.CrosshairHuds.registerSource(net.sevenstars.middleearth.MiddleEarth.id("roasting_spit"), (context, args) -> {
            BlockState state = context.world().getBlockState(context.target().pos());
            if (!(state.getBlock() instanceof RoastingSpitBlock)
                || !(context.world().getBlockEntity(head(context.target().pos(), state)) instanceof RoastingSpitBlockEntity spit)) return null;
            net.minecraft.util.hit.HitResult hit = context.player().raycast(context.player().getBlockInteractionRange(), 0, false);
            boolean fire = hit.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK && hit.getPos().y - context.target().pos().getY() < 6.5 / 16;
            return spit.hud(fire);
        });
    }

    public RoastingSpitBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(FIRE, CoalForgeBlock.Fire.EMPTY).with(PART, Part.HEAD));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(RoastingSpitBlock::new);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, FIRE, PART);
    }

    /** The other half: the tail lies behind the head, away from the crank. */
    public static BlockPos partner(BlockPos pos, BlockState state) {
        Direction facing = state.get(FACING);
        return state.get(PART) == Part.HEAD ? pos.offset(facing.getOpposite()) : pos.offset(facing);
    }

    public static BlockPos head(BlockPos pos, BlockState state) {
        return state.get(PART) == Part.HEAD ? pos : pos.offset(state.get(FACING));
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        BlockPos tail = ctx.getBlockPos().offset(facing.getOpposite());
        if (!ctx.getWorld().getBlockState(tail).canReplace(ctx) || !ctx.getWorld().getWorldBorder().contains(tail)) return null;
        return getDefaultState().with(FACING, facing);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (!world.isClient()) world.setBlockState(partner(pos, state), state.with(PART, Part.TAIL), Block.NOTIFY_ALL);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
                                                   Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (!neighborPos.equals(partner(pos, state))) return state;
        boolean whole = neighborState.isOf(this) && neighborState.get(PART) != state.get(PART);
        if (!whole) return Blocks.AIR.getDefaultState();
        // the tail shows the head's fire
        return state.get(PART) == Part.TAIL ? state.with(FIRE, neighborState.get(FIRE)) : state;
    }

    // breaking the tail breaks the head, which drops the spit
    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && state.get(PART) == Part.TAIL) {
            BlockPos head = head(pos, state);
            if (world.getBlockState(head).isOf(this)) world.breakBlock(head, !player.isCreative(), player);
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (state.get(PART) == Part.HEAD) return HEAD_SHAPES.get(state.get(FACING));
        return getCollisionShape(state, world, pos, context);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(FACING).getAxis() == Direction.Axis.Z ? SHAPE_NS : SHAPE_EW;
    }

    @Override
    protected VoxelShape getCullingShape(BlockState state) {
        return net.minecraft.util.shape.VoxelShapes.empty();
    }

    /** True when a click lands on the crank: out in front of the head, on its front face, or its front five pixels. */
    public static boolean atHandle(BlockPos pos, BlockState state, BlockHitResult hit) {
        if (state.get(PART) != Part.HEAD) return false;
        Direction front = state.get(FACING);
        if (hit.getSide() == front) return true;
        net.minecraft.util.math.Vec3d local = hit.getPos().subtract(net.minecraft.util.math.Vec3d.of(pos));
        double depth = switch (front) {
            case SOUTH -> 1 - local.z;
            case WEST -> local.x;
            case EAST -> 1 - local.x;
            default -> local.z;
        };
        return depth < 5 / 16.0;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (!(world.getBlockEntity(head(pos, state)) instanceof RoastingSpitBlockEntity spit)) return ActionResult.PASS;
        ActionResult result = spit.click(world, player, atHandle(pos, state, hit));
        return result == ActionResult.PASS ? ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION : result;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        // a held item was already tried by onUseWithItem; trying it again here would repeat its message
        if (!player.getMainHandStack().isEmpty()) return ActionResult.PASS;
        if (!(world.getBlockEntity(head(pos, state)) instanceof RoastingSpitBlockEntity spit)) return ActionResult.PASS;
        return spit.click(world, player, atHandle(pos, state, hit));
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(PART) == Part.HEAD ? new RoastingSpitBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient() || state.get(PART) != Part.HEAD) return null;
        return validateTicker(type, CookingBlockEntities.ROASTING_SPIT, (w, pos, s, spit) -> spit.tick((ServerWorld) w, s));
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(FIRE) != CoalForgeBlock.Fire.LIT) return;
        double x = pos.getX() + 0.2 + random.nextDouble() * 0.6, z = pos.getZ() + 0.2 + random.nextDouble() * 0.6;
        if (random.nextInt(3) == 0) world.addParticleClient(ParticleTypes.SMOKE, x, pos.getY() + 0.45, z, 0, 0.03, 0);
        if (random.nextInt(4) == 0) world.addParticleClient(ParticleTypes.SMALL_FLAME, x, pos.getY() + 0.4, z, 0, 0.01, 0);
        if (random.nextInt(12) == 0) {
            world.playSoundClient(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BLOCK_CAMPFIRE_CRACKLE, SoundCategory.BLOCKS, 0.6F, 1.0F, false);
        }
    }
}
