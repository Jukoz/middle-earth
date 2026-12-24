package net.sevenstars.middleearth.features.smithing.block;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.block.cauldron.CauldronBehavior;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.orchard.OrchardItems;
import net.sevenstars.middleearth.features.smithing.SmithingBlocks;
import net.sevenstars.middleearth.features.smithing.SmithingItems;
import net.sevenstars.middleearth.features.smithing.item.OilBottleItem;

import java.util.List;
import java.util.Map;

/**
 * A cauldron of oil, filled and emptied like water: an oil bucket fills all three levels and an empty bucket takes them
 * back; a bottle of quenching oil (a full Bottle of Oil, or olive oil; see {@link #QUENCH_OILS}) adds one level and an
 * empty glass bottle takes one out as a Bottle of Oil. Quenching in it never uses the oil
 * up (see RefineryTongsItem.quench).
 */
public final class OilCauldron {
    public static final CauldronBehavior.CauldronBehaviorMap BEHAVIOR = CauldronBehavior.createMap("middle-earth:oil");
    /** Bottled oils that pour into a cauldron or quench barrel as one level of oil. */
    public static final TagKey<Item> QUENCH_OILS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("quench_oils"));

    private OilCauldron() {}

    /** A bottle of quenching oil that still holds a whole cauldron level (a Bottle of Oil only while unused). */
    public static boolean pourable(ItemStack stack) {
        return stack.isIn(QUENCH_OILS) && (!stack.isOf(SmithingItems.OIL_BOTTLE) || OilBottleItem.full(stack));
    }

    public static void register() {
        // each oil in the tag needs its own behaviour entry; the list is built here, not in a static field, so that
        // loading this class from SmithingBlocks does not initialise SmithingItems before its blocks exist
        List<Item> bottledOils = List.of(SmithingItems.OIL_BOTTLE, OrchardItems.OLIVE_OIL);
        Map<Item, CauldronBehavior> empty = CauldronBehavior.EMPTY_CAULDRON_BEHAVIOR.map();
        empty.put(SmithingItems.OIL_BUCKET, (state, world, pos, player, hand, stack) ->
            CauldronBehavior.fillCauldron(world, pos, player, hand, stack, full(), SoundEvents.ITEM_BUCKET_EMPTY));
        for (Item bottled : bottledOils) empty.put(bottled, (state, world, pos, player, hand, stack) -> {
            if (!pourable(stack)) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
            return change(state, world, pos, player, hand, stack, level(1), new ItemStack(Items.GLASS_BOTTLE),
                SoundEvents.ITEM_BOTTLE_EMPTY, GameEvent.FLUID_PLACE);
        });

        Map<Item, CauldronBehavior> oil = BEHAVIOR.map();
        CauldronBehavior.registerBucketBehavior(oil); // water, lava and powder snow buckets replace it, as in vanilla
        oil.put(SmithingItems.OIL_BUCKET, (state, world, pos, player, hand, stack) ->
            CauldronBehavior.fillCauldron(world, pos, player, hand, stack, full(), SoundEvents.ITEM_BUCKET_EMPTY));
        oil.put(Items.BUCKET, (state, world, pos, player, hand, stack) ->
            CauldronBehavior.emptyCauldron(state, world, pos, player, hand, stack, new ItemStack(SmithingItems.OIL_BUCKET),
                filled -> filled.get(LeveledCauldronBlock.LEVEL) == 3, SoundEvents.ITEM_BUCKET_FILL));
        for (Item bottled : bottledOils) oil.put(bottled, (state, world, pos, player, hand, stack) -> {
            int level = state.get(LeveledCauldronBlock.LEVEL);
            if (level >= 3 || !pourable(stack)) return ActionResult.PASS_TO_DEFAULT_BLOCK_ACTION;
            return change(state, world, pos, player, hand, stack, level(level + 1), new ItemStack(Items.GLASS_BOTTLE),
                SoundEvents.ITEM_BOTTLE_EMPTY, GameEvent.FLUID_PLACE);
        });
        oil.put(Items.GLASS_BOTTLE, (state, world, pos, player, hand, stack) -> {
            int level = state.get(LeveledCauldronBlock.LEVEL);
            BlockState into = level > 1 ? level(level - 1) : Blocks.CAULDRON.getDefaultState();
            return change(state, world, pos, player, hand, stack, into, new ItemStack(SmithingItems.OIL_BOTTLE),
                SoundEvents.ITEM_BOTTLE_FILL, GameEvent.FLUID_PICKUP);
        });
    }

    private static ActionResult change(BlockState state, World world, BlockPos pos,
                                       PlayerEntity player, Hand hand,
                                       ItemStack stack, BlockState into, ItemStack result, SoundEvent sound,
                                       RegistryEntry<GameEvent> event) {
        if (!world.isClient()) {
            player.setStackInHand(hand, ItemUsage.exchangeStack(stack, player, result));
            world.setBlockState(pos, into);
            world.playSound(null, pos, sound, SoundCategory.BLOCKS, 1.0F, 1.0F);
            world.emitGameEvent(player, event, pos);
        }
        return ActionResult.SUCCESS;
    }

    private static BlockState full() {
        return level(3);
    }

    private static BlockState level(int level) {
        return SmithingBlocks.OIL_CAULDRON.getDefaultState().with(LeveledCauldronBlock.LEVEL, level);
    }
}
