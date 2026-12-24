package net.sevenstars.middleearth.features.smithing.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.sevenstars.middleearth.features.smithing.SmithingItems;

/**
 * A wooden quenching tub holding up to 3 levels of water or oil, filled and emptied like a cauldron (bucket = all 3
 * levels, water bottle = 1). Hot pieces are quenched in it with tongs (RefineryTongsItem.quench): water loses a level
 * per quench, oil never runs out.
 */
public class QuenchingBarrelBlock extends Block {
    public enum Content implements StringIdentifiable {
        EMPTY, WATER, OIL;

        @Override
        public String asString() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Content> CONTENT = EnumProperty.of("content", Content.class);
    public static final IntProperty LEVEL = IntProperty.of("level", 0, 3);
    public static final int FULL = 3;

    private static final VoxelShape OUTLINE = Block.createCuboidShape(1, 0, 1, 15, 16, 15);
    private static final VoxelShape COLLISION = VoxelShapes.combineAndSimplify(OUTLINE,
        Block.createCuboidShape(3, 1, 3, 13, 16, 13), BooleanBiFunction.ONLY_FIRST);

    public QuenchingBarrelBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(CONTENT, Content.EMPTY).with(LEVEL, 0));
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return createCodec(QuenchingBarrelBlock::new);
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(CONTENT, LEVEL);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return COLLISION;
    }

    public static boolean filled(BlockState state) {
        return state.getBlock() instanceof QuenchingBarrelBlock && state.get(CONTENT) != Content.EMPTY && state.get(LEVEL) > 0;
    }

    public static boolean oil(BlockState state) {
        return state.getBlock() instanceof QuenchingBarrelBlock && state.get(CONTENT) == Content.OIL;
    }

    /** One level of water used up by a quench; oil is never drained this way. */
    public static void drainWater(World world, BlockPos pos, BlockState state) {
        if (state.get(CONTENT) != Content.WATER) {
            return;
        }
        world.setBlockState(pos, with(state, Content.WATER, state.get(LEVEL) - 1));
        world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(state));
    }

    private static BlockState with(BlockState state, Content content, int level) {
        return level <= 0 ? state.with(CONTENT, Content.EMPTY).with(LEVEL, 0) : state.with(CONTENT, content).with(LEVEL, level);
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player,
                                         Hand hand, BlockHitResult hit) {
        Content content = state.get(CONTENT);
        int level = state.get(LEVEL);
        boolean empty = content == Content.EMPTY;

        if (stack.isOf(Items.WATER_BUCKET) && (empty || content == Content.WATER && level < FULL)) {
            return change(world, pos, state, player, hand, stack, with(state, Content.WATER, FULL),
                new ItemStack(Items.BUCKET), SoundEvents.ITEM_BUCKET_EMPTY, GameEvent.FLUID_PLACE);
        }
        if (stack.isOf(SmithingItems.OIL_BUCKET) && (empty || content == Content.OIL && level < FULL)) {
            return change(world, pos, state, player, hand, stack, with(state, Content.OIL, FULL),
                new ItemStack(Items.BUCKET), SoundEvents.ITEM_BUCKET_EMPTY, GameEvent.FLUID_PLACE);
        }
        if (stack.isOf(Items.BUCKET) && level == FULL) {
            ItemStack bucket = new ItemStack(content == Content.OIL ? SmithingItems.OIL_BUCKET : Items.WATER_BUCKET);
            return change(world, pos, state, player, hand, stack, with(state, Content.EMPTY, 0),
                bucket, SoundEvents.ITEM_BUCKET_FILL, GameEvent.FLUID_PICKUP);
        }
        PotionContentsComponent potion = stack.get(DataComponentTypes.POTION_CONTENTS);
        if (stack.isOf(Items.POTION) && potion != null && potion.matches(Potions.WATER)
            && (empty || content == Content.WATER && level < FULL)) {
            return change(world, pos, state, player, hand, stack, with(state, Content.WATER, level + 1),
                new ItemStack(Items.GLASS_BOTTLE), SoundEvents.ITEM_BOTTLE_EMPTY, GameEvent.FLUID_PLACE);
        }
        if (stack.isOf(Items.GLASS_BOTTLE) && content == Content.WATER && level > 0) {
            return change(world, pos, state, player, hand, stack, with(state, Content.WATER, level - 1),
                PotionContentsComponent.createStack(Items.POTION, Potions.WATER), SoundEvents.ITEM_BOTTLE_FILL, GameEvent.FLUID_PICKUP);
        }
        if (OilCauldron.pourable(stack) && (empty || content == Content.OIL && level < FULL)) {
            return change(world, pos, state, player, hand, stack, with(state, Content.OIL, level + 1),
                new ItemStack(Items.GLASS_BOTTLE), SoundEvents.ITEM_BOTTLE_EMPTY, GameEvent.FLUID_PLACE);
        }
        if (stack.isOf(Items.GLASS_BOTTLE) && content == Content.OIL && level > 0) {
            return change(world, pos, state, player, hand, stack, with(state, Content.OIL, level - 1),
                new ItemStack(SmithingItems.OIL_BOTTLE), SoundEvents.ITEM_BOTTLE_FILL, GameEvent.FLUID_PICKUP);
        }
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    private static ActionResult change(World world, BlockPos pos, BlockState state, PlayerEntity player, Hand hand,
                                       ItemStack stack, BlockState into, ItemStack result, SoundEvent sound, RegistryEntry<GameEvent> event) {
        if (!world.isClient()) {
            player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, result));
            world.setBlockState(pos, into);
            world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
            world.emitGameEvent(player, event, pos);
        }
        return ActionResult.SUCCESS;
    }
}
