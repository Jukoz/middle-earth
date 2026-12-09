package net.sevenstars.middleearth.features.smithing.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.block.cauldron.CauldronBehavior;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvents;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import net.sevenstars.middleearth.features.smithing.SmithingItems;

import java.util.Map;

/**
 * A cauldron of oil, filled and emptied like water but by the bucket only: an oil bucket fills all three levels, an empty
 * bucket takes them back. Quenching in it never uses the oil up (see RefineryTongsItem.quench).
 */
public final class OilCauldron {
    public static final CauldronBehavior.CauldronBehaviorMap BEHAVIOR = CauldronBehavior.createMap("middle-earth:oil");

    private OilCauldron() {}

    public static void register() {
        Map<Item, CauldronBehavior> empty = CauldronBehavior.EMPTY_CAULDRON_BEHAVIOR.map();
        empty.put(SmithingItems.OIL_BUCKET, (state, world, pos, player, hand, stack) ->
            CauldronBehavior.fillCauldron(world, pos, player, hand, stack, full(), SoundEvents.ITEM_BUCKET_EMPTY));

        Map<Item, CauldronBehavior> oil = BEHAVIOR.map();
        CauldronBehavior.registerBucketBehavior(oil); // water, lava and powder snow buckets replace it, as in vanilla
        oil.put(SmithingItems.OIL_BUCKET, (state, world, pos, player, hand, stack) ->
            CauldronBehavior.fillCauldron(world, pos, player, hand, stack, full(), SoundEvents.ITEM_BUCKET_EMPTY));
        oil.put(Items.BUCKET, (state, world, pos, player, hand, stack) ->
            CauldronBehavior.emptyCauldron(state, world, pos, player, hand, stack, new ItemStack(SmithingItems.OIL_BUCKET),
                filled -> filled.get(LeveledCauldronBlock.LEVEL) == 3, SoundEvents.ITEM_BUCKET_FILL));
    }

    private static BlockState full() {
        return SmithingBlocks.OIL_CAULDRON.getDefaultState().with(LeveledCauldronBlock.LEVEL, 3);
    }
}
