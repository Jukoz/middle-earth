package net.sevenstars.middleearth.features.cooking.barley;

import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.block.LeveledCauldronBlock;
import net.minecraft.block.cauldron.CauldronBehavior;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.util.ActionResult;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.features.cooking.herb.Drying;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

/**
 * Barley and its malt. Barley dipped in a water cauldron sprouts (the whole handful, for one level of water); sprouted
 * barley hung on a drying rack dries into Malt, or into Smoked Malt over a fire. Malt goes into the ales' crockpot bases.
 */
public class BarleyItems {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);
    private static final ItemRegistrar RESOURCES = ItemRegistrar.forGroup(ItemGroupsME.RESOURCES_CONTENTS);

    public static final Item BARLEY = RESOURCES.register("barley", Item::new, new Item.Settings());
    public static final Item BARLEY_SEEDS = RESOURCES.register("barley_seeds", settings -> new BlockItem(BarleyBlocks.BARLEY_CROP, settings), new Item.Settings());
    public static final Item SPROUTED_BARLEY = RESOURCES.register("sprouted_barley", Item::new, new Item.Settings());
    public static final Item MALT = RESOURCES.register("malt", Item::new, new Item.Settings());
    public static final Item SMOKED_MALT = RESOURCES.register("smoked_malt", Item::new, new Item.Settings());
    // as filling as wheat bread
    public static final Item BARLEY_BREAD = FOOD.register("barley_bread", Item::new, new Item.Settings().food(new FoodComponent(5, 6.0F, false)));

    static {
        Drying.add(SPROUTED_BARLEY, "barley", MALT, SMOKED_MALT);
        CompostingChanceRegistry.INSTANCE.add(BARLEY_SEEDS, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(BarleyBlocks.WILD_BARLEY, 0.5F);
        CompostingChanceRegistry.INSTANCE.add(BARLEY, 0.65F);
        CompostingChanceRegistry.INSTANCE.add(SPROUTED_BARLEY, 0.65F);
        CompostingChanceRegistry.INSTANCE.add(BARLEY_BREAD, 0.85F);
    }

    public static void register() {
        CauldronBehavior.WATER_CAULDRON_BEHAVIOR.map().put(BARLEY, (state, world, pos, player, hand, stack) -> {
            if (!world.isClient()) {
                ItemStack sprouted = new ItemStack(SPROUTED_BARLEY, stack.getCount());
                if (player.isCreative()) player.getInventory().offerOrDrop(sprouted);
                else player.setStackInHand(hand, sprouted);
                player.incrementStat(Stats.USE_CAULDRON);
                LeveledCauldronBlock.decrementFluidLevel(state, world, pos);
                world.emitGameEvent(player, net.minecraft.world.event.GameEvent.FLUID_PICKUP, pos);
                world.playSound(null, pos, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.BLOCKS, 0.6F, 1.4F);
            }
            return ActionResult.SUCCESS;
        });
    }
}
