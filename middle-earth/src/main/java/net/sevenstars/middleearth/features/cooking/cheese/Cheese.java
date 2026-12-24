package net.sevenstars.middleearth.features.cooking.cheese;

import net.minecraft.block.AbstractBlock;
import net.minecraft.block.Block;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.registration.BlockEntityRegistryME;
import net.sevenstars.middleearth.common.registration.BlockRegistrar;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.features.cooking.brew.Brew;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.item.DataComponentTypesME;

import java.util.List;

/**
 * Cheese. A milk bucket poured into a crockpot with rock salt and a variety's extras cooks a full pot into four curds,
 * each taken out wrapped in paper. Curds go into a keg like brew bases (a curd is four servings, so a keg holds three
 * and a big keg twelve), ferment for the variety's days, then age by the game clock. An aging keg gives a wheel per
 * curd; set down, a wheel is cut into four wedges, the food. Varieties are brews flagged "cheese": the brew's colour is
 * the paste, its rind colour the rind, its food and effects the wedge's, and aging adds saturation and effect time.
 */
public final class Cheese {
    public static final int CURD_SERVINGS = 4, WEDGES = 4, WEDGE_NUTRITION = 3;
    public static final Identifier MILK = MiddleEarth.id("milk");

    public static final Block WHEEL_BLOCK = BlockRegistrar.register("cheese_wheel", CheeseWheelBlock::new,
        AbstractBlock.Settings.create().strength(0.4F).nonOpaque().sounds(BlockSoundGroup.WOOL).pistonBehavior(PistonBehavior.DESTROY).dropsNothing());
    public static final BlockEntityType<CheeseWheelBlockEntity> WHEEL_ENTITY = BlockEntityRegistryME.register("cheese_wheel", CheeseWheelBlockEntity::new, WHEEL_BLOCK);

    // only ever made carrying a variety, so kept out of the creative tabs
    public static final Item CURD = ItemRegistrar.register("cheese_curd", CheeseCurdItem::new, new Item.Settings().maxCount(16), null);
    public static final Item WHEEL = ItemRegistrar.register("cheese_wheel", settings -> new CheeseWheelItem(WHEEL_BLOCK, settings), new Item.Settings().maxCount(16), null);
    public static final Item WEDGE = ItemRegistrar.register("cheese_wedge", CheeseWedgeItem::new,
        new Item.Settings().food(new FoodComponent.Builder().nutrition(WEDGE_NUTRITION).saturationModifier(0.6F).build()), null);

    static {
        TranslationEntries.itemEntries.removeAll(List.of(CURD, WHEEL, WEDGE));
    }

    private Cheese() {}

    public static boolean isCheese(World world, Identifier id) {
        return Brew.get(world, id).map(Brew::cheese).orElse(false);
    }

    public static int rind(Brew brew) {
        return brew.rind() >= 0 ? brew.rind() : ColorHelper.scaleRgb(brew.color(), 0.75F) & 0xFFFFFF;
    }

    /** Gives a curd, wheel or wedge its variety and colours: dye is the paste, the first model colour the rind. */
    public static ItemStack stamp(ItemStack stack, World world, BrewContents cheese) {
        BrewContents.stamp(stack, world, cheese);
        Brew.get(world, cheese.brew()).ifPresent(brew ->
            stack.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(List.of(), List.of(), List.of(), List.of(rind(brew)))));
        return stack;
    }

    /** {@code count} wedges of {@code cheese}, with its food and effects set on them. */
    public static ItemStack wedges(World world, BrewContents cheese, int count) {
        ItemStack wedge = stamp(new ItemStack(WEDGE, count), world, cheese);
        Brew brew = Brew.get(world, cheese.brew()).orElse(null);
        if (brew == null) return wedge;
        int grade = BrewContents.grade(cheese.age());
        wedge.set(DataComponentTypes.FOOD, new FoodComponent(brew.nutrition(), brew.saturation() + 0.6F * grade, false));
        var consumable = ConsumableComponents.food();
        List<StatusEffectInstance> effects = brew.effects().stream().map(effect -> BrewContents.aged(effect, grade, brew)).toList();
        if (!effects.isEmpty()) consumable.consumeEffect(new net.minecraft.item.consume.ApplyEffectsConsumeEffect(effects));
        wedge.set(DataComponentTypes.CONSUMABLE, consumable.build());
        return wedge;
    }

    public static ItemStack wheel(World world, BrewContents cheese) {
        return stamp(new ItemStack(WHEEL), world, cheese);
    }

    public static BrewContents of(ItemStack stack) {
        return stack.get(DataComponentTypesME.BREW);
    }
}
