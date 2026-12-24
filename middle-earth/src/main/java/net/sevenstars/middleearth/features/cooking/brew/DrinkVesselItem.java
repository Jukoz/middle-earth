package net.sevenstars.middleearth.features.cooking.brew;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.CustomModelDataComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.component.type.UseRemainderComponent;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.GameplayConfigME;
import net.sevenstars.middleearth.item.DataComponentTypesME;

import java.util.List;
import java.util.function.Consumer;

/**
 * A tankard, cup or bottle. Empty it stacks; drawn full at a keg it becomes one drinkable serving of that brew (its
 * drinking, food and leftover vessel are set on the stack), named "Wooden Tankard of Ale". Drinking brings Merry,
 * stronger for strong or long-aged brews and building with every drink taken while already merry. Clicked on a block
 * top it is set down there (see {@link SetDrinksBlock}): empty on any click, full on a quick tap or a crouch-click,
 * while holding use drinks it.
 */
public class DrinkVesselItem extends Item {
    public DrinkVesselItem(Settings settings) {
        super(settings);
    }

    public static boolean isFull(ItemStack stack) {
        return stack.contains(DataComponentTypesME.BREW);
    }

    /** One serving of {@code drink} in a fresh vessel like {@code empty}. */
    public static ItemStack fill(ItemStack empty, World world, BrewContents drink) {
        ItemStack full = new ItemStack(empty.getItem());
        BrewContents.stamp(full, world, drink);
        Brew brew = Brew.get(world, drink.brew()).orElse(null);
        full.set(DataComponentTypes.CONSUMABLE, ConsumableComponents.drink().consumeSeconds(1.6F).build());
        float fuller = brew != null && BrewContents.strength(world, drink, brew) > 0 ? 0.2F * BrewContents.grade(drink.age()) : 0F;
        full.set(DataComponentTypes.FOOD, new FoodComponent(brew == null ? 1 : brew.nutrition(), (brew == null ? 0.2F : brew.saturation()) + fuller, true));
        full.set(DataComponentTypes.USE_REMAINDER, new UseRemainderComponent(new ItemStack(empty.getItem())));
        full.set(DataComponentTypes.MAX_STACK_SIZE, 1);
        // the first model flag picks a vessel's foam-headed model (tankards), the first colour tints the foam; the second
        // flag adds rising bubbles to a sparkling wine's icon
        boolean frothy = brew != null && brew.frothy(), sparkling = Dorwinion.sparkling(drink);
        if (frothy || sparkling) full.set(DataComponentTypes.CUSTOM_MODEL_DATA, new CustomModelDataComponent(List.of(), List.of(frothy, sparkling), List.of(),
            frothy ? List.of(brew.foam()) : List.of()));
        return full;
    }

    /**
     * One serving of a hot drink in a plain glass bottle: a potion-shaped bottle tinted the drink's colour, named for it,
     * whose drinking gives the drink's food and effects (and a set Merry for a mulled brew; bottles don't build it up).
     */
    public static ItemStack bottle(World world, BrewContents drink) {
        ItemStack full = new ItemStack(net.minecraft.item.Items.POTION);
        Brew brew = Brew.get(world, drink.brew()).orElse(null);
        full.set(DataComponentTypesME.BREW, drink);
        full.set(DataComponentTypes.POTION_CONTENTS, new net.minecraft.component.type.PotionContentsComponent(java.util.Optional.empty(),
            java.util.Optional.of(brew == null ? 0x8A6A3A : BrewContents.color(world, drink, brew.color())), List.of(), java.util.Optional.empty()));
        full.set(DataComponentTypes.TOOLTIP_DISPLAY, TooltipDisplayComponent.DEFAULT.with(DataComponentTypes.POTION_CONTENTS, true));
        full.set(DataComponentTypes.CUSTOM_NAME, Text.translatable("item." + MiddleEarth.MOD_ID + ".bottle_of", drink.drinkName())
            .styled(style -> style.withItalic(false)));
        var consumable = ConsumableComponents.drink().consumeSeconds(1.6F);
        if (brew != null) {
            int grade = BrewContents.effectGrade(world, drink, brew);
            List<StatusEffectInstance> effects = new java.util.ArrayList<>(brew.effects().stream().map(effect -> BrewContents.aged(effect, grade, brew)).toList());
            if (BrewContents.strength(world, drink, brew) > 0) {
                effects.add(merry(BrewContents.strength(world, drink, brew) - 1 + BrewContents.grade(drink.age())));
            }
            if (!brew.clears().isEmpty()) consumable.consumeEffect(new net.minecraft.item.consume.RemoveEffectsConsumeEffect(
                net.minecraft.registry.entry.RegistryEntryList.of(brew.clears())));
            if (!effects.isEmpty()) consumable.consumeEffect(new net.minecraft.item.consume.ApplyEffectsConsumeEffect(effects));
            if (Dorwinion.isVintage(drink)) consumable.consumeEffect(Dorwinion.HeadyConsumeEffect.INSTANCE);
        }
        full.set(DataComponentTypes.CONSUMABLE, consumable.build());
        float fuller = brew != null && BrewContents.strength(world, drink, brew) > 0 ? 0.2F * BrewContents.grade(drink.age()) : 0F;
        full.set(DataComponentTypes.FOOD, new FoodComponent(brew == null ? 1 : brew.nutrition(), (brew == null ? 0.2F : brew.saturation()) + fuller, true));
        return full;
    }

    // an empty vessel is set down with a click; a full one only with a crouch-click, as a plain click starts drinking
    @Override
    public net.minecraft.util.ActionResult useOnBlock(net.minecraft.item.ItemUsageContext context) {
        boolean crouching = context.getPlayer() != null && context.getPlayer().isSneaking();
        if (isFull(context.getStack()) && !crouching) return super.useOnBlock(context);
        // an off-hand vessel waits for a crouch, so a click with a tool in hand doesn't drop it
        if (!crouching && context.getHand() != net.minecraft.util.Hand.MAIN_HAND) return net.minecraft.util.ActionResult.PASS;
        return SetDrinksBlock.setDown(context);
    }

    // a full vessel let go within a quarter second is a tap, not a drink: it sets the vessel down where the player looks
    @Override
    public boolean onStoppedUsing(ItemStack stack, World world, LivingEntity user, int remainingUseTicks) {
        if (world.isClient() || !(user instanceof net.minecraft.entity.player.PlayerEntity player) || !isFull(stack)) return false;
        if (getMaxUseTime(stack, user) - remainingUseTicks > TAP_TICKS) return false;
        if (player.raycast(player.getBlockInteractionRange(), 1F, false) instanceof net.minecraft.util.hit.BlockHitResult hit
            && hit.getType() == net.minecraft.util.hit.HitResult.Type.BLOCK) {
            SetDrinksBlock.setDown(new net.minecraft.item.ItemUsageContext(player, player.getActiveHand(), hit));
        }
        return false;
    }

    private static final int TAP_TICKS = 5;

    @Override
    public Text getName(ItemStack stack) {
        BrewContents drink = stack.get(DataComponentTypesME.BREW);
        return drink == null ? super.getName(stack) : Text.translatable("item." + MiddleEarth.MOD_ID + ".vessel_of", super.getName(stack), drink.drinkName());
    }

    @Override
    public void appendTooltip(ItemStack stack, TooltipContext context, TooltipDisplayComponent display, Consumer<Text> tooltip, TooltipType type) {
        BrewContents drink = stack.get(DataComponentTypesME.BREW);
        if (drink == null) return;
        drink.appendTooltip(tooltip);
        if (!Dorwinion.isVintage(drink) && fermented(context, drink)) tooltip.accept(Text.translatable(
            "tooltip." + MiddleEarth.MOD_ID + ".brew.grade." + GRADES[BrewContents.grade(drink.age())]).formatted(Formatting.DARK_AQUA));
    }

    private static final String[] GRADES = {"young", "fine", "aged"};

    private static boolean fermented(TooltipContext context, BrewContents drink) {
        var lookup = context.getRegistryLookup();
        if (lookup == null) return false;
        return lookup.getOptional(net.sevenstars.middleearth.registries.DynamicRegistriesME.BREW)
            .flatMap(brews -> brews.getOptional(net.minecraft.registry.RegistryKey.of(net.sevenstars.middleearth.registries.DynamicRegistriesME.BREW, drink.brew())))
            .map(entry -> entry.value().strength() > 0 || entry.value().aging() > 0).orElse(false);
    }

    @Override
    public ItemStack finishUsing(ItemStack stack, World world, LivingEntity user) {
        BrewContents drink = stack.get(DataComponentTypesME.BREW);
        if (drink != null && world instanceof ServerWorld) {
            Brew.get(world, drink.brew()).ifPresent(brew -> {
                brew.clears().forEach(user::removeStatusEffect);
                // harm lands before the drink's own effects, so its Resistance can't soften it
                float harm = Math.min(brew.harm(), user.getHealth() - 1);
                if (harm > 0) user.damage((ServerWorld) world, world.getDamageSources().magic(), harm);
                int grade = BrewContents.effectGrade(world, drink, brew);
                brew.effects().forEach(effect -> user.addStatusEffect(BrewContents.aged(effect, grade, brew)));
                cheer(user, BrewContents.strength(world, drink, brew), drink.age());
                if (Dorwinion.isVintage(drink)) Dorwinion.drank(user);
                if (Dorwinion.sparkling(drink)) user.addStatusEffect(new StatusEffectInstance(net.minecraft.entity.effect.StatusEffects.SPEED, 600));
            });
        }
        return super.finishUsing(stack, world, user);
    }

    // a fine brew adds a level, a fully aged one a second; each drink while merry adds one more
    private static void cheer(LivingEntity user, int strength, int age) {
        if (strength <= 0) return;
        int level = strength - 1 + BrewContents.grade(age);
        StatusEffectInstance merry = user.getStatusEffect(BrewEffects.MERRY);
        if (merry != null) level = Math.max(level, merry.getAmplifier() + 1);
        user.addStatusEffect(merry(level));
    }

    private static StatusEffectInstance merry(int level) {
        level = Math.min(GameplayConfigME.MERRY_MAX_LEVEL, level);
        return new StatusEffectInstance(BrewEffects.MERRY, 20 * (GameplayConfigME.MERRY_SECONDS + GameplayConfigME.MERRY_SECONDS_PER_LEVEL * level), level);
    }
}
