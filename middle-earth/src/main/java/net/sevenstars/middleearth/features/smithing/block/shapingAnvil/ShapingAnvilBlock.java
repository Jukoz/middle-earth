package net.sevenstars.middleearth.features.smithing.block.shapingAnvil;

import com.mojang.serialization.MapCodec;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.EnumProperty;
import net.sevenstars.middleearth.features.smithing.item.SmithingHammerItem;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.stat.Stats;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.function.Supplier;

public class ShapingAnvilBlock extends BlockWithEntity {
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;

    private final Map<Direction, VoxelShape> shapes;
    private final Supplier<BlockEntityType<? extends ShapingAnvilBlockEntity>> blockEntityType;

    // The shape is for an anvil facing north. The type is a supplier because it is registered after the blocks
    public ShapingAnvilBlock(VoxelShape shape, Supplier<BlockEntityType<? extends ShapingAnvilBlockEntity>> blockEntityType, Settings settings) {
        this(VoxelShapes.createHorizontalFacingShapeMap(shape), blockEntityType, settings);
    }

    private ShapingAnvilBlock(Map<Direction, VoxelShape> shapes, Supplier<BlockEntityType<? extends ShapingAnvilBlockEntity>> blockEntityType, Settings settings) {
        super(settings);
        this.shapes = shapes;
        this.blockEntityType = blockEntityType;
        this.setDefaultState(((this.stateManager.getDefaultState()).with(FACING, Direction.NORTH)));
    }

    @Override
    protected MapCodec<? extends ShapingAnvilBlock> getCodec() {
        return createCodec(settings -> new ShapingAnvilBlock(this.shapes, this.blockEntityType, settings));
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return this.shapes.get(state.get(FACING));
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return this.blockEntityType.get().instantiate(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world instanceof ServerWorld serverWorld ? validateTicker(type, this.blockEntityType.get(),
                (tickedWorld, pos, tickedState, entity) -> ShapingAnvilBlockEntity.tick(serverWorld, pos, tickedState, entity)) : null;
    }

    @Override
    protected BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        ItemScatterer.onStateReplaced(state, world, pos);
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
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Nullable
    public BlockState getPlacementState(ItemPlacementContext ctx) {
        return this.getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        Inventory blockEntity = (Inventory) world.getBlockEntity(pos);

        if (!world.isClient()) {
            if (player.getMainHandStack().isEmpty() && !blockEntity.getStack(0).isEmpty()) {
                player.equipStack(EquipmentSlot.MAINHAND, blockEntity.getStack(0));
                blockEntity.removeStack(0);
            } else {
                NamedScreenHandlerFactory screenHandlerFactory = state.createScreenHandlerFactory(world, pos);
                if (screenHandlerFactory != null) {
                    player.openHandledScreen(screenHandlerFactory);
                }
            }
        }

        return ActionResult.SUCCESS;
    }

    @Override
    protected void onBlockBreakStart(BlockState state, World world, BlockPos pos, PlayerEntity player) {
        ItemStack stack = player.getEquippedStack(EquipmentSlot.MAINHAND);
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if (world instanceof ServerWorld serverWorld) {
            if (stack.getItem() instanceof SmithingHammerItem hammer && player.getAttackCooldownProgress(0.5f) > 0.9f) {
                player.incrementStat(Stats.USED.getOrCreateStat(hammer));
                stack.use(world, player, Hand.MAIN_HAND);
                if (blockEntity instanceof ShapingAnvilBlockEntity shapingAnvilBlockEntity) {
                    shapingAnvilBlockEntity.bonk(serverWorld, stack);
                }
                // After the bonk, a broken hammer has no enchantments left
                stack.damage(1, player, EquipmentSlot.MAINHAND);
            }
        }
    }
}
