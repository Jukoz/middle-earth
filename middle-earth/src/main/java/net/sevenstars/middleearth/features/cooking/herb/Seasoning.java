package net.sevenstars.middleearth.features.cooking.herb;

import net.minecraft.component.ComponentType;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ConsumableComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.consume.ConsumeEffect;
import net.minecraft.item.consume.RemoveEffectsConsumeEffect;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKeys;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;

import java.util.ArrayList;
import java.util.List;

/**
 * One herb on a crockpot dish or a spit roast: +1 nutrition and saturation fresh, +2 dried, and eating it clears the
 * herb's bad effect. The herb is kept on the food for its tooltip, and a seasoned food takes no second herb.
 */
public final class Seasoning {
    public static final ComponentType<Item> SEASONED = Registry.register(Registries.DATA_COMPONENT_TYPE, MiddleEarth.id("seasoned"),
            ComponentType.<Item>builder().codec(Registries.ITEM.getCodec()).packetCodec(PacketCodecs.registryValue(RegistryKeys.ITEM)).build());

    private Seasoning() {
    }

    public static boolean isHerb(ItemStack stack) {
        return stack.isIn(HerbItems.HERBS);
    }

    /** True when {@code food} could take {@code herb}: a food, not a drink, not yet seasoned. */
    public static boolean takes(ItemStack food, Item herb) {
        return Herb.of(herb) != null && food.contains(DataComponentTypes.FOOD) && !food.contains(SEASONED)
                && !food.contains(DataComponentTypesME.BREW);
    }

    /** Seasons {@code food} in place with {@code herb} when it takes it; returns it either way. */
    public static ItemStack season(ItemStack food, Item herb) {
        if (!takes(food, herb)) return food;
        Herb kind = Herb.of(herb);
        int bonus = HerbItems.isDried(herb) ? 2 : 1;
        FoodComponent was = food.get(DataComponentTypes.FOOD);
        food.set(DataComponentTypes.FOOD, new FoodComponent(was.nutrition() + bonus, was.saturation() + bonus, was.canAlwaysEat()));
        ConsumableComponent use = food.get(DataComponentTypes.CONSUMABLE);
        if (use != null) {
            List<ConsumeEffect> effects = new ArrayList<>(use.onConsumeEffects());
            if (kind.cure != null) effects.add(new RemoveEffectsConsumeEffect(kind.cure));
            food.set(DataComponentTypes.CONSUMABLE, new ConsumableComponent(use.consumeSeconds(), use.useAction(), use.sound(),
                    use.hasConsumeParticles(), effects));
        }
        food.set(SEASONED, herb);
        return food;
    }
}
