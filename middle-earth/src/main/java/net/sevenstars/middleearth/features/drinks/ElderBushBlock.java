package net.sevenstars.middleearth.features.drinks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.sevenstars.middleearth.features.cooking.berry.BerryBushBlock;

import java.util.function.Supplier;

/**
 * The elder: it leafs out, flowers, then sets its berries. Flowers picked at stage 2 are that round's berries gone, so a
 * player chooses cordial or syrup; either picking sends the bush back to leaf.
 */
public class ElderBushBlock extends BerryBushBlock {
    private static final int FLOWERING = 2;
    private final Supplier<Item> flowers;

    public ElderBushBlock(Settings settings, Supplier<Item> flowers, Supplier<Item> berries) {
        super(settings, berries, false);
        this.flowers = flowers;
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (state.get(AGE) != FLOWERING || player.getMainHandStack().isOf(Items.BONE_MEAL)) return super.onUse(state, world, pos, player, hit);
        dropStack(world, pos, new ItemStack(flowers.get(), 1 + world.random.nextInt(2)));
        world.playSound(null, pos, SoundEvents.BLOCK_AZALEA_LEAVES_BREAK, SoundCategory.BLOCKS, 1.0F, 1.2F);
        BlockState picked = state.with(AGE, 1);
        world.setBlockState(pos, picked, Block.NOTIFY_LISTENERS);
        world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(player, picked));
        return ActionResult.SUCCESS;
    }
}
