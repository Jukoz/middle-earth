package net.sevenstars.middleearth.features.cooking.pot;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsage;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.brew.Brew;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.features.cooking.brew.BrewItems;
import net.sevenstars.middleearth.features.cooking.brew.DrinkVesselItem;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.wheel.ActionWheels;
import net.sevenstars.middleearth.wheel.CrosshairHuds;
import net.sevenstars.middleearth.wheel.HudView;
import net.sevenstars.middleearth.wheel.WheelContext;
import net.sevenstars.middleearth.wheel.WheelTarget;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Right-clicks on a crockpot, wherever it stands. A water bucket fills it, a water bottle adds a serving, a full cup,
 * tankard or bottle of a finished brew pours one in; food goes in one at a time, or as much of the stack as fits while
 * crouching; a bowl, plate, bottle, cup or tankard takes a serving of what is done (see CookPot.serve); an empty hand
 * opens the pot's wheel (take the last ingredient out, empty it, lift it off a hearth). Decided on the
 * server; the client only guesses whether the click did something.
 */
public final class PotClicks {
    private static final String LANG = "message." + MiddleEarth.MOD_ID + ".cooking_pot.";
    private static final String HUD = "hud." + MiddleEarth.MOD_ID + ".cooking_pot.";

    private PotClicks() {}

    public static boolean click(World world, PlayerEntity player, PotHolder holder, BlockPos pos, Direction side) {
        CookPot pot = holder.pot();
        if (pot == null) return false;
        ItemStack main = player.getMainHandStack();
        if (main.isEmpty()) {
            if (player instanceof ServerPlayerEntity server) ActionWheels.open(server, WheelTarget.block(pos, side));
            return true;
        }
        boolean client = world.isClient();
        if (main.isOf(Items.WATER_BUCKET) || isWaterBottle(main)) {
            boolean bucket = main.isOf(Items.WATER_BUCKET);
            if (!pot.dish().isEmpty()) return message(world, player, "serve_first");
            if (pot.liquid() != null) return message(world, player, "other_liquid");
            if (pot.water() >= CookPot.MAX_SERVINGS) return message(world, player, "full");
            if (client) return true;
            pot.addWater(bucket ? CookPot.MAX_SERVINGS : 1);
            exchange(player, main, new ItemStack(bucket ? Items.BUCKET : Items.GLASS_BOTTLE));
            done(world, holder, bucket ? SoundEvents.ITEM_BUCKET_EMPTY : SoundEvents.ITEM_BOTTLE_EMPTY);
            return true;
        }
        if (main.isOf(Items.MILK_BUCKET)) {
            // milk fills an empty pot, ready for a cheese's salt and extras
            if (!pot.dish().isEmpty()) return message(world, player, "serve_first");
            if (pot.water() > 0) return message(world, player, "other_liquid");
            if (client) return true;
            BrewContents milk = BrewContents.base(net.sevenstars.middleearth.features.cooking.cheese.Cheese.MILK);
            while (pot.addBrew(milk)) {}
            exchange(player, main, new ItemStack(Items.BUCKET));
            done(world, holder, SoundEvents.ITEM_BUCKET_EMPTY);
            return true;
        }
        BrewContents poured = main.getItem() instanceof DrinkVesselItem && DrinkVesselItem.isFull(main) ? main.get(DataComponentTypesME.BREW) : null;
        if (poured != null && !Brew.isHot(world, poured.brew())) {
            if (!pot.takesBrew(poured)) return message(world, player, !pot.dish().isEmpty() ? "serve_first"
                : pot.water() >= CookPot.MAX_SERVINGS ? "full" : "other_liquid");
            if (client) return true;
            pot.addBrew(poured);
            exchange(player, main, new ItemStack(main.getItem()));
            done(world, holder, SoundEvents.ITEM_BOTTLE_EMPTY);
            return true;
        }
        if (CookPot.isContainer(main)) {
            if (pot.dish().isEmpty()) {
                // an empty bucket over a pot still filling does nothing
                return main.isOf(Items.BUCKET) ? false : message(world, player, "nothing_to_serve");
            }
            BrewContents dishBrew = pot.dish().get(DataComponentTypesME.BREW);
            if (main.isOf(Items.BUCKET) && pot.dish().isOf(BrewItems.BASE_BOTTLE) && pot.servings() < CookPot.MAX_SERVINGS
                && dishBrew != null && !Brew.isHot(world, dishBrew.brew())) return message(world, player, "bucket_needs_full");
            if (client) return true;
            ItemStack serving = pot.serve(main, world);
            if (serving.isEmpty()) return message(world, player, "wrong_vessel");
            exchange(player, main, serving);
            done(world, holder, SoundEvents.ITEM_BOTTLE_FILL);
            return true;
        }
        if (!CookPot.accepts(main)) return false;
        if (!pot.dish().isEmpty()) return message(world, player, "serve_first");
        if (pot.ingredients().size() >= CookPot.MAX_INGREDIENTS) return message(world, player, "full");
        if (client) return true;
        pot.addIngredients(main, player.isSneaking(), player.isCreative());
        ItemStack left = pot.takeLeftovers();
        if (!left.isEmpty()) player.getInventory().offerOrDrop(left);
        done(world, holder, SoundEvents.ENTITY_GENERIC_SPLASH);
        return true;
    }

    private static boolean isWaterBottle(ItemStack stack) {
        PotionContentsComponent potion = stack.get(DataComponentTypes.POTION_CONTENTS);
        return stack.isOf(Items.POTION) && potion != null && potion.matches(Potions.WATER);
    }

    private static void exchange(PlayerEntity player, ItemStack main, ItemStack into) {
        player.setStackInHand(net.minecraft.util.Hand.MAIN_HAND, ItemUsage.exchangeStack(main, player, into));
    }

    private static boolean message(World world, PlayerEntity player, String key) {
        if (!world.isClient()) player.sendMessage(Text.translatable(LANG + key), true);
        return false;
    }

    private static void done(World world, PotHolder holder, SoundEvent sound) {
        holder.potChanged();
        var at = holder.potSurface();
        world.playSound(null, at.x, at.y, at.z, sound, SoundCategory.BLOCKS, 0.6F, 1.0F);
    }

    /** The hover HUD: ingredients by count, the water or the dish with its servings, the heat state and progress. */
    public static HudView hud(PotHolder holder, World world) {
        CookPot pot = holder.pot();
        List<ItemStack> items = new ArrayList<>();
        for (ItemStack in : pot.ingredients()) {
            ItemStack same = items.stream().filter(s -> ItemStack.areItemsAndComponentsEqual(s, in)).findFirst().orElse(null);
            if (same != null) same.increment(1);
            else items.add(in.copyWithCount(1));
        }
        List<ItemStack> out = !pot.dish().isEmpty() ? List.of(pot.dish().copyWithCount(pot.servings()))
            : pot.water() > 0 && pot.liquid() != null ? List.of(DrinkVesselItem.fill(new ItemStack(BrewItems.WINE_BOTTLE), world, pot.liquid()).copyWithCount(pot.water()))
            : pot.water() > 0 ? List.of(new ItemStack(Items.WATER_BUCKET, pot.water())) : List.of();
        CookPot.Heat heat = pot.heat(holder.potHeated());
        Text text;
        if (pot.isEmpty()) text = Text.translatable(HUD + "empty");
        else if (pot.dish().isEmpty() && pot.water() == 0) text = Text.translatable(HUD + "no_water");
        else if (pot.dish().isEmpty() && pot.ingredients().isEmpty()) text = pot.liquid() == null ? Text.translatable(HUD + "water", pot.water())
            : Text.translatable(HUD + "liquid", pot.liquid().drinkName(), pot.water());
        else if (!pot.dish().isEmpty()) text = Text.translatable(HUD + (heat == CookPot.Heat.COLD ? "served_cold" : "warm"), pot.servings());
        else text = Text.translatable(HUD + heat.name().toLowerCase(java.util.Locale.ROOT));
        return new HudView(items, out, null, heat == CookPot.Heat.COOKING ? pot.progress() : -1F, text);
    }

    private static @Nullable PotHolder holder(WheelContext context) {
        return PotHolder.of(context.blockEntity());
    }

    public static void register() {
        ActionWheels.registerCondition(MiddleEarth.id("pot_has_ingredients"), (context, args) -> {
            PotHolder holder = holder(context);
            return holder != null && !holder.pot().ingredients().isEmpty() && holder.pot().dish().isEmpty();
        });
        ActionWheels.registerCondition(MiddleEarth.id("pot_not_empty"), (context, args) -> {
            PotHolder holder = holder(context);
            return holder != null && !holder.pot().isEmpty();
        });
        ActionWheels.registerCondition(MiddleEarth.id("pot_liftable"), (context, args) -> {
            PotHolder holder = holder(context);
            return holder != null && holder.potLiftable() && holder.pot().isEmpty();
        });
        ActionWheels.registerAction(MiddleEarth.id("pot_take_last"), (context, args) -> {
            PotHolder holder = holder(context);
            if (holder == null) return;
            // what was poured from a bottle goes back into one
            ItemStack container = holder.pot().lastContainer();
            int slot = container.isEmpty() || context.player().isCreative() ? -1 : context.player().getInventory().getSlotWithStack(container);
            if (!container.isEmpty() && !context.player().isCreative() && slot < 0) return;
            ItemStack last = holder.pot().takeLast();
            if (last.isEmpty()) return;
            if (slot >= 0) context.player().getInventory().getStack(slot).decrement(1);
            context.player().getInventory().offerOrDrop(last);
            done(context.world(), holder, SoundEvents.ENTITY_ITEM_PICKUP);
        });
        ActionWheels.registerAction(MiddleEarth.id("pot_empty"), (context, args) -> {
            PotHolder holder = holder(context);
            if (holder == null) return;
            holder.pot().empty().forEach(stack -> context.player().getInventory().offerOrDrop(stack));
            done(context.world(), holder, SoundEvents.ITEM_BUCKET_EMPTY);
        });
        ActionWheels.registerAction(MiddleEarth.id("pot_lift"), (context, args) -> {
            PotHolder holder = holder(context);
            if (holder == null || !holder.potLiftable() || !holder.pot().isEmpty()) return;
            PotKind kind = holder.potKind();
            holder.liftPot();
            if (kind != null) context.player().getInventory().offerOrDrop(new ItemStack(kind.block()));
        });
        // closes the wheel and nothing else
        ActionWheels.registerAction(MiddleEarth.id("pot_exit"), (context, args) -> {});
        CrosshairHuds.registerSource(MiddleEarth.id("cooking_pot"), (context, args) -> {
            PotHolder holder = PotHolder.of(context.world().getBlockEntity(context.target().pos()));
            return holder == null ? null : hud(holder, context.world());
        });
    }
}
