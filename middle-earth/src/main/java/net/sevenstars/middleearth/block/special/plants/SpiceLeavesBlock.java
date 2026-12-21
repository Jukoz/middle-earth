package net.sevenstars.middleearth.block.special.plants;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.TintedParticleLeavesBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Clove and nutmeg leaves. The plain leaves of a wild tree slowly bud or fruit (random ticks, never on player-placed
 * leaves); the fruiting leaves give their spice when picked by hand (back to plain leaves) or broken without shears.
 * One class for both halves: a plain block knows its fruiting block and a fruiting block knows its plain one.
 */
public class SpiceLeavesBlock extends TintedParticleLeavesBlock {
    private static final int REGROW_CHANCE = 60; // one in this many random ticks

    private final boolean fruiting;
    private final Supplier<Block> other;
    private final Supplier<Item> spice;
    private final int min, max;

    public SpiceLeavesBlock(float leafParticleChance, Settings settings, boolean fruiting, Supplier<Block> other, Supplier<Item> spice, int min, int max) {
        super(leafParticleChance, settings);
        this.fruiting = fruiting;
        this.other = other;
        this.spice = spice;
        this.min = min;
        this.max = max;
    }

    // keeps distance and persistence when swapping between the plain and fruiting blocks
    private BlockState swapped(BlockState state) {
        BlockState next = other.get().getDefaultState();
        for (var property : state.getProperties()) {
            if (next.contains(property)) next = copy(state, next, property);
        }
        return next;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, net.minecraft.state.property.Property<T> property) {
        return to.with(property, from.get(property));
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return super.hasRandomTicks(state) || !fruiting && !state.get(LeavesBlock.PERSISTENT);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        super.randomTick(state, world, pos, random);
        if (fruiting || state.get(LeavesBlock.PERSISTENT) || !world.getBlockState(pos).isOf(this)) return;
        if (random.nextInt(REGROW_CHANCE) == 0) world.setBlockState(pos, swapped(state), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!fruiting) return super.onUse(state, world, pos, player, hit);
        if (!world.isClient()) {
            Block.dropStack(world, pos, new ItemStack(spice.get(), min + world.getRandom().nextInt(max - min + 1)));
            world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 1f, 0.9f + world.getRandom().nextFloat() * 0.2f);
            world.setBlockState(pos, swapped(state), Block.NOTIFY_LISTENERS);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void afterBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.afterBreak(world, player, pos, state, blockEntity, tool);
        if (!fruiting || world.isClient() || tool.isOf(Items.SHEARS)) return;
        if (EnchantmentHelper.getLevel(world.getRegistryManager().getOrThrow(net.minecraft.registry.RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), tool) > 0) return;
        Block.dropStack(world, pos, new ItemStack(spice.get(), min + world.getRandom().nextInt(max - min + 1)));
    }
}
