package net.sevenstars.middleearth.features.smithing.block.shapingAnvil.dwarvenTreatedAnvil;

import net.sevenstars.middleearth.features.smithing.SmithingBlockEntities;

import com.mojang.serialization.MapCodec;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.AbstractShapingAnvilBlock;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilBlockEntity;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.stream.Stream;

public class DwarvenShapingAnvilBlock extends AbstractShapingAnvilBlock {
    private final net.sevenstars.middleearth.perf.ShapeMemo middleearth$outlineShapeMemo = new net.sevenstars.middleearth.perf.ShapeMemo();


    public DwarvenShapingAnvilBlock(Settings settings) {
        super(settings);
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(DwarvenShapingAnvilBlock::new);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        VoxelShape shape = middleearth$outlineShapeMemo.get(state);
        return shape != null ? shape : middleearth$outlineShapeMemo.put(state, middleearth$computeOutlineShape(state));
    }

    private VoxelShape middleearth$computeOutlineShape(BlockState state) {
        switch (state.get(FACING)){
            case NORTH, SOUTH -> {
                return Stream.of(
                        Block.createCuboidShape(1, 0, 1, 15, 5, 15),
                        Block.createCuboidShape(2, 5, 3, 14, 12, 13),
                        Block.createCuboidShape(0, 12, 3, 16, 16, 13),
                        Block.createCuboidShape(0, 0, 5, 2, 7, 11),
                        Block.createCuboidShape(14, 0, 5, 16, 7, 11)
                ).reduce((v1, v2) -> VoxelShapes.combineAndSimplify(v1, v2, BooleanBiFunction.OR)).get();
            }
            case EAST, WEST -> {
                return Stream.of(
                        Block.createCuboidShape(1, 0, 1, 15, 5, 15),
                        Block.createCuboidShape(3, 5, 2, 13, 12, 14),
                        Block.createCuboidShape(3, 12, 0, 13, 16, 16),
                        Block.createCuboidShape(5, 0, 14, 11, 7, 16),
                        Block.createCuboidShape(5, 0, 0, 11, 7, 2)
                ).reduce((v1, v2) -> VoxelShapes.combineAndSimplify(v1, v2, BooleanBiFunction.OR)).get();
            }
            default -> {
                return Block.createCuboidShape(1, 0, 1, 15, 16, 15);
            }
        }
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new ShapingAnvilBlockEntity(SmithingBlockEntities.TREATED_ANVIL, pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return DwarvenShapingAnvilBlock.validateTicker(world, type, SmithingBlockEntities.TREATED_ANVIL);
    }

    @Nullable
    protected static <T extends BlockEntity> BlockEntityTicker<T> validateTicker(World world, BlockEntityType<T> givenType, BlockEntityType<ShapingAnvilBlockEntity> expectedType) {
        return world.isClient() ? null : DwarvenShapingAnvilBlock.validateTicker(givenType, expectedType, ShapingAnvilBlockEntity::tick);
    }
}
