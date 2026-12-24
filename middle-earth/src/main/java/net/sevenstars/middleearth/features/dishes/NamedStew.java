package net.sevenstars.middleearth.features.dishes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.Ingredient;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.item.DataComponentTypesME;

import java.util.List;

/**
 * A stew with its own name: the crockpot's plain stew takes {@code name} (a lang key) when what went into it covers
 * every one of {@code needs}. Other ingredients may go in as well; the first match in registry order wins.
 */
public record NamedStew(String name, List<Ingredient> needs) {
    public static final Codec<NamedStew> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.fieldOf("name").forGetter(NamedStew::name),
        Ingredient.CODEC.listOf().fieldOf("needs").forGetter(NamedStew::needs)
    ).apply(instance, NamedStew::new));

    boolean matches(List<Item> in) {
        return needs.stream().allMatch(need -> in.stream().anyMatch(item -> need.test(new ItemStack(item))));
    }

    /** Names a plain stew whose ingredients match a named stew; returns the same stack. */
    public static ItemStack stamp(ServerWorld world, ItemStack stew) {
        List<Item> in = stew.get(DataComponentTypesME.STEW_INGREDIENTS);
        if (in == null || in.isEmpty()) return stew;
        world.getRegistryManager().getOptional(DishIngredients.NAMED_STEW).flatMap(registry -> registry.stream()
            .filter(named -> named.matches(in)).findFirst())
            .ifPresent(named -> stew.set(DataComponentTypes.ITEM_NAME, Text.translatable(named.name())));
        return stew;
    }
}
