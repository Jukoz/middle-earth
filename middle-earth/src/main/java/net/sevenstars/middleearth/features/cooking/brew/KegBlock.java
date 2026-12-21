package net.sevenstars.middleearth.features.cooking.brew;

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
import net.minecraft.particle.ParticleTypes;
import net.minecraft.particle.TintedParticleEffect;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.CookingBlockEntities;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.CrosshairHuds;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * A keg (a thin barrel with a tap). Right-click with a bottle or bucket of base to fill it, with an empty tankard, cup
 * or bottle to draw a drink once it ages, with a sign to sign it, empty-handed for its wheel (pour it out). Coloured
 * bubbles rise while it ferments; once it ages only now and then a pale one.
 */
public class KegBlock extends BlockWithEntity {
    public static final EnumProperty<Direction> FACING = Properties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE = Block.createCuboidShape(1, 0, 1, 15, 16, 15);
    // set by the client so the common side never touches screens
    public static Consumer<BlockPos> openSignScreen = pos -> {};

    public final int capacity;

    public KegBlock(Settings settings, int capacity) {
        super(settings);
        this.capacity = capacity;
        setDefaultState(getDefaultState().with(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return createCodec(settings -> new KegBlock(settings, capacity));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getPlacementState(ItemPlacementContext ctx) {
        return getDefaultState().with(FACING, ctx.getHorizontalPlayerFacing().getOpposite());
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND || stack.isEmpty() || !(world.getBlockEntity(pos) instanceof KegBlockEntity keg)) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        if (stack.isIn(ItemTags.SIGNS)) {
            if (keg.brew() == null) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
            if (world.isClient()) openSignScreen.accept(pos);
            return ActionResult.SUCCESS;
        }
        boolean useful = stack.getItem() instanceof BrewBaseItem || stack.getItem() instanceof DrinkVesselItem && !DrinkVesselItem.isFull(stack);
        if (!useful) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        if (world.isClient()) return ActionResult.SUCCESS;
        keg.click(player, stack);
        return ActionResult.SUCCESS;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || !(world.getBlockEntity(pos) instanceof KegBlockEntity keg) || keg.brew() == null) return ActionResult.PASS;
        // a cheese keg hands out a wheel; crouch for its wheel menu instead
        if (keg.holdsCheese() && !player.isSneaking()) {
            if (!world.isClient()) keg.takeWheel(player);
            return ActionResult.SUCCESS;
        }
        if (player instanceof ServerPlayerEntity server) ActionWheels.open(server, WheelTarget.block(pos, hit.getSide()));
        return ActionResult.SUCCESS;
    }

    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!(world.getBlockEntity(pos) instanceof KegBlockEntity keg) || keg.brew() == null) return;
        double spread = particleSpread();
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * spread, y = pos.getY() + particleTop(), z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * spread;
        if (keg.fermenting()) {
            int color = Brew.get(world, keg.brew()).map(Brew::color).orElse(0xFFFFFF);
            for (int i = 0; i < 2; i++) world.addParticleClient(TintedParticleEffect.create(ParticleTypes.ENTITY_EFFECT, color), x, y, z, 0, 0.04, 0);
        } else if (random.nextInt(4) == 0) {
            world.addParticleClient(TintedParticleEffect.create(ParticleTypes.ENTITY_EFFECT, 0xEFE6D0), x, y, z, 0, 0.01, 0);
        }
    }

    protected double particleTop() {
        return 1.02;
    }

    protected double particleSpread() {
        return 0.4;
    }

    /** The keg block entity at a keg, or behind any part of a big keg. */
    public static @Nullable KegBlockEntity kegAt(World world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        if (state.getBlock() instanceof BigKegPartBlock) pos = BigKegPartBlock.core(state, pos);
        return world.getBlockEntity(pos) instanceof KegBlockEntity keg ? keg : null;
    }

    @Override
    public @Nullable BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new KegBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        if (world.isClient()) return null;
        return validateTicker(type, CookingBlockEntities.KEG, (w, pos, s, keg) -> keg.tick((ServerWorld) w));
    }

    public static void register() {
        ActionWheels.registerCondition(MiddleEarth.id("keg_not_empty"), (context, args) ->
            context.blockEntity() instanceof KegBlockEntity keg && keg.brew() != null);
        ActionWheels.registerAction(MiddleEarth.id("keg_empty"), (context, args) -> {
            if (context.blockEntity() instanceof KegBlockEntity keg) keg.empty();
        });
        ActionWheels.registerAction(MiddleEarth.id("keg_exit"), (context, args) -> {});
        CrosshairHuds.registerSource(MiddleEarth.id("keg"), (context, args) ->
            kegAt(context.world(), context.target().pos()) instanceof KegBlockEntity keg ? keg.hud() : null);
    }
}
