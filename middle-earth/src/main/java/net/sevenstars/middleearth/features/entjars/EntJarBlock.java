package net.sevenstars.middleearth.features.entjars;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.BlockWithEntity;
import net.minecraft.block.ShapeContext;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.potion.Potions;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.server.world.ServerWorld;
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
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.event.GameEvent;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.features.cooking.brew.DrinkVesselItem;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * A great stone jar of the Ent-houses. Rain falling on it and a spring beside it fill it a level at a time; a full jar
 * of water left in Fangorn for two days becomes Ent-draught: deep-root where leaves or boughs hang over it, clear-spring
 * under open sky. Any drink vessel scoops a level. Broken, it spills whatever it held.
 */
public class EntJarBlock extends BlockWithEntity {
    public static final MapCodec<EntJarBlock> CODEC = createCodec(EntJarBlock::new);
    public static final int MAX_LEVEL = 4;
    public static final IntProperty LEVEL = IntProperty.of("level", 0, MAX_LEVEL);
    public static final EnumProperty<Content> CONTENT = EnumProperty.of("content", Content.class);
    static final long BREW_TICKS = 48000;
    private static final int CANOPY_REACH = 16;
    private static final VoxelShape SHAPE = Block.createCuboidShape(1, 0, 1, 15, 15, 15);

    public enum Content implements StringIdentifiable {
        WATER("water", null),
        DEEP_ROOT("deep_root", "deep_root_ent_draught"),
        CLEAR_SPRING("clear_spring", "clear_spring_ent_draught");

        private final String name;
        private final String brew;

        Content(String name, String brew) {
            this.name = name;
            this.brew = brew;
        }

        @Override
        public String asString() {
            return name;
        }

        boolean draught() {
            return brew != null;
        }
    }

    public EntJarBlock(Settings settings) {
        super(settings);
        setDefaultState(getStateManager().getDefaultState().with(LEVEL, 0).with(CONTENT, Content.WATER));
    }

    @Override
    protected MapCodec<? extends BlockWithEntity> getCodec() {
        return CODEC;
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(LEVEL, CONTENT);
    }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new EntJarBlockEntity(pos, state);
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return state.get(CONTENT) == Content.WATER;
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int level = state.get(LEVEL);
        if (level < MAX_LEVEL && besideSpring(world, pos)) {
            world.setBlockState(pos, state.with(LEVEL, level + 1));
            restart(world, pos);
            return;
        }
        if (level < MAX_LEVEL || !inFangorn(world, pos)) return;
        if (!(world.getBlockEntity(pos) instanceof EntJarBlockEntity jar)) return;
        long now = world.getTime();
        if (jar.since() < 0) {
            jar.setSince(now);
            return;
        }
        if (now - jar.since() < BREW_TICKS) return;
        world.setBlockState(pos, state.with(CONTENT, shaded(world, pos) ? Content.DEEP_ROOT : Content.CLEAR_SPRING));
        jar.setSince(-1);
    }

    // rain fills an open jar of water a level now and then, as it does a cauldron
    @Override
    public void precipitationTick(BlockState state, World world, BlockPos pos, Biome.Precipitation precipitation) {
        if (precipitation != Biome.Precipitation.RAIN || world.random.nextFloat() >= 0.05F) return;
        int level = state.get(LEVEL);
        if (level >= MAX_LEVEL || state.get(CONTENT) != Content.WATER) return;
        world.setBlockState(pos, state.with(LEVEL, level + 1));
        restart(world, pos);
    }

    @Override
    protected ActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        int level = state.get(LEVEL);
        if (level == 0) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        Content content = state.get(CONTENT);
        ItemStack filled;
        if (content == Content.WATER) {
            if (!stack.isOf(Items.GLASS_BOTTLE)) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
            filled = PotionContentsComponent.createStack(Items.POTION, Potions.WATER);
        } else {
            BrewContents drink = new BrewContents(MiddleEarth.id(content.brew), 0, Optional.empty(), Optional.empty(), Optional.empty());
            if (stack.getItem() instanceof DrinkVesselItem && !DrinkVesselItem.isFull(stack)) filled = DrinkVesselItem.fill(stack.copyWithCount(1), world, drink);
            else if (stack.isOf(Items.GLASS_BOTTLE)) filled = DrinkVesselItem.bottle(world, drink);
            else return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        }
        if (filled.isEmpty()) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
        if (world.isClient()) return ActionResult.SUCCESS;
        player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, filled));
        int left = level - 1;
        world.setBlockState(pos, left == 0 ? state.with(LEVEL, 0).with(CONTENT, Content.WATER) : state.with(LEVEL, left));
        if (left == 0 || content == Content.WATER) restart(world, pos);
        world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, 1F, 1F);
        world.emitGameEvent(player, GameEvent.FLUID_PICKUP, pos);
        return ActionResult.SUCCESS;
    }

    // a ready jar shimmers faintly gold and green, as the jars did under Treebeard's hands
    @Override
    public void randomDisplayTick(BlockState state, World world, BlockPos pos, Random random) {
        if (!state.get(CONTENT).draught() || state.get(LEVEL) == 0 || random.nextInt(3) != 0) return;
        int colour = state.get(CONTENT) == Content.DEEP_ROOT ? 0xC9A447 : 0xB8D97A;
        world.addParticleClient(new DustParticleEffect(colour, 0.6F),
            pos.getX() + 0.35 + random.nextDouble() * 0.3, pos.getY() + 1.0, pos.getZ() + 0.35 + random.nextDouble() * 0.3, 0, 0.02, 0);
    }

    @Override
    protected boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    @Override
    protected int getComparatorOutput(BlockState state, World world, BlockPos pos, Direction direction) {
        return state.get(LEVEL);
    }

    private static void restart(World world, BlockPos pos) {
        if (world.getBlockEntity(pos) instanceof EntJarBlockEntity jar) jar.setSince(-1);
    }

    private static boolean besideSpring(World world, BlockPos pos) {
        for (Direction d : Direction.Type.HORIZONTAL)
            if (world.getFluidState(pos.offset(d)).isIn(net.minecraft.registry.tag.FluidTags.WATER)) return true;
        return false;
    }

    static boolean inFangorn(World world, BlockPos pos) {
        return world.getBiome(pos).matchesKey(BiomeKeyRegistryME.FANGORN);
    }

    // leaves or boughs anywhere overhead make it deep-root
    private static boolean shaded(World world, BlockPos pos) {
        BlockPos.Mutable m = pos.mutableCopy();
        for (int i = 1; i <= CANOPY_REACH; i++) {
            BlockState above = world.getBlockState(m.move(Direction.UP));
            if (above.isIn(BlockTags.LEAVES) || above.isIn(BlockTags.LOGS)) return true;
        }
        return false;
    }
}
