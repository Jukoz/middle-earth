package net.sevenstars.middleearth.features.cooking.pot;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.CampfireBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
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
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.features.cooking.CookingBlockEntities;
import org.jetbrains.annotations.Nullable;

/**
 * The crockpot. On a campfire it hangs from its frame over the flames and is heated while the fire is lit; anywhere
 * else it stands cold on its own. In a coal forge (in the coals or on a grille) it is held by the forge instead.
 */
public class CookingPotBlock extends BlockWithEntity {
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final EnumProperty<Place> PLACE = EnumProperty.of("place", Place.class);
    private static final VoxelShape STAND = Block.createCuboidShape(4, 0, 4, 12, 8, 12);
    private static final VoxelShape HANGING_NS = VoxelShapes.union(STAND, Block.createCuboidShape(0, 10, 7, 16, 12, 9));
    private static final VoxelShape HANGING_EW = VoxelShapes.union(STAND, Block.createCuboidShape(7, 10, 0, 9, 12, 16));

    public enum Place implements StringIdentifiable {
        STAND, HANGING;

        @Override
        public String asString() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public final PotKind kind;

    public CookingPotBlock(Settings settings, PotKind kind) {
        super(settings);
        this.kind = kind;
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(PLACE, Place.STAND));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(settings -> new CookingPotBlock(settings, kind));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, PLACE);
    }

    public static boolean isFire(BlockState below) {
        return below.isIn(BlockTags.CAMPFIRES);
    }

    public static boolean isLitFire(BlockState below) {
        return isFire(below) && below.getOrEmpty(CampfireBlock.LIT).orElse(false);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        boolean fire = isFire(ctx.getWorld().getBlockState(ctx.getBlockPos().down()));
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite()).with(PLACE, fire ? Place.HANGING : Place.STAND);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
                                                   Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (direction != Direction.DOWN) return state;
        return state.with(PLACE, isFire(neighborState) ? Place.HANGING : Place.STAND);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (state.get(PLACE) == Place.STAND) return STAND;
        return state.get(FACING).getAxis() == Direction.Axis.Z ? HANGING_NS : HANGING_EW;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND || stack.isEmpty()) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        PotHolder holder = PotHolder.of(world.getBlockEntity(pos));
        if (holder == null) return ActionResult.PASS;
        return PotClicks.click(world, player, holder, pos, hit.getSide()) ? ActionResult.SUCCESS : ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        PotHolder holder = PotHolder.of(world.getBlockEntity(pos));
        if (holder == null || !player.getMainHandStack().isEmpty()) return ActionResult.PASS;
        return PotClicks.click(world, player, holder, pos, hit.getSide()) ? ActionResult.SUCCESS : ActionResult.PASS;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CookingPotBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient()) return null;
        return validateTicker(type, CookingBlockEntities.COOKING_POT, (w, pos, s, pot) -> pot.tick((ServerWorld) w));
    }
}
