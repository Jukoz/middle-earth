package net.sevenstars.middleearth.features.world.economy;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.minecraft.item.Item;
import net.minecraft.recipe.Ingredient;
import net.minecraft.recipe.Recipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.display.RecipeDisplay;
import net.minecraft.recipe.display.SlotDisplay;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.WorldSavePath;
import net.sevenstars.middleearth.features.world.settlement.SettlementRules;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The recipe roll-up behind /middle_earth values build: a crafted item is worth its cheapest recipe's inputs,
 * divided by how many it makes, times the station's labour mark-up. Hand-set and unsellable items are never
 * computed, and a recipe with any unvalued input is skipped. The result is written as an item_value file to commit.
 */
public final class ValueRollup {
    /** One recipe: each input slot lists the items that fit it. */
    public record Step(String station, List<List<Item>> inputs, Item output, int count) {}

    private static final int MAX_PASSES = 32;
    private static final Map<RecipeType<?>, String> STATIONS = Map.of(
            RecipeType.CRAFTING, "crafting", RecipeType.SMELTING, "smelting", RecipeType.BLASTING, "smelting",
            RecipeType.SMOKING, "smelting", RecipeType.CAMPFIRE_COOKING, "smelting", RecipeType.STONECUTTING, "stonecutting",
            RecipeType.SMITHING, "smithing");

    private ValueRollup() {}

    public static Map<Item, Double> compute(Map<Item, Double> hand, Set<Item> unsellable, List<Step> steps, Map<String, Double> markups) {
        Map<Item, Double> computed = new HashMap<>();
        for (int pass = 0; pass < MAX_PASSES; pass++) {
            boolean changed = false;
            for (Step step : steps) {
                if (hand.containsKey(step.output()) || unsellable.contains(step.output()) || step.count() < 1)
                    continue;
                double cost = 0;
                for (List<Item> slot : step.inputs()) {
                    double cheapest = Double.MAX_VALUE;
                    for (Item item : slot) {
                        Double value = hand.containsKey(item) ? hand.get(item) : computed.get(item);
                        if (value != null && !unsellable.contains(item))
                            cheapest = Math.min(cheapest, value);
                    }
                    if (cheapest == Double.MAX_VALUE) {
                        cost = -1;
                        break;
                    }
                    cost += cheapest;
                }
                if (cost < 0)
                    continue;
                double value = Math.max(0.01, Math.round(cost / step.count() * markups.getOrDefault(step.station(), 1.0) * 100) / 100.0);
                Double old = computed.get(step.output());
                if (old == null || value < old) {
                    computed.put(step.output(), value);
                    changed = true;
                }
            }
            if (!changed)
                break;
        }
        return computed;
    }

    public static List<Step> steps(MinecraftServer server) {
        List<Step> steps = new ArrayList<>();
        for (RecipeEntry<?> entry : server.getRecipeManager().values()) {
            Recipe<?> recipe = entry.value();
            String station = STATIONS.get(recipe.getType());
            if (station == null)
                continue;
            List<Ingredient> ingredients = recipe.getIngredientPlacement().getIngredients();
            List<RecipeDisplay> displays = recipe.getDisplays();
            if (ingredients.isEmpty() || displays.isEmpty())
                continue;
            Step result = result(station, ingredients, displays.getFirst().result());
            if (result != null)
                steps.add(result);
        }
        return steps;
    }

    private static @Nullable Step result(String station, List<Ingredient> ingredients, SlotDisplay display) {
        Item output;
        int count;
        if (display instanceof SlotDisplay.StackSlotDisplay stack) {
            output = stack.stack().getItem();
            count = stack.stack().getCount();
        } else if (display instanceof SlotDisplay.ItemSlotDisplay item) {
            output = item.item().value();
            count = 1;
        } else {
            return null;
        }
        List<List<Item>> inputs = new ArrayList<>();
        for (Ingredient ingredient : ingredients)
            inputs.add(ingredient.getMatchingItems().map(e -> e.value()).toList());
        return new Step(station, inputs, output, count);
    }

    /** Runs the roll-up on the loaded recipes and writes it into the world folder; returns the file and item count. */
    public static Map.Entry<Path, Integer> build(MinecraftServer server) throws IOException {
        ItemValues values = ItemValues.get();
        Set<Item> unsellable = new HashSet<>();
        for (Item item : Registries.ITEM)
            if (values.unsellable(item))
                unsellable.add(item);
        Map<Item, Double> computed = compute(values.hand(), unsellable, steps(server), SettlementRules.get(server).pricing().markups());
        JsonObject sorted = new JsonObject();
        computed.entrySet().stream().sorted(Comparator.comparing(e -> Registries.ITEM.getId(e.getKey()).toString()))
                .forEach(e -> sorted.addProperty(Registries.ITEM.getId(e.getKey()).toString(), e.getValue()));
        JsonObject root = new JsonObject();
        root.addProperty("computed", true);
        root.add("values", sorted);
        Path file = server.getSavePath(WorldSavePath.ROOT).resolve("middle-earth").resolve("item_value_computed.json");
        Files.createDirectories(file.getParent());
        Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(root) + "\n");
        return Map.entry(file, computed.size());
    }
}
