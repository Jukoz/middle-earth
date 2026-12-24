package net.sevenstars.middleearth.features.npcs.routine;

import net.fabricmc.fabric.api.tag.convention.v2.ConventionalItemTags;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.recipe.AbstractCookingRecipe;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.cooking.barley.BarleyItems;
import net.sevenstars.middleearth.features.cooking.brew.BrewItems;
import net.sevenstars.middleearth.features.farming.FarmingItems;
import net.sevenstars.middleearth.item.FoodItemsME;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJobs;
import net.sevenstars.middleearth.features.npcs.jobs.NpcJob;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

// Every input is something other jobs carry home, so the trades live off each other
public final class TradeRecipes {
    // A drink recipe also names its brew, picked by the maker's faction
    private record Recipe(Set<Item> inputs, int count, Item output, @Nullable Function<String, Identifier> brew) {
        Recipe(Set<Item> inputs, int count, Item output) {
            this(inputs, count, output, null);
        }
    }

    public record Order(BlockPos from, Item input, int count, Item output, @Nullable Identifier brew) {}

    // No inputs means nothing to do, unless lenient (a smith still mends tools)
    // Cooking is a furnace recipe type that counts for inputs of that kind
    private record Trade(List<Recipe> recipes, @Nullable RecipeType<? extends AbstractCookingRecipe> cooking, Predicate<ItemStack> cookable, boolean lenient) {}

    private static final Map<Identifier, Trade> TRADES = new HashMap<>();

    private TradeRecipes() {}

    static {
        Item wildWheat = NatureBlockRegistryME.WILD_WHEAT.asItem();
        List<Recipe> kitchen = List.of(
                new Recipe(Set.of(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM, NatureBlockRegistryME.WHITE_MUSHROOM.asItem()), 2, Items.MUSHROOM_STEW),
                new Recipe(Set.of(Items.BEETROOT, NatureBlockRegistryME.WILD_BEETROOT.asItem()), 3, Items.BEETROOT_SOUP),
                new Recipe(Set.of(Items.CARROT, FarmingItems.ONION, FarmingItems.LEEK, FoodItemsME.LETTUCE, FarmingItems.GARLIC, FoodItemsME.TOMATO,
                        FoodItemsME.BELL_PEPPER, FoodItemsME.CUCUMBER, NatureBlockRegistryME.WILD_CARROT.asItem(), NatureBlockRegistryME.WILD_ONION.asItem(),
                        NatureBlockRegistryME.WILD_LEEK.asItem(), NatureBlockRegistryME.WILD_LETTUCE.asItem(), NatureBlockRegistryME.WILD_GARLIC.asItem(),
                        NatureBlockRegistryME.WILD_TOMATO.asItem(), NatureBlockRegistryME.WILD_BELL_PEPPER.asItem(),
                        NatureBlockRegistryME.WILD_CUCUMBER.asItem()), 3, FoodItemsME.VEGETABLE_SOUP),
                new Recipe(Set.of(Items.COD, Items.SALMON), 2, FoodItemsME.FISH_STEW));
        List<Recipe> bakery = List.of(
                new Recipe(Set.of(Items.WHEAT, wildWheat), 3, Items.BREAD),
                new Recipe(Set.of(Items.SWEET_BERRIES, FoodItemsME.STRAWBERRIES, FoodItemsME.TOUGH_BERRIES), 3, FoodItemsME.BERRY_PIE));
        bakery = new ArrayList<>(bakery);
        bakery.add(new Recipe(Set.of(BarleyItems.BARLEY), 3, BarleyItems.BARLEY_BREAD));
        List<Recipe> brewery = List.of(
                new Recipe(Set.of(Items.WHEAT, wildWheat, BarleyItems.BARLEY, BarleyItems.MALT), 3, BrewItems.DECANTER, TradeRecipes::ale),
                new Recipe(Set.of(Items.HONEYCOMB, Items.HONEY_BOTTLE), 2, BrewItems.DECANTER, faction -> brew("mead")),
                new Recipe(Set.of(BrewItems.RED_GRAPES), 3, BrewItems.WINE_BOTTLE, faction -> brew("red_wine")),
                new Recipe(Set.of(BrewItems.WHITE_GRAPES), 3, BrewItems.WINE_BOTTLE, faction -> brew("white_wine")),
                new Recipe(Set.of(Items.APPLE), 3, BrewItems.DECANTER, faction -> brew("cider")));
        List<Recipe> pottery = List.of(
                new Recipe(Set.of(Items.CLAY_BALL), 1, Items.BRICK),
                new Recipe(Set.of(Items.CLAY), 1, Items.TERRACOTTA));

        // Smoker recipes count for a kitchen too, covering fish and game
        add(NpcJobs.COOK, new Trade(kitchen, RecipeType.SMOKING, stack -> true, false));
        // an inn also pours its people's ale
        List<Recipe> inn = new ArrayList<>(kitchen);
        inn.add(brewery.getFirst());
        add(NpcJobs.INNKEEPER, new Trade(inn, RecipeType.SMOKING, stack -> true, false));
        add(NpcJobs.BAKER, new Trade(bakery, null, stack -> false, false));
        add(NpcJobs.BREWER, new Trade(brewery, null, stack -> false, false));
        // Ore from miners. Ore only, or the armoury's swords get melted down
        add(NpcJobs.SMITH, new Trade(List.of(), RecipeType.BLASTING,
                stack -> stack.isIn(ConventionalItemTags.ORES) || stack.isIn(ConventionalItemTags.RAW_MATERIALS), true));
        add(NpcJobs.POTTER, new Trade(pottery, null, stack -> false, true));
    }

    private static Identifier brew(String path) {
        return net.sevenstars.middleearth.MiddleEarth.id(path);
    }

    // Each people's everyday ale, by the faction's id
    private static Identifier ale(String faction) {
        if(faction.contains("longbeard") || faction.contains("durin") || faction.contains("dwar") || faction.contains("erebor")
                || faction.contains("iron_hills") || faction.contains("blue_mountains"))
            return brew("stout");
        if(faction.contains("mordor") || faction.contains("gundabad") || faction.contains("isengard") || faction.contains("misty")
                || faction.contains("goblin") || faction.contains("orc") || faction.contains("dol_guldur"))
            return brew("orc_draught");
        if(faction.contains("shire") || faction.contains("hobbit"))
            return brew("shire_ale");
        if(faction.contains("bree"))
            return brew("bree_beer");
        if(faction.contains("rohan"))
            return brew("rohan_ale");
        return brew("ale");
    }

    private static void add(RegistryKey<NpcJob> job, Trade trade) {
        TRADES.put(job.getValue(), trade);
    }

    private static boolean worksFromStock(@Nullable Identifier job) {
        return job != null && TRADES.containsKey(job);
    }

    public static boolean needsStock(@Nullable Identifier job) {
        return worksFromStock(job) && !TRADES.get(job).lenient();
    }

    // What to make is random, so a kitchen doesn't only cook fish. Taken from the nearest store that has it
    public static @Nullable Order order(ServerWorld world, SiteStock stock, @Nullable Identifier job, @Nullable Identifier faction, BlockPos home, Random random) {
        if(!worksFromStock(job))
            return null;
        Trade trade = TRADES.get(job);
        List<Order> possible = new ArrayList<>();
        for(SiteStock.Holding holding : stock.all(world)) {
            for(Recipe recipe : trade.recipes()) {
                if(!recipe.inputs().contains(holding.item()) || holding.count() < recipe.count())
                    continue;
                Identifier brew = recipe.brew() == null ? null : recipe.brew().apply(faction == null ? "" : faction.getPath());
                // a drink this maker's people don't make
                if(recipe.brew() != null && brew == null)
                    continue;
                possible.add(new Order(holding.place(), holding.item(), recipe.count(), recipe.output(), brew));
            }
            if(trade.cooking() != null && trade.cookable().test(holding.item().getDefaultStack())) {
                Item cooked = cookedOf(world, trade.cooking(), holding.item());
                if(cooked != null)
                    possible.add(new Order(holding.place(), holding.item(), 1, cooked, null));
            }
        }
        if(possible.isEmpty())
            return null;
        Item output = possible.get(random.nextInt(possible.size())).output();
        Order nearest = null;
        for(Order candidate : possible) {
            if(candidate.output() == output && (nearest == null || candidate.from().getSquaredDistance(home) < nearest.from().getSquaredDistance(home)))
                nearest = candidate;
        }
        return nearest;
    }

    private static <T extends AbstractCookingRecipe> @Nullable Item cookedOf(ServerWorld world, RecipeType<T> type, Item raw) {
        SingleStackRecipeInput input = new SingleStackRecipeInput(new ItemStack(raw));
        return world.getRecipeManager().getFirstMatch(type, input, world)
                .map(entry -> entry.value().craft(input, world.getRegistryManager()).getItem()).orElse(null);
    }
}
