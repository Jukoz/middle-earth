package net.sevenstars.middleearth.features.farming.stake;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.CropBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemConvertible;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

import java.util.function.Supplier;

/**
 * A vine crop climbing a stake on farmland. Grows like any crop over four stages; when fruiting it is picked with an
 * empty hand, drops its fruit and falls back one stage to fruit again.
 */
public class StakedCropBlock extends CropBlock {
    public static final int MAX_AGE = 3;
    public static final IntProperty AGE = Properties.AGE_3;
    private static final VoxelShape[] SHAPES = {
        VoxelShapes.union(CropStakeBlock.OUTLINE, Block.createCuboidShape(4, 0, 4, 12, 6, 12)),
        VoxelShapes.union(CropStakeBlock.OUTLINE, Block.createCuboidShape(3, 0, 3, 13, 11, 13)),
        Block.createCuboidShape(2, 0, 2, 14, 16, 14),
        Block.createCuboidShape(2, 0, 2, 14, 16, 14)};

    private final Supplier<Item> seeds, fruit;
    private final int minFruit, maxFruit;

    public StakedCropBlock(Settings settings, Supplier<Item> seeds, Supplier<Item> fruit, int minFruit, int maxFruit) {
        super(settings);
        this.seeds = seeds;
        this.fruit = fruit;
        this.minFruit = minFruit;
        this.maxFruit = maxFruit;
    }

    @Override
    protected ItemConvertible getSeedsItem() {
        return seeds.get();
    }

    @Override
    public IntProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return MAX_AGE;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPES[state.get(AGE)];
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return CropStakeBlock.COLLISION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!isMature(state)) return ActionResult.PASS;
        if (world instanceof ServerWorld) {
            int count = minFruit + world.random.nextInt(maxFruit - minFruit + 1);
            Block.dropStack(world, pos, net.sevenstars.middleearth.features.cooking.brew.Dorwinion.picked(world, pos, new ItemStack(fruit.get(), count)));
            world.setBlockState(pos, withAge(MAX_AGE - 1), Block.NOTIFY_LISTENERS);
            world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(player, state));
        }
        world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 1.0F,
            0.8F + world.random.nextFloat() * 0.4F);
        return ActionResult.SUCCESS;
    }
}
