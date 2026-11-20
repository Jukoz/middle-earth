package net.sevenstars.middleearth.block.special.refinery;

import java.util.function.Consumer;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import org.jetbrains.annotations.Nullable;

/**
 * The Refinery Hearth: placed first at the bottom centre of a Metallurgic Refinery, facing whoever placed it. It checks
 * the build around it and forms the refinery once every part is in place. Empty-hand use names the next missing part
 * and toggles the client's ghost preview; with an item in hand it lets that item act, so parts can be placed against it.
 */
public class RefineryHearthBlock extends BlockWithEntity {
    public static final MapCodec<RefineryHearthBlock> CODEC = createCodec(RefineryHearthBlock::new);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    public static final BooleanProperty FORMED = BooleanProperty.of("formed");
    public static final EnumProperty<RefineryTheme> THEME = RefineryPartBlock.THEME;

    /** Set by the client entrypoint to toggle the ghost preview; does nothing on a dedicated server. */
    public static Consumer<BlockPos> previewToggle = pos -> {
    };

    public RefineryHearthBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH).with(FORMED, false)
            .with(THEME, RefineryTheme.BLACK_SPEECH));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORMED, THEME);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }

    // formed, the Hearth is the centre cell of the model and takes that cell's shape
    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return state.get(FORMED) ? RefineryPartBlock.solid(state.get(THEME), 0, state.get(FACING)) : VoxelShapes.fullCube();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return getOutlineShape(state, world, pos, context);
    }

    @Override
    protected VoxelShape getCullingShape(BlockState state) {
        return state.get(FORMED) ? VoxelShapes.empty() : VoxelShapes.fullCube();
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player,
                                         Hand hand, BlockHitResult hit) {
        return stack.isEmpty() ? ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION : ActionResult.PASS;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (world.isClient()) {
            if (!state.get(FORMED)) {
                previewToggle.accept(pos.toImmutable());
            }
        } else if (player instanceof ServerPlayerEntity serverPlayer
            && world.getBlockEntity(pos) instanceof RefineryHearthBlockEntity hearth) {
            hearth.report(serverPlayer);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new RefineryHearthBlockEntity(pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return validateTicker(type, BlockEntityRegistryME.REFINERY_HEARTH,
            world.isClient() ? RefineryHearthBlockEntity::clientTick : RefineryHearthBlockEntity::serverTick);
    }
}
