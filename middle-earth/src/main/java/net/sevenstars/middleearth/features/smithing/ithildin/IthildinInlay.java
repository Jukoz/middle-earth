package net.sevenstars.middleearth.features.smithing.ithildin;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.LightType;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.item.ResourceItemsME;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;
import org.jetbrains.annotations.Nullable;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Ithildin inlaid in carved dwarven stone. Right-clicking one of the chiselled stones below with ithildin dust spends
 * one dust and inlays it: the carving takes the ithildin. The stone looks as it did by
 * day; the inlay shines only at night where a face is open to the sky (moon and starlight). Each inlaid block checks its
 * light now and then, so it wakes at dusk and fades at dawn.
 */
public final class IthildinInlay {
    /** The stones that take an inlay, by id, and the inlaid block each becomes. */
    public static final Map<String, Block> INLAID = new LinkedHashMap<>();

    static {
        for (String stone : new String[]{"chiseled_izheraban", "chiseled_izheraban_bricks", "chiseled_izheraban_tiles",
            "chiseled_polished_izheraban", "chiseled_smooth_izheraban", "chiseled_zigilaban", "chiseled_zigilaban_bricks",
            "chiseled_zigilaban_tiles", "chiseled_polished_zigilaban", "chiseled_smooth_zigilaban"}) {
            INLAID.put(stone, BlockRegistrar.registerWithItem("ithildin_inlaid_" + stone, InlaidBlock::new,
                AbstractBlock.Settings.create().strength(1.5F, 6.0F).ticksRandomly()
                    .luminance(state -> state.get(InlaidBlock.LIT) ? 7 : 0),
                new Item.Settings(), ItemGroupsME.STONE_BLOCKS_CONTENTS));
        }
    }

    private IthildinInlay() {}

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            ItemStack held = player.getStackInHand(hand);
            if (!held.isOf(ResourceItemsME.ITHILDIN_DUST) || player.isSpectator()) return ActionResult.PASS;
            BlockPos pos = hit.getBlockPos();
            Block inlaid = inlaidFor(world.getBlockState(pos));
            if (inlaid == null) return ActionResult.PASS;
            if (!world.isClient()) {
                world.setBlockState(pos, inlaid.getDefaultState().with(InlaidBlock.LIT, InlaidBlock.shines(world, pos)));
                if (!player.isCreative()) held.decrement(1);
                world.playSound(null, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, SoundCategory.BLOCKS, 0.8F, 1.4F);
            }
            return ActionResult.SUCCESS;
        });
    }

    private static @Nullable Block inlaidFor(BlockState state) {
        var id = Registries.BLOCK.getId(state.getBlock());
        return id.getNamespace().equals(MiddleEarth.MOD_ID) ? INLAID.get(id.getPath()) : null;
    }

    /** An inlaid stone: plain by day, its ithildin lit while {@link #shines} holds. */
    public static class InlaidBlock extends Block {
        public static final BooleanProperty LIT = BooleanProperty.of("lit");
        private static final int CHECK_EVERY = 100;

        public InlaidBlock(Settings settings) {
            super(settings);
            setDefaultState(getDefaultState().with(LIT, false));
        }

        @Override
        protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
            builder.add(LIT);
        }

        /** Night, and some face of the block sees the open sky. */
        public static boolean shines(World world, BlockPos pos) {
            if (!world.getDimension().hasSkyLight() || !world.isNight()) return false;
            for (Direction direction : Direction.values()) {
                if (world.getLightLevel(LightType.SKY, pos.offset(direction)) >= 13) return true;
            }
            return false;
        }

        @Override
        protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState oldState, boolean notify) {
            if (!world.isClient()) world.scheduleBlockTick(pos, this, CHECK_EVERY);
        }

        @Override
        public void onPlaced(World world, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
            if (!world.isClient() && state.get(LIT) != shines(world, pos)) world.setBlockState(pos, state.with(LIT, !state.get(LIT)));
        }

        @Override
        protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
            boolean lit = shines(world, pos);
            if (lit != state.get(LIT)) world.setBlockState(pos, state.with(LIT, lit));
            // spread out over a few ticks so a wall of inlay doesn't all wake on the same tick
            world.scheduleBlockTick(pos, this, CHECK_EVERY + random.nextInt(20));
        }

        // Blocks set by world generation or structures never get onBlockAdded, so a random tick starts their checks.
        @Override
        protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
            if (!world.getBlockTickScheduler().isQueued(pos, this)) scheduledTick(state, world, pos, random);
        }
    }
}
