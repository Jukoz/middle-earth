package net.sevenstars.middleearth.block.special.plants;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.LeavesBlock;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * Fruit tree leaves, in three blocks: plain leaves blossom, blossom sets fruit, and ripe fruit is picked by hand (or
 * dropped when broken without shears or silk touch) back to plain leaves, which blossom again. Only a wild tree's
 * leaves grow on (random ticks, never on player-placed leaves). The fruit is looked up by id when picked, so a fruit
 * item another part of the mod has yet to register simply gives nothing.
 */
// CustomLeavesBlock: leaves linked to the tree through any of their 26 neighbours stay alive (palm fronds touch only diagonally)
public class FruitLeavesBlock extends CustomLeavesBlock {
    private final Supplier<Block> next;
    private final int chance;
    private final boolean ripe;
    private final Identifier fruit;
    private final int min, max;

    // next: the block this one turns into, one in `chance` random ticks; for the ripe block, the plain leaves it is picked back to
    public FruitLeavesBlock(Settings settings, Supplier<Block> next, int chance, boolean ripe, Identifier fruit, int min, int max) {
        super(0.01F, settings, true);
        this.next = next;
        this.chance = chance;
        this.ripe = ripe;
        this.fruit = fruit;
        this.min = min;
        this.max = max;
    }

    private BlockState swapped(BlockState state) {
        BlockState to = next.get().getDefaultState();
        for (var property : state.getProperties()) {
            if (to.contains(property)) to = copy(state, to, property);
        }
        return to;
    }

    private static <T extends Comparable<T>> BlockState copy(BlockState from, BlockState to, net.minecraft.state.property.Property<T> property) {
        return to.with(property, from.get(property));
    }

    private ItemStack picked(Random random) {
        Item item = Registries.ITEM.get(fruit);
        if (item == Items.AIR) return ItemStack.EMPTY;
        return new ItemStack(item, min + random.nextInt(max - min + 1));
    }

    @Override
    protected boolean hasRandomTicks(BlockState state) {
        return super.hasRandomTicks(state) || !ripe && !state.get(LeavesBlock.PERSISTENT);
    }

    @Override
    protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        super.randomTick(state, world, pos, random);
        BlockState now = world.getBlockState(pos);   // the leaf check above may have changed or removed it
        if (ripe || !now.isOf(this) || now.get(LeavesBlock.PERSISTENT)) return;
        if (random.nextInt(chance) == 0) world.setBlockState(pos, swapped(now), Block.NOTIFY_LISTENERS);
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!ripe) return super.onUse(state, world, pos, player, hit);
        if (!world.isClient()) {
            ItemStack stack = picked(world.getRandom());
            if (!stack.isEmpty()) Block.dropStack(world, pos, stack);
            world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, 1f, 0.9f + world.getRandom().nextFloat() * 0.2f);
            world.setBlockState(pos, swapped(state), Block.NOTIFY_LISTENERS);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void afterBreak(World world, PlayerEntity player, BlockPos pos, BlockState state, @Nullable BlockEntity blockEntity, ItemStack tool) {
        super.afterBreak(world, player, pos, state, blockEntity, tool);
        if (!ripe || world.isClient() || tool.isOf(Items.SHEARS)) return;
        if (EnchantmentHelper.getLevel(world.getRegistryManager().getOrThrow(RegistryKeys.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), tool) > 0) return;
        ItemStack stack = picked(world.getRandom());
        if (!stack.isEmpty()) Block.dropStack(world, pos, stack);
    }
}
