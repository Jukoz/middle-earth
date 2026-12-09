package net.sevenstars.middleearth.features.generation.worldfeatures.tree.parts;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.FenceBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.enums.SlabType;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.state.StateManager;
import net.sevenstars.middleearth.features.building.block.verticalSlabs.VerticalSlabBlock;
import org.jetbrains.annotations.Nullable;

/** The shaped wood blocks of wood sets, with the tree_part flag added (default false). */
public final class TreePartBlocks {
    private TreePartBlocks() {
    }

    public static class Slab extends SlabBlock {
        public Slab(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(TreeParts.TREE_PART, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(TreeParts.TREE_PART);
        }

        // Doubling a generated slab makes it a player block, so it can't be turned into a log
        @Nullable
        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            BlockState state = super.getPlacementState(ctx);
            return state != null && state.get(TYPE) == SlabType.DOUBLE ? state.with(TreeParts.TREE_PART, false) : state;
        }
    }

    public static class VerticalSlab extends VerticalSlabBlock {
        public VerticalSlab(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(TreeParts.TREE_PART, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(TreeParts.TREE_PART);
        }

        @Nullable
        @Override
        public BlockState getPlacementState(ItemPlacementContext ctx) {
            BlockState state = super.getPlacementState(ctx);
            return state != null && state.get(DOUBLE) ? state.with(TreeParts.TREE_PART, false) : state;
        }
    }

    public static class Stairs extends StairsBlock {
        public Stairs(BlockState baseBlockState, Settings settings) {
            super(baseBlockState, settings);
            setDefaultState(getDefaultState().with(TreeParts.TREE_PART, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(TreeParts.TREE_PART);
        }
    }

    public static class Wall extends WallBlock {
        public Wall(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(TreeParts.TREE_PART, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(TreeParts.TREE_PART);
        }
    }

    public static class Fence extends FenceBlock {
        public Fence(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(TreeParts.TREE_PART, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            super.appendProperties(builder);
            builder.add(TreeParts.TREE_PART);
        }
    }
}
