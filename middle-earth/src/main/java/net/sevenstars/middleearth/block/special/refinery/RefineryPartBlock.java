package net.sevenstars.middleearth.block.special.refinery;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.transfer.v1.item.InventoryStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.sevenstars.middleearth.block.registration.DecorativeBlockRegistryME;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldView;
import org.jetbrains.annotations.Nullable;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.sevenstars.middleearth.item.items.rings.RefineryTongsItem;

/**
 * One cell of a formed refinery; each theme has its own part block, so it breaks with that theme's stone. It draws its slice of the theme's model and takes its shape from the model's cubes;
 * the block that stood here is kept by the Hearth. Using a cell works the lever, bellows or mould under the cursor (by hand only, never by
 * stepping on it);
 * breaking one brings the refinery apart and drops what this cell was built from. The bars take fuel for the fuelbox
 * behind them, and hoppers into any bottom-layer cell feed it.
 */
public class RefineryPartBlock extends Block {
    public static final MapCodec<RefineryPartBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        RefineryTheme.CODEC.fieldOf("theme").forGetter(b -> b.theme), createSettingsCodec()).apply(i, RefineryPartBlock::new));
    public static final EnumProperty<RefineryCell> PART = EnumProperty.of("part", RefineryCell.class, RefineryCell::isPart);
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    /** Only ever true on the bars: the fuelbox holds fuel, so the fire shows. */
    public static final BooleanProperty LIT = Properties.LIT;

    /**
     * Only the pot collides as a whole block, so nobody climbs into the crucible; the walls and roof round it collide
     * exactly as drawn.
     */
    private static final boolean[] SEALED = new boolean[RefineryShapes.CELLS];

    static {
        for (int i = 0; i < SEALED.length; i++) {
            SEALED[i] = RefineryLayout.PARTS.get(i).kind() == RefineryLayout.Kind.GRAY_POT;
        }
    }

    /**
     * The bars' grille is a flat plane in the model, so it gets a near-flat aiming box over it (a shape can't be
     * zero thick); outline only, so it never collides.
     */
    private static final float[][] GRILLE = {{0, 4, 13.875F, 16, 14, 14.125F}};

    private static final VoxelShape[][][] SOLID =new VoxelShape[RefineryTheme.values().length][RefineryShapes.CELLS][4];
    private static final VoxelShape[][][] OUTLINE = new VoxelShape[RefineryTheme.values().length][RefineryShapes.CELLS][4];
    private static final VoxelShape[][][] COLLISION = new VoxelShape[RefineryTheme.values().length][RefineryShapes.CELLS][4];

    private final RefineryTheme theme;

    public RefineryPartBlock(RefineryTheme theme, Settings settings) {
        super(settings);
        this.theme = theme;
        setDefaultState(getStateManager().getDefaultState().with(PART, RefineryCell.BASE_BACK).with(FACING, Direction.SOUTH).with(LIT, false));
    }

    public RefineryTheme theme() {
        return theme;
    }

    public static int cell(BlockState state) {
        return state.get(PART).ordinal();
    }

    @Override
    protected MapCodec<? extends Block> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(PART, FACING, LIT);
    }

    /** Candle-level light: the bars while the fuelbox burns and the pot cell for the molten metal the pour runs from. */
    public static int luminance(BlockState state) {
        RefineryLayout.Kind kind = RefineryLayout.PARTS.get(cell(state)).kind();
        return kind == RefineryLayout.Kind.BARS && state.get(LIT) || kind == RefineryLayout.Kind.GRAY_POT ? 3 : 0;
    }

    public static BlockState of(RefineryTheme theme, int cell, Direction front) {
        return theme.part().getDefaultState().with(PART, RefineryCell.values()[cell]).with(FACING, front);
    }

    /** The cell's solid cubes turned to the build's facing; cached per theme, cell and facing. */
    public static VoxelShape solid(RefineryTheme theme, int cell, Direction front) {
        VoxelShape[] byFacing = SOLID[theme.ordinal()][cell];
        int f = front.getHorizontalQuarterTurns();
        if (byFacing[f] == null) {
            byFacing[f] = boxes(RefineryShapes.BOXES[theme.ordinal()][cell], front);
        }
        return byFacing[f];
    }

    /** Sealed cells are whole blocks plus whatever of the model sticks out of them (the roof's overhang, the corner pillar). */
    public static VoxelShape collision(RefineryTheme theme, int cell, Direction front) {
        if (!SEALED[cell]) {
            return solid(theme, cell, front);
        }
        VoxelShape[] byFacing = COLLISION[theme.ordinal()][cell];
        int f = front.getHorizontalQuarterTurns();
        if (byFacing[f] == null) {
            byFacing[f] = VoxelShapes.union(VoxelShapes.fullCube(), solid(theme, cell, front)).simplify();
        }
        return byFacing[f];
    }

    /** The solid cubes plus the ones only meant for aiming at (the pour lever's handle). */
    public static VoxelShape outline(RefineryTheme theme, int cell, Direction front) {
        VoxelShape[] byFacing = OUTLINE[theme.ordinal()][cell];
        int f = front.getHorizontalQuarterTurns();
        if (byFacing[f] == null) {
            VoxelShape shape = VoxelShapes.union(solid(theme, cell, front), boxes(RefineryShapes.OUTLINE_ONLY[theme.ordinal()][cell], front));
            if (RefineryLayout.PARTS.get(cell).kind() == RefineryLayout.Kind.BARS) {
                shape = VoxelShapes.union(shape, boxes(GRILLE, front));
            }
            byFacing[f] = shape.simplify();
        }
        return byFacing[f];
    }

    private static VoxelShape boxes(float[][] boxes, Direction front) {
        Direction right = RefineryLayout.right(front);
        VoxelShape shape = VoxelShapes.empty();
        for (float[] b : boxes) {
            double x1 = turnX(b[0], b[2], right, front), z1 = turnZ(b[0], b[2], right, front);
            double x2 = turnX(b[3], b[5], right, front), z2 = turnZ(b[3], b[5], right, front);
            shape = VoxelShapes.union(shape, VoxelShapes.cuboid(Math.min(x1, x2) / 16, b[1] / 16, Math.min(z1, z2) / 16,
                Math.max(x1, x2) / 16, b[4] / 16, Math.max(z1, z2) / 16));
        }
        return shape.simplify();
    }

    private static double turnX(double x, double z, Direction right, Direction front) {
        return 8 + (x - 8) * right.getOffsetX() + (z - 8) * front.getOffsetX();
    }

    private static double turnZ(double x, double z, Direction right, Direction front) {
        return 8 + (x - 8) * right.getOffsetZ() + (z - 8) * front.getOffsetZ();
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return outline(theme, cell(state), state.get(FACING));
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return collision(theme, cell(state), state.get(FACING));
    }

    // sealed cells collide as full cubes, which would otherwise make the game shade them like solid stone
    @Override
    protected float getAmbientOcclusionLightLevel(BlockState state, BlockView world, BlockPos pos) {
        return 1.0F;
    }

    @Override
    protected VoxelShape getCullingShape(BlockState state) {
        return VoxelShapes.empty();
    }

    public static BlockPos hearth(BlockState state, BlockPos pos) {
        return RefineryLayout.hearthOf(pos, state.get(FACING), cell(state));
    }

    private static @Nullable RefineryHearthBlockEntity hearth(World world, BlockState state, BlockPos pos) {
        return world.getBlockEntity(hearth(state, pos)) instanceof RefineryHearthBlockEntity hearth ? hearth : null;
    }

    public static void registerEvents() {
        // sneaking with an item in hand skips the block's own use, so the bars and the pot are handled here
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            BlockState state = world.getBlockState(hit.getBlockPos());
            if (player.isSpectator() || hand != Hand.MAIN_HAND || !(state.getBlock() instanceof RefineryPartBlock)) {
                return ActionResult.PASS;
            }
            RefineryLayout.Kind kind = RefineryLayout.PARTS.get(cell(state)).kind();
            if (kind != RefineryLayout.Kind.BARS && kind != RefineryLayout.Kind.GRAY_POT && kind != RefineryLayout.Kind.CAULDRON) {
                return ActionResult.PASS;
            }
            RefineryHearthBlockEntity hearth = hearth(world, state, hit.getBlockPos());
            if (hearth == null || hearth.fuelbox() == null || hearth.controlAt(hit.getPos()) != null) {
                return ActionResult.PASS;
            }
            if (kind == RefineryLayout.Kind.CAULDRON) {
                // the basin's quenched nuggets come out by hand
                if (!world.isClient() && player instanceof ServerPlayerEntity serverPlayer) {
                    hearth.collectBasin(serverPlayer);
                }
                return ActionResult.SUCCESS;
            }
            return kind == RefineryLayout.Kind.BARS ? useBars(hearth, player, world.isClient()) : usePot(hearth, player, world.isClient());
        });
        for (Block part : DecorativeBlockRegistryME.REFINERY_PARTS) {
            ItemStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, side) -> {
                if (RefineryLayout.PARTS.get(cell(state)).up() != 0
                    || !(world.getBlockEntity(hearth(state, pos)) instanceof RefineryHearthBlockEntity hearth)) {
                    return null;
                }
                return fuelIntake(hearth);
            }, part);
        }
        ItemStorage.SIDED.registerForBlocks((world, pos, state, blockEntity, side) ->
            blockEntity instanceof RefineryHearthBlockEntity hearth ? fuelIntake(hearth) : null, DecorativeBlockRegistryME.REFINERY_HEARTH);
    }

    private static net.fabricmc.fabric.api.transfer.v1.storage.@Nullable Storage<ItemVariant> fuelIntake(RefineryHearthBlockEntity hearth) {
        RefineryFuelbox fuelbox = hearth.fuelbox();
        return fuelbox == null ? null : FilteringStorage.insertOnlyOf(InventoryStorage.of(fuelbox, null));
    }

    /**
     * Right-click with fuel feeds as much as fits; sneaking, any other item, an empty hand or a full fuelbox opens it.
     * Fuel in the off hand counts when the main hand holds none.
     */
    private static ActionResult useBars(RefineryHearthBlockEntity hearth, PlayerEntity player, boolean client) {
        RefineryFuelbox fuelbox = hearth.fuelbox();
        ItemStack held = player.getMainHandStack();
        if (!RefineryFuelbox.isFuel(held) && RefineryFuelbox.isFuel(player.getOffHandStack())) {
            held = player.getOffHandStack();
        }
        if (!player.isSneaking() && fuelbox.accepts(held)) {
            if (!client) {
                fuelbox.insert(player.isCreative() ? held.copy() : held);
                player.getEntityWorld().playSound(null, player.getBlockPos(), SoundEvents.BLOCK_STONE_PLACE,
                    SoundCategory.BLOCKS, 0.5F, 0.8F);
            }
            return ActionResult.SUCCESS;
        }
        if (!client && player instanceof ServerPlayerEntity serverPlayer) {
            hearth.openFuelbox(serverPlayer);
        }
        return ActionResult.SUCCESS;
    }

    /**
     * Right-click with metal or a catalyst puts one in; sneaking, anything else, an empty hand or a full slot for it opens
     * the crucible screen.
     */
    private static ActionResult usePot(RefineryHearthBlockEntity hearth, PlayerEntity player, boolean client) {
        RefineryCrucible crucible = hearth.crucible();
        ItemStack held = player.getMainHandStack();
        if (hearth.melt() == null && !player.isSneaking() && crucible.slotFor(held) >= 0) {
            if (!client) {
                boolean catalyst = RefineryCrucible.isCatalyst(held);
                crucible.addOne(player.isCreative() ? held.copy() : held);
                player.getEntityWorld().playSound(null, player.getBlockPos(), catalyst
                    ? SoundEvents.ITEM_BUNDLE_INSERT : SoundEvents.BLOCK_CHAIN_PLACE,
                    SoundCategory.BLOCKS, 0.6F, catalyst ? 1.0F : 0.8F);
            }
            return ActionResult.SUCCESS;
        }
        if (!client && player instanceof ServerPlayerEntity serverPlayer) {
            hearth.openCrucible(serverPlayer);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player,
                                         Hand hand, BlockHitResult hit) {
        return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        RefineryHearthBlockEntity hearth = hearth(world, state, pos);
        if (hearth == null) {
            return ActionResult.PASS;
        }
        RefineryHearthBlockEntity.Control control = hearth.controlAt(hit.getPos());
        if (control == null) {
            return ActionResult.PASS;
        }
        if (!world.isClient() && player instanceof ServerPlayerEntity serverPlayer) {
            hearth.use(control, serverPlayer);
        }
        if (control == RefineryHearthBlockEntity.Control.MOULD
            && RefineryTongsItem.isHot(hearth.mould())
            && RefineryTongsItem.offHandTongs(player)) {
            return RefineryTongsItem.swingOffHand(world, player);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public BlockState onBreak(World world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!world.isClient()) {
            RefineryHearthBlockEntity hearth = hearth(world, state, pos);
            if (hearth != null) {
                hearth.partBroken(pos, player);
            }
        }
        return super.onBreak(world, pos, state, player);
    }

    @Override
    protected void onStateReplaced(BlockState state, ServerWorld world, BlockPos pos, boolean moved) {
        RefineryHearthBlockEntity hearth = hearth(world, state, pos);
        if (hearth != null) {
            hearth.partRemoved(pos);
        }
        super.onStateReplaced(state, world, pos, moved);
    }

    @Override
    protected ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state, boolean includeData) {
        return ItemStack.EMPTY;
    }
}
