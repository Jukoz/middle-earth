package net.sevenstars.middleearth.features.drinks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.features.cooking.brew.DrinkVesselItem;

import java.util.Locale;
import java.util.Optional;

/**
 * A wooden plunge churn. A bucket of milk goes in; a few strokes of the dasher and the cream has risen, to be bottled off
 * as Cream, or churned on until it breaks into Butter, which comes out by hand, leaving Buttermilk to pour off.
 * Everything lives in the block state, so the client always agrees with the server.
 */
public class ButterChurnBlock extends Block {
    public static final MapCodec<ButterChurnBlock> CODEC = createCodec(ButterChurnBlock::new);
    public static final EnumProperty<Content> CONTENT = EnumProperty.of("content", Content.class);
    // strokes while churning; servings left once it is buttermilk
    public static final IntProperty COUNT = IntProperty.of("count", 0, 7);
    private static final int TO_CREAM = 4, TO_BUTTER = 6, BUTTER = 2, SERVINGS = 3;
    private static final VoxelShape SHAPE = Block.createCuboidShape(3, 0, 3, 13, 16, 13);

    public enum Content implements StringIdentifiable {
        EMPTY, MILK, CREAM, BUTTERMILK;

        @Override
        public String asString() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public ButterChurnBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(CONTENT, Content.EMPTY).with(COUNT, 0));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(CONTENT, COUNT);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        Content content = state.get(CONTENT);
        ItemStack out;
        BlockState next;
        if (content == Content.EMPTY && stack.isOf(Items.MILK_BUCKET)) {
            out = new ItemStack(Items.BUCKET);
            next = state.with(CONTENT, Content.MILK).with(COUNT, 0);
        } else if (content == Content.CREAM && stack.isOf(Items.GLASS_BOTTLE)) {
            // skimming the cream leaves only thin milk behind, which is poured away
            out = new ItemStack(DrinkIngredients.CREAM);
            next = state.with(CONTENT, Content.EMPTY).with(COUNT, 0);
        } else if (content == Content.BUTTERMILK) {
            BrewContents drink = new BrewContents(MiddleEarth.id("buttermilk"), 0, Optional.empty(), Optional.empty(), Optional.empty());
            if (stack.getItem() instanceof DrinkVesselItem && !DrinkVesselItem.isFull(stack)) out = DrinkVesselItem.fill(stack.copyWithCount(1), world, drink);
            else if (stack.isOf(Items.GLASS_BOTTLE)) out = DrinkVesselItem.bottle(world, drink);
            else return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
            int left = state.get(COUNT) - 1;
            next = left <= 0 ? state.with(CONTENT, Content.EMPTY).with(COUNT, 0) : state.with(COUNT, left);
        } else {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        if (out.isEmpty()) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        if (world.isClient()) return ActionResult.SUCCESS;
        player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, out));
        world.setBlockState(pos, next);
        world.playSound(null, pos, content == Content.EMPTY ? SoundEvents.ITEM_BUCKET_EMPTY : SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 1F, 1F);
        world.emitGameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        return ActionResult.SUCCESS;
    }

    // an empty hand works the dasher
    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        Content content = state.get(CONTENT);
        if (content != Content.MILK && content != Content.CREAM) return ActionResult.PASS;
        if (!player.getMainHandStack().isEmpty()) return ActionResult.PASS;
        if (world.isClient()) return ActionResult.SUCCESS;
        int strokes = state.get(COUNT) + 1;
        BlockState next;
        if (content == Content.MILK && strokes >= TO_CREAM) {
            next = state.with(CONTENT, Content.CREAM).with(COUNT, 0);
        } else if (content == Content.CREAM && strokes >= TO_BUTTER) {
            player.getInventory().offerOrDrop(new ItemStack(DrinkIngredients.BUTTER, BUTTER));
            next = state.with(CONTENT, Content.BUTTERMILK).with(COUNT, SERVINGS);
        } else {
            next = state.with(COUNT, strokes);
        }
        world.setBlockState(pos, next);
        world.playSound(null, pos, SoundEvents.BLOCK_WOOD_HIT, SoundCategory.BLOCKS, 0.6F, 0.7F + world.random.nextFloat() * 0.2F);
        return ActionResult.SUCCESS;
    }

    @Override
    protected boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @Override
    protected int getComparatorOutput(BlockState state, World world, BlockPos pos, Direction direction) {
        // 4 milk, 8 cream, 12 + servings left for buttermilk
        Content content = state.get(CONTENT);
        return content == Content.BUTTERMILK ? 12 + state.get(COUNT) : content.ordinal() * 4;
    }
}
