package net.sevenstars.middleearth.features.cooking.compat;

import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.registry.display.ServerDisplayRegistry;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.cooking.CookingRecipes;
import net.sevenstars.middleearth.features.cooking.brew.Brew;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.features.cooking.brew.BrewItems;
import net.sevenstars.middleearth.features.cooking.brew.Dorwinion;
import net.sevenstars.middleearth.features.cooking.brew.DrinkVesselItem;
import net.sevenstars.middleearth.features.cooking.pot.CookPot;
import net.sevenstars.middleearth.features.cooking.recipe.ButcheringRecipe;
import net.sevenstars.middleearth.features.cooking.recipe.CrockpotRecipe;
import net.sevenstars.middleearth.features.cooking.spit.SpitRoast;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;

import java.util.ArrayList;
import java.util.List;

/** Builds the REI pages for the cooking stations on the server, from the loaded recipes and the brew and roast data. */
public final class CookingDisplays {
    public static final CategoryIdentifier<CookingDisplay> CROCKPOT = CategoryIdentifier.of(MiddleEarth.MOD_ID, "crockpot");
    public static final CategoryIdentifier<CookingDisplay> SPIT = CategoryIdentifier.of(MiddleEarth.MOD_ID, "roasting_spit");
    public static final CategoryIdentifier<CookingDisplay> BUTCHERING = CategoryIdentifier.of(MiddleEarth.MOD_ID, "butchering");
    public static final CategoryIdentifier<CookingDisplay> KEG = CategoryIdentifier.of(MiddleEarth.MOD_ID, "keg");
    public static final CategoryIdentifier<?> CAMPFIRE = CategoryIdentifier.of("minecraft", "plugins/campfire");
    private static final String NOTE = "rei." + MiddleEarth.MOD_ID + ".";

    private CookingDisplays() {}

    public static void register(ServerDisplayRegistry registry, MinecraftServer server) {
        ServerWorld world = server.getOverworld();
        for (RecipeEntry<CrockpotRecipe> entry : server.getRecipeManager().getAllOfType(CookingRecipes.CROCKPOT)) {
            CrockpotRecipe recipe = entry.value();
            List<EntryIngredient> inputs = new ArrayList<>(EntryIngredients.ofIngredients(recipe.inputs));
            inputs.add(EntryIngredients.of(recipe.liquid.map(brew -> brew.equals(net.sevenstars.middleearth.features.cooking.cheese.Cheese.MILK) ? new ItemStack(Items.MILK_BUCKET) : vessel(world, brew, 0))
                .orElse(new ItemStack(Items.WATER_BUCKET))));
            ItemStack dish = recipe.output.isOf(net.sevenstars.middleearth.features.cooking.cheese.Cheese.CURD) && recipe.output.contains(net.sevenstars.middleearth.item.DataComponentTypesME.BREW)
                ? net.sevenstars.middleearth.features.cooking.cheese.Cheese.stamp(recipe.output.copy(), world, recipe.output.get(net.sevenstars.middleearth.item.DataComponentTypesME.BREW))
                : BrewContents.stamp(recipe.output.copy(), world);
            BrewContents drink = dish.get(net.sevenstars.middleearth.item.DataComponentTypesME.BREW);
            List<EntryIngredient> outputs;
            String note;
            if (drink != null && Brew.isHot(world, drink.brew())) {
                outputs = List.of(EntryIngredients.ofItemStacks(List.of(DrinkVesselItem.fill(new ItemStack(BrewItems.WOODEN_CUP), world, drink),
                    DrinkVesselItem.fill(new ItemStack(BrewItems.WOODEN_TANKARD), world, drink), DrinkVesselItem.bottle(world, drink))));
                note = "crockpot.hot";
            } else if (dish.isOf(BrewItems.BASE_BOTTLE)) {
                outputs = List.of(EntryIngredients.of(dish));
                note = "crockpot.base";
            } else {
                outputs = List.of(EntryIngredients.of(dish));
                note = "crockpot.dish";
            }
            if (recipe.fullPot) note += "_full";
            registry.add(new CookingDisplay(CROCKPOT.getIdentifier(), inputs, outputs, NOTE + note, List.of(String.valueOf(CookPot.MAX_SERVINGS))));
        }
        Registry<SpitRoast> roasts = server.getRegistryManager().getOrThrow(DynamicRegistriesME.SPIT_ROAST);
        for (SpitRoast roast : roasts) {
            registry.add(new CookingDisplay(SPIT.getIdentifier(), List.of(EntryIngredients.of(roast.input())),
                List.of(EntryIngredients.of(roast.portion().copyWithCount(roast.portion().getCount() * roast.portions()))), NOTE + "roasting_spit.time",
                List.of(String.valueOf(roast.time() / 20), String.valueOf(roast.time() / 40))));
        }
        for (RecipeEntry<?> entry : server.getRecipeManager().getAllOfType(RecipeType.CRAFTING)) {
            if (!(entry.value() instanceof ButcheringRecipe recipe)) continue;
            registry.add(new CookingDisplay(BUTCHERING.getIdentifier(), List.of(EntryIngredients.ofIngredient(recipe.tool()), EntryIngredients.ofIngredient(recipe.input())),
                List.of(EntryIngredients.of(recipe.result())), NOTE + "butchering", List.of()));
        }
        Registry<Brew> brews = server.getRegistryManager().getOrThrow(DynamicRegistriesME.BREW);
        for (var entry : brews.getIndexedEntries()) {
            Brew brew = entry.value();
            Identifier id = entry.getKey().orElseThrow().getValue();
            if (brew.hot() || id.equals(net.sevenstars.middleearth.features.cooking.cheese.Cheese.MILK)) continue;
            if (brew.cheese()) {
                // a curd cures into a wheel
                registry.add(new CookingDisplay(KEG.getIdentifier(), List.of(EntryIngredients.of(net.sevenstars.middleearth.features.cooking.cheese.Cheese.stamp(new ItemStack(net.sevenstars.middleearth.features.cooking.cheese.Cheese.CURD), world, BrewContents.base(id)))),
                    List.of(EntryIngredients.of(net.sevenstars.middleearth.features.cooking.cheese.Cheese.wheel(world, BrewContents.base(id)))), NOTE + "keg", List.of(String.valueOf(Math.max(1, brew.ferment() / 1200)))));
                continue;
            }
            List<EntryIngredient> inputs;
            if (id.equals(Dorwinion.VINTAGE) || id.equals(Dorwinion.SPARKLING)) {
                boolean white = id.equals(Dorwinion.SPARKLING);
                ItemStack must = BrewContents.stamp(new ItemStack(BrewItems.BASE_BOTTLE), world, BrewContents.base(white ? Dorwinion.WHITE_WINE : Dorwinion.STYLE));
                must.set(Dorwinion.GRAPES, "dorwinion");
                ItemStack keg = new ItemStack(net.sevenstars.middleearth.features.cooking.brew.BrewBlocks.KEG);
                keg.set(Dorwinion.KEG_WOOD, white ? Dorwinion.WALNUT : Dorwinion.MULBERRY);
                inputs = List.of(EntryIngredients.of(keg), EntryIngredients.of(must));
            } else {
                inputs = List.of(EntryIngredients.of(BrewContents.stamp(new ItemStack(BrewItems.BASE_BOTTLE), world, BrewContents.base(id))));
            }
            registry.add(new CookingDisplay(KEG.getIdentifier(), inputs,
                List.of(EntryIngredients.of(vessel(world, id, 0))), NOTE + "keg", List.of(String.valueOf(Math.max(1, brew.ferment() / 1200)))));
        }
    }

    // a full wine bottle of the brew, for showing a liquid or a drawn drink
    private static ItemStack vessel(ServerWorld world, Identifier brew, int age) {
        return DrinkVesselItem.fill(new ItemStack(BrewItems.WINE_BOTTLE), world, new BrewContents(brew, age, java.util.Optional.empty(),
            java.util.Optional.empty(), java.util.Optional.empty()));
    }
}
