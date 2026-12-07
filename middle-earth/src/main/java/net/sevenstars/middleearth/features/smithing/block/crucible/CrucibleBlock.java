package net.sevenstars.middleearth.features.smithing.block.crucible;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockRenderType;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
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
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.sevenstars.middleearth.features.smithing.block.SmithingStyle;
import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.block.Blocks;

/**
 * The crucible: one item places a brick pit hearth (the hoist of its lid in the two blocks above), the flue and the
 * casting bench in a row to the right of the smith, its front toward them. Breaking any part takes the whole and
 * drops the one item. The hearth's block entity holds everything; the other parts only point to it.
 * <p>
 * Model frame: front is south, x runs from the hearth toward the bench, in pixels from the hearth block's corner.
 */
public class CrucibleBlock extends BlockWithEntity {
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final EnumProperty<CruciblePart> PART = EnumProperty.of("part", CruciblePart.class);
    public static final EnumProperty<CrucibleMould> MOULD = EnumProperty.of("mould", CrucibleMould.class);
    public static final BooleanProperty LIT = Properties.LIT;
    // the block light each part gives, set by the block entity: the hearth's candle glow, the hoist's hot pot
    public static final IntProperty LIGHT = IntProperty.of("light", 0, 15);
    private static final Map<CruciblePart, Map<Direction, VoxelShape>> OUTLINES = new EnumMap<>(CruciblePart.class);
    private static final Map<CruciblePart, Map<Direction, VoxelShape>> COLLISIONS = new EnumMap<>(CruciblePart.class);

    static {
        for (CruciblePart part : CruciblePart.values()) {
            Map<Direction, VoxelShape> outline = new EnumMap<>(Direction.class), collision = new EnumMap<>(Direction.class);
            for (Direction facing : Direction.Type.HORIZONTAL) {
                switch (part) {
                    case HEARTH -> {
                        outline.put(facing, VoxelShapes.fullCube());
                        collision.put(facing, VoxelShapes.fullCube());
                    }
                    case HOIST_LOW, HOIST_HIGH -> {
                        // the lid, pot, crank and gears hang here: their space catches the look, which CrucibleSection
                        // then sorts by the model itself; only the arms are solid
                        outline.put(facing, shape(facing, new double[]{1, 0, 0, 15, 16, 16}, new double[]{3, 0, 16, 14, 16, 22}));
                        collision.put(facing, shape(facing, new double[]{7, 0, 0, 9, 16, 2}, new double[]{7, 0, 14, 9, 16, 16}));
                    }
                    case FLUE -> {
                        VoxelShape s = shape(facing, new double[]{0, 0, 0, 8, 16, 16}, new double[]{8, 0, 0, 16, 11, 16},
                            new double[]{8, 11, 6, 10, 13, 10});
                        outline.put(facing, s);
                        collision.put(facing, s);
                    }
                    case BENCH -> {
                        VoxelShape s = shape(facing, new double[]{0, 0, 0, 8, 11, 16});
                        outline.put(facing, s);
                        collision.put(facing, s);
                    }
                }
            }
            OUTLINES.put(part, outline);
            COLLISIONS.put(part, collision);
        }
    }

    public final SmithingStyle style;

    public CrucibleBlock(Settings settings) {
        this(settings, SmithingStyle.STANDARD);
    }

    public CrucibleBlock(Settings settings, SmithingStyle style) {
        super(settings);
        this.style = style;
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.SOUTH).with(PART, CruciblePart.HEARTH)
            .with(MOULD, CrucibleMould.INGOT).with(LIT, false).with(LIGHT, 0));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(settings -> new CrucibleBlock(settings, style));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, MOULD, LIT, LIGHT);
    }

    @Override
    protected int getOpacity(BlockState state) {
        // the hearth's walls and lid keep its fire in; the funnel and bench stay open, or their hollows would go dark
        return state.get(PART) == CruciblePart.HEARTH ? 15 : super.getOpacity(state);
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    /** Blockstate y rotation of the model (authored with its front to the south). */
    public static int yRotation(Direction facing) {
        return switch (facing) {
            case WEST -> 90;
            case NORTH -> 180;
            case EAST -> 270;
            default -> 0;
        };
    }

    /** The model's +x (toward the bench) in the world. */
    public static Direction along(Direction facing) {
        return facing.rotateYCounterclockwise();
    }

    public static BlockPos partPos(BlockPos hearth, Direction facing, CruciblePart part) {
        return hearth.offset(along(facing), part.along).up(part.up);
    }

    public static BlockPos hearthPos(BlockPos pos, BlockState state) {
        CruciblePart part = state.get(PART);
        return pos.offset(along(state.get(FACING)), -part.along).down(part.up);
    }

    /** A world point in the model frame, in pixels from the hearth block's corner. */
    public static Vec3d toModel(Vec3d world, BlockPos hearth, Direction facing) {
        double dx = (world.x - hearth.getX() - 0.5) * 16, dz = (world.z - hearth.getZ() - 0.5) * 16;
        double t = Math.toRadians(yRotation(facing));
        double mx = dx * Math.cos(t) + dz * Math.sin(t), mz = -dx * Math.sin(t) + dz * Math.cos(t);
        return new Vec3d(mx + 8, (world.y - hearth.getY()) * 16, mz + 8);
    }

    /** A model-frame point (pixels from the hearth block's corner) in the world. */
    public static Vec3d toWorld(double mx, double my, double mz, BlockPos hearth, Direction facing) {
        double dx = mx - 8, dz = mz - 8, t = -Math.toRadians(yRotation(facing));
        double wx = dx * Math.cos(t) + dz * Math.sin(t), wz = -dx * Math.sin(t) + dz * Math.cos(t);
        return new Vec3d(hearth.getX() + 0.5 + wx / 16, hearth.getY() + my / 16, hearth.getZ() + 0.5 + wz / 16);
    }

    private static VoxelShape shape(Direction facing, double[]... boxes) {
        VoxelShape out = VoxelShapes.empty();
        double t = -Math.toRadians(yRotation(facing));
        for (double[] b : boxes) {
            double[] xs = new double[2], zs = new double[2];
            double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
            for (double x : new double[]{b[0], b[3]}) {
                for (double z : new double[]{b[2], b[5]}) {
                    double dx = x - 8, dz = z - 8;
                    double rx = 8 + dx * Math.cos(t) + dz * Math.sin(t), rz = 8 - dx * Math.sin(t) + dz * Math.cos(t);
                    minX = Math.min(minX, rx); maxX = Math.max(maxX, rx);
                    minZ = Math.min(minZ, rz); maxZ = Math.max(maxZ, rz);
                }
            }
            out = VoxelShapes.union(out, Block.createCuboidShape(Math.round(minX), b[1], Math.round(minZ), Math.round(maxX), b[4], Math.round(maxZ)));
        }
        return out;
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINES.get(state.get(PART)).get(state.get(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return COLLISIONS.get(state.get(PART)).get(state.get(FACING));
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction facing = ctx.getHorizontalPlayerFacing().getOpposite();
        BlockPos hearth = ctx.getBlockPos();
        World world = ctx.getWorld();
        for (CruciblePart part : CruciblePart.values()) {
            BlockPos at = partPos(hearth, facing, part);
            if (!world.getWorldBorder().contains(at) || at.getY() >= world.getTopYInclusive()
                || part != CruciblePart.HEARTH && !world.getBlockState(at).canReplace(ctx)) {
                return null;
            }
        }
        return getDefaultState().with(FACING, facing);
    }

    @Override
    public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.onPlaced(world, pos, state, placer, stack);
        if (world.isClient()) return;
        for (CruciblePart part : CruciblePart.values()) {
            if (part != CruciblePart.HEARTH) {
                world.setBlockState(partPos(pos, state.get(FACING), part), state.with(PART, part), Block.NOTIFY_ALL);
            }
        }
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        // a part other than the hearth breaks the hearth, so the one item drops from its loot
        if (!world.isClient() && state.get(PART) != CruciblePart.HEARTH) {
            BlockPos hearth = hearthPos(pos, state);
            if (world.getBlockState(hearth).isOf(this)) {
                world.breakBlock(hearth, !player.isCreative(), player);
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        BlockPos hearth = hearthPos(pos, state);
        if (state.get(PART) == CruciblePart.HEARTH && world.getBlockEntity(pos) instanceof CrucibleBlockEntity crucible) {
            crucible.dropContents(world, pos);
        }
        Direction facing = state.get(FACING);
        for (CruciblePart part : CruciblePart.values()) {
            BlockPos at = partPos(hearth, facing, part);
            BlockState there = world.getBlockState(at);
            if (!at.equals(pos) && there.isOf(this) && there.get(FACING) == facing && there.get(PART) == part) {
                world.setBlockState(at, Blocks.AIR.getDefaultState(), Block.NOTIFY_ALL | Block.SKIP_DROPS);
            }
        }
        super.onStateReplaced(state, world, pos, moved);
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return state.get(PART) == CruciblePart.HEARTH ? new CrucibleBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (state.get(PART) != CruciblePart.HEARTH) return null;
        return validateTicker(type, SmithingBlockEntities.FOUNDRY, world.isClient()
            ? (w, pos, s, crucible) -> crucible.clientTick(w)
            : (w, pos, s, crucible) -> crucible.serverTick((ServerWorld) w, s));
    }

    public static @Nullable CrucibleBlockEntity hearthOf(World world, BlockPos pos, BlockState state) {
        if (!(state.getBlock() instanceof CrucibleBlock)) return null;
        return world.getBlockEntity(hearthPos(pos, state)) instanceof CrucibleBlockEntity crucible ? crucible : null;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (state.get(PART) == CruciblePart.HEARTH && state.get(LIT) && random.nextDouble() < 0.1) {
            world.playSoundClient(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.BLOCK_FURNACE_FIRE_CRACKLE,
                SoundCategory.BLOCKS, 1.0F, 1.0F, false);
            Vec3d door = toWorld(8, 3, 16.2, pos, state.get(FACING));
            world.addParticleClient(ParticleTypes.SMOKE, door.x, door.y, door.z, 0, 0.01, 0);
        }
    }
}
