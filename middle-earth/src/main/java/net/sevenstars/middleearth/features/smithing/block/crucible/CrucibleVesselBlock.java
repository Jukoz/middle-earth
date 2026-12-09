package net.sevenstars.middleearth.features.smithing.block.crucible;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.jetbrains.annotations.Nullable;

/**
 * The Crucible on its own: the Foundry's open pot standing on the ground, one look for every people. It goes into the
 * Foundry's recipe and is built into the Metallurgic Refinery, which then draws it in its own theme. Set down by
 * Locking Crucible Tongs it keeps what it held; broken cooled it keeps it as an item, broken molten the metal is lost.
 */
public class CrucibleVesselBlock extends BlockWithEntity {
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;

    private static final VoxelShape SHAPE = VoxelShapes.union(Block.createCuboidShape(5, 0, 5, 11, 2, 11),
        Block.createCuboidShape(3, 2, 3, 13, 12, 13));

    public CrucibleVesselBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(CrucibleVesselBlock::new);
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new CrucibleVesselBlockEntity(pos, state);
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient() && world.getBlockEntity(pos) instanceof CrucibleVesselBlockEntity vessel) {
            vessel.setLoad(vessel.load().keptOnBreak(world, pos));
        }
        return super.onBreak(world, pos, state, player);
    }

    // items put in to melt later (on the Large Forge); tongs and blocks go on to their own use
    @Override
    protected ActionResult onUseWithItem(net.minecraft.item.ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player,
                                         net.minecraft.util.Hand hand, BlockHitResult hit) {
        if (stack.isEmpty() || stack.getItem() instanceof net.minecraft.item.BlockItem
            || net.sevenstars.middleearth.features.smithing.item.CrucibleTongsItem.isCrucibleTongs(stack)
            || net.sevenstars.middleearth.item.items.rings.RefineryTongsItem.isTongs(stack)
            || !(world.getBlockEntity(pos) instanceof CrucibleVesselBlockEntity vessel)) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        if (!(world instanceof net.minecraft.server.world.ServerWorld server)) return ActionResult.SUCCESS;
        net.sevenstars.middleearth.features.smithing.item.CrucibleLoad next = CrucibleInputs.insert(server, vessel.load(), stack, player.isSneaking(), player.isCreative());
        if (next == null) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        vessel.setLoad(next);
        world.playSound(null, pos, net.minecraft.sound.SoundEvents.BLOCK_CHAIN_HIT, net.minecraft.sound.SoundCategory.BLOCKS, 0.5F, 1.3F);
        return ActionResult.SUCCESS;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof CrucibleVesselBlockEntity vessel) || vessel.load().inputs().isEmpty()) return ActionResult.PASS;
        if (player instanceof ServerPlayerEntity server) ActionWheels.open(server, WheelTarget.block(pos, hit.getSide()));
        return ActionResult.SUCCESS;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    public BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, BlockMirror mirror) {
        return rotate(state, mirror.getRotation(state.get(FACING)));
    }
}
