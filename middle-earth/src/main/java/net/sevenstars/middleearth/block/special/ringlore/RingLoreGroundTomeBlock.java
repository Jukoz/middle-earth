package net.sevenstars.middleearth.block.special.ringlore;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.Blocks;
import net.minecraft.block.HorizontalFacingBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import net.minecraft.world.tick.ScheduledTickView;
import net.sevenstars.middleearth.gui.rings.RingLoreTomeScreenHandler;
import net.sevenstars.middleearth.gui.rings.RingLoreTomeSource;
import net.sevenstars.middleearth.item.ToolItemsME;
import net.sevenstars.middleearth.item.items.rings.RingKnowledge;
import net.sevenstars.middleearth.item.items.rings.RingLore;
import net.sevenstars.middleearth.item.items.rings.RingLoreTomeItem;
import net.sevenstars.middleearth.registries.content.rings.RingLoreTomeRegistry;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;
import net.sevenstars.middleearth.resources.datas.rings.RingLoreTome;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A Ring Lore Tome set down on the ground, on the dwarven ground book's model. The tome item itself is kept in the block
 * entity and dropped whole when the block goes. Right-click opens it; right-click again reads it in the tome's book
 * screen; sneak + right-click closes it. Using one of its lost pages on it binds the page in. LOOK and WEAR pick the
 * model; a datapack tome with a texture the block doesn't know shows as Craft of the Mírdain.
 */
public class RingLoreGroundTomeBlock extends BlockWithEntity {
    public static final MapCodec<RingLoreGroundTomeBlock> CODEC = createCodec(RingLoreGroundTomeBlock::new);
    public static final EnumProperty<Direction> FACING = HorizontalFacingBlock.FACING;
    public static final BooleanProperty OPEN = BooleanProperty.of("open");
    public static final EnumProperty<Look> LOOK = EnumProperty.of("look", Look.class);
    public static final IntProperty WEAR = IntProperty.of("wear", 0, 2);

    private static final VoxelShape OPEN_X = Block.createCuboidShape(2, 0, 0, 14, 5, 16);
    private static final VoxelShape OPEN_Z = Block.createCuboidShape(0, 0, 2, 16, 5, 14);
    private static final VoxelShape CLOSED_X = Block.createCuboidShape(2, 0, 3, 14, 5, 13);
    private static final VoxelShape CLOSED_Z = Block.createCuboidShape(3, 0, 2, 13, 5, 14);

    public enum Look implements StringIdentifiable {
        CRAFT_OF_THE_MIRDAIN("craft_of_the_mirdain"),
        FORBIDDEN_ARTS_AND_KNOWLEDGE("forbidden_arts_and_knowledge");

        private final String texture;

        Look(String texture) {
            this.texture = texture;
        }

        @Override
        public String asString() {
            return texture;
        }

        public static Look of(String texture) {
            for (Look look : values()) {
                if (look.texture.equals(texture)) {
                    return look;
                }
            }
            return CRAFT_OF_THE_MIRDAIN;
        }
    }

    public RingLoreGroundTomeBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH).with(OPEN, false)
                .with(LOOK, Look.CRAFT_OF_THE_MIRDAIN).with(WEAR, 0));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, LOOK, WEAR);
    }

    /** The state a tome stack is set down as, facing {@code facing}. */
    public BlockState stateFor(ItemStack tome, RegistryWrapper.WrapperLookup lookup, Direction facing) {
        Look look = RingLoreTomeRegistry.get(lookup, RingLore.tome(tome)).map(RingLoreTome::texture).map(Look::of)
                .orElse(Look.CRAFT_OF_THE_MIRDAIN);
        return getDefaultState().with(FACING, facing).with(LOOK, look).with(WEAR, RingLore.wear(tome, lookup));
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new RingLoreGroundTomeBlockEntity(pos, state);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!(world.getBlockEntity(pos) instanceof RingLoreGroundTomeBlockEntity ground) || ground.getStack().isEmpty()) {
            return ActionResult.PASS;
        }
        if (!state.get(OPEN) || player.isSneaking()) {
            if (!world.isClient()) {
                world.setBlockState(pos, state.cycle(OPEN), Block.NOTIFY_ALL);
                world.playSound(null, pos, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.BLOCKS, 1.0F, state.get(OPEN) ? 0.8F : 1.0F);
            }
            return ActionResult.SUCCESS;
        }
        ItemStack tome = ground.getStack();
        if (player instanceof ServerPlayerEntity serverPlayer) {
            Text title = RingLoreTomeItem.title(tome, world.getRegistryManager());
            BlockPos at = pos.toImmutable();
            serverPlayer.openHandledScreen(new ExtendedScreenHandlerFactory<RingLoreTomeSource>() {
                @Override
                public RingLoreTomeSource getScreenOpeningData(ServerPlayerEntity opener) {
                    return RingLoreTomeSource.ofBlock(at);
                }

                @Override
                public Text getDisplayName() {
                    return title;
                }

                @Override
                public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity opener) {
                    return new RingLoreTomeScreenHandler(syncId, inventory, RingLoreTomeSource.ofBlock(at));
                }
            });
            world.playSound(null, pos, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.BLOCKS, 1.0F, 0.8F);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player,
                                         Hand hand, BlockHitResult hit) {
        RegistryKey<RingLorePage> page = RingLore.page(stack);
        if (page == null || !(world.getBlockEntity(pos) instanceof RingLoreGroundTomeBlockEntity ground)
                || !RingLore.canBind(ground.getStack(), page, world.getRegistryManager())) {
            return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        if (!world.isClient()) {
            ItemStack tome = ground.getStack().copy();
            RingLore.bind(tome, List.of(page));
            ground.setStack(tome);
            if (player instanceof ServerPlayerEntity serverPlayer) {
                RingKnowledge.learn(serverPlayer, RingLore.tome(tome), List.of(page));
            }
            int wear = RingLore.wear(tome, world.getRegistryManager());
            if (wear != state.get(WEAR)) {
                world.setBlockState(pos, state.with(WEAR, wear), Block.NOTIFY_ALL);
            }
            stack.decrementUnlessCreative(1, player);
            world.playSound(null, pos, SoundEvents.ITEM_BOOK_PAGE_TURN, SoundCategory.BLOCKS, 1.0F, 0.9F);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        if (world.getBlockEntity(pos) instanceof RingLoreGroundTomeBlockEntity ground && !ground.getStack().isEmpty()) {
            return ground.getStack().copy();
        }
        return new ItemStack(ToolItemsME.RING_LORE_TOME);
    }

    @Override
    protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        return Block.sideCoversSmallSquare(world, pos.down(), Direction.UP);
    }

    @Override
    protected BlockState getStateForNeighborUpdate(BlockState state, WorldView world, ScheduledTickView tickView, BlockPos pos,
                                                   Direction direction, BlockPos neighborPos, BlockState neighborState, Random random) {
        if (direction == Direction.DOWN && !state.canPlaceAt(world, pos)) {
            return Blocks.AIR.getDefaultState();
        }
        return super.getStateForNeighborUpdate(state, world, tickView, pos, direction, neighborPos, neighborState, random);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        boolean x = state.get(FACING).getAxis() == Direction.Axis.X;
        if (state.get(OPEN)) {
            return x ? OPEN_X : OPEN_Z;
        }
        return x ? CLOSED_X : CLOSED_Z;
    }

    @Override
    protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return state.with(FACING, rotation.rotate(state.get(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, BlockMirror mirror) {
        return state.rotate(mirror.getRotation(state.get(FACING)));
    }
}
