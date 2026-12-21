package net.sevenstars.middleearth.features.cooking.lembas;

import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.registry.CompostingChanceRegistry;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponents;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectCategory;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.consume.ApplyEffectsConsumeEffect;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.entry.RegistryEntry;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.registration.ItemRegistrar;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.item.utils.ItemGroupsME;

/**
 * Lembas grain (Yavanna's corn, wild in Elven glades) and the waybread made from it: the grain is baked in the crockpot
 * into Unwrapped Lembas, which a mallorn leaf turns into ME's Lembas. Lembas also gives Waybread: hunger drains at half
 * speed for ten minutes (WaybreadExhaustionMixin halves the player's exhaustion while it lasts).
 */
public class LembasItems {
    private static final ItemRegistrar FOOD = ItemRegistrar.forGroup(ItemGroupsME.FOOD_CONTENTS);
    private static final ItemRegistrar RESOURCES = ItemRegistrar.forGroup(ItemGroupsME.RESOURCES_CONTENTS);

    public static final RegistryEntry<StatusEffect> WAYBREAD = Registry.registerReference(Registries.STATUS_EFFECT, MiddleEarth.id("waybread"),
            new Waybread());
    public static final int WAYBREAD_TICKS = 12000;

    public static final Item LEMBAS_GRAIN = RESOURCES.register("lembas_grain", Item::new, new Item.Settings());
    public static final Item LEMBAS_GRAIN_SEEDS = RESOURCES.register("lembas_grain_seeds",
            settings -> new BlockItem(LembasBlocks.LEMBAS_GRAIN_CROP, settings), new Item.Settings());
    public static final Item UNWRAPPED_LEMBAS = FOOD.register("unwrapped_lembas", Item::new,
            new Item.Settings().food(new FoodComponent(4, 2.4F, false)));

    static {
        CompostingChanceRegistry.INSTANCE.add(LEMBAS_GRAIN_SEEDS, 0.3F);
        CompostingChanceRegistry.INSTANCE.add(LembasBlocks.WILD_LEMBAS_GRAIN, 0.5F);
        CompostingChanceRegistry.INSTANCE.add(LEMBAS_GRAIN, 0.65F);
    }

    public static void register() {
        DefaultItemComponentEvents.MODIFY.register(context -> context.modify(FoodItemsME.LEMBAS, components ->
                components.add(DataComponentTypes.CONSUMABLE, ConsumableComponents.food()
                        .consumeEffect(new ApplyEffectsConsumeEffect(new StatusEffectInstance(WAYBREAD, WAYBREAD_TICKS))).build())));
    }

    private static class Waybread extends StatusEffect {
        Waybread() {
            super(StatusEffectCategory.BENEFICIAL, 0xE8DCA8);
        }
    }
}
