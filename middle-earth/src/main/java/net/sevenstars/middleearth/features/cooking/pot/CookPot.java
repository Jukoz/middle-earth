package net.sevenstars.middleearth.features.cooking.pot;

import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.ContainerComponent;
import net.minecraft.component.type.FoodComponent;
import net.minecraft.item.BlockItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.GameplayConfigME;
import net.sevenstars.middleearth.features.cooking.CookingItems;
import net.sevenstars.middleearth.features.cooking.CookingRecipes;
import net.sevenstars.middleearth.features.cooking.block.plate.PlateBlock;
import net.sevenstars.middleearth.features.cooking.brew.Brew;
import net.sevenstars.middleearth.features.cooking.brew.BrewContents;
import net.sevenstars.middleearth.features.cooking.brew.BrewItems;
import net.sevenstars.middleearth.features.cooking.brew.DrinkVesselItem;
import net.sevenstars.middleearth.features.cooking.herb.Seasoning;
import net.sevenstars.middleearth.features.cooking.recipe.CrockpotRecipe;
import net.sevenstars.middleearth.features.cooking.recipe.PotRecipeInput;
import net.sevenstars.middleearth.item.DataComponentTypesME;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * What is in a crockpot, wherever it stands (hanging over a campfire, or in a coal forge's coals or on its grille).
 * Liquid goes in by the serving: water (a bucket fills it, a bottle adds one) or a finished brew poured from a full
 * vessel; ingredients go in one by one. Heated with liquid and ingredients in, it warms up, cooks, and turns them into
 * as many servings of the dish as there was liquid: a set recipe's dish when ingredients and liquid match one, else a
 * plain Stew that remembers what went in and is always weaker. Done, it holds the dish warm while heated. Stews go
 * into a bowl or onto a plate, brew bases into a bottle (or a full pot into a bucket), hot drinks into a cup, tankard
 * or bottle.
 */
public final class CookPot {
    public static final int MAX_SERVINGS = 4, MAX_INGREDIENTS = 6, WARM_UP = 100;
    public static final TagKey<Item> INGREDIENTS = TagKey.of(RegistryKeys.ITEM, MiddleEarth.id("cooking_pot_ingredients"));

    public enum Heat { COLD, WARMING, COOKING, WARM }

    private static int cookTicks() {
        return GameplayConfigME.POT_COOK_SECONDS * 20;
    }

    private int water;
    // what the last ingredients added left behind (empty honey bottles), for the clicker to take
    private ItemStack leftovers = ItemStack.EMPTY;

    public ItemStack takeLeftovers() {
        ItemStack out = leftovers;
        leftovers = ItemStack.EMPTY;
        return out;
    }
    // null while the liquid is water
    private @Nullable BrewContents liquid;
    private final List<ItemStack> ingredients = new ArrayList<>();
    private ItemStack dish = ItemStack.EMPTY;
    private int servings;
    private float cooked;
    private int warmth;

    public int water() {
        return water;
    }

    public @Nullable BrewContents liquid() {
        return liquid;
    }

    public List<ItemStack> ingredients() {
        return ingredients;
    }

    public ItemStack dish() {
        return dish;
    }

    public int servings() {
        return servings;
    }

    public boolean isEmpty() {
        return water == 0 && ingredients.isEmpty() && dish.isEmpty();
    }

    /** How full it is, 0..1: water before cooking, servings after. */
    public float fill() {
        return (dish.isEmpty() ? water : servings) / (float) MAX_SERVINGS;
    }

    public boolean cooking() {
        return dish.isEmpty() && water > 0 && !ingredients.isEmpty();
    }

    /** Adds up to {@code servings} of water; how many went in. */
    public int addWater(int servings) {
        if (!dish.isEmpty() || liquid != null) return 0;
        int added = Math.min(servings, MAX_SERVINGS - water);
        water += added;
        return added;
    }

    /** Pours in a serving of a finished brew; false when the pot is full, done or holds another liquid. */
    public boolean addBrew(BrewContents drink) {
        if (!dish.isEmpty() || water >= MAX_SERVINGS) return false;
        if (water > 0 && (liquid == null || !liquid.brew().equals(drink.brew()))) return false;
        if (water == 0) liquid = drink;
        water++;
        return true;
    }

    /** True when {@code drink} could be poured in now. */
    public boolean takesBrew(BrewContents drink) {
        return dish.isEmpty() && water < MAX_SERVINGS && (water == 0 || liquid != null && liquid.brew().equals(drink.brew()));
    }

    public static boolean accepts(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.isIn(INGREDIENTS)) return true;
        // drinks are poured in, not cooked
        if (stack.contains(DataComponentTypesME.BREW)) return false;
        // served dishes don't go back in
        var use = stack.get(DataComponentTypes.USE_REMAINDER);
        if (use != null && (use.convertInto().isOf(Items.BOWL) || use.convertInto().isOf(Items.GLASS_BOTTLE))) return false;
        return stack.contains(DataComponentTypes.FOOD);
    }

    /** Puts one of the stack in, or as many as fit when {@code all}; how many went in. */
    public int addIngredients(ItemStack stack, boolean all, boolean creative) {
        if (!dish.isEmpty() || !accepts(stack)) return 0;
        // one kind of herb seasons a pot (a tea may take two of it); a cheese in milk may take more
        if (Seasoning.isHerb(stack) && !inMilk()) {
            if (ingredients.stream().anyMatch(h -> Seasoning.isHerb(h) && !ItemStack.areItemsEqual(h, stack))) return 0;
            all = false;
        }
        int added = 0;
        while (ingredients.size() < MAX_INGREDIENTS && added < stack.getCount() && (all || added == 0)) {
            ingredients.add(stack.copyWithCount(1));
            added++;
        }
        if (!creative) {
            // a honey bottle leaves its bottle behind
            ItemStack left = stack.getItem().getRecipeRemainder();
            stack.decrement(added);
            if (!left.isEmpty()) leftovers = left.copyWithCount(added);
        }
        if (added > 0) cooked = 0;
        return added;
    }

    private boolean inMilk() {
        return liquid != null && liquid.brew().equals(net.sevenstars.middleearth.features.cooking.cheese.Cheese.MILK);
    }

    /** The container the last ingredient came in (a honey bottle's glass bottle), which taking it back costs. */
    public ItemStack lastContainer() {
        return ingredients.isEmpty() || !dish.isEmpty() ? ItemStack.EMPTY : ingredients.getLast().getItem().getRecipeRemainder();
    }

    public ItemStack takeLast() {
        if (ingredients.isEmpty() || !dish.isEmpty()) return ItemStack.EMPTY;
        cooked = 0;
        return ingredients.removeLast();
    }

    /** Clears the pot; the ingredients come back, water, any dish and anything poured in from a bottle are poured out. */
    public List<ItemStack> empty() {
        List<ItemStack> back = new ArrayList<>(ingredients.stream().filter(stack -> stack.getItem().getRecipeRemainder().isEmpty()).toList());
        ingredients.clear();
        water = 0;
        liquid = null;
        dish = ItemStack.EMPTY;
        servings = 0;
        cooked = 0;
        return back;
    }

    /** A serving into the given empty container, or empty when it doesn't fit (see the class note for which takes what). */
    public ItemStack serve(ItemStack container, World world) {
        if (dish.isEmpty() || servings <= 0) return ItemStack.EMPTY;
        ItemStack out = serving(container, world);
        if (out.isEmpty()) return out;
        if (out.isOf(BrewItems.BASE_BUCKET)) servings = 0;
        if (--servings <= 0) {
            dish = ItemStack.EMPTY;
            servings = 0;
        }
        return out;
    }

    private ItemStack serving(ItemStack container, World world) {
        BrewContents brew = dish.get(DataComponentTypesME.BREW);
        if (brew != null && Brew.isHot(world, brew.brew())) {
            if (container.getItem() instanceof DrinkVesselItem && !DrinkVesselItem.isFull(container)) return DrinkVesselItem.fill(container, world, brew);
            return container.isOf(Items.GLASS_BOTTLE) ? DrinkVesselItem.bottle(world, brew) : ItemStack.EMPTY;
        }
        if (dish.isOf(net.sevenstars.middleearth.features.cooking.cheese.Cheese.CURD)) {
            // each curd comes out wrapped in a sheet of paper
            return container.isOf(Items.PAPER) ? dish.copyWithCount(1) : ItemStack.EMPTY;
        }
        if (dish.isOf(BrewItems.BASE_BOTTLE)) {
            // a brew base goes to its keg by the bottle, or a whole pot's worth in a bucket
            if (container.isOf(Items.BUCKET)) return servings < MAX_SERVINGS ? ItemStack.EMPTY : dish.copyComponentsToNewStack(BrewItems.BASE_BUCKET, 1);
            return container.isOf(Items.GLASS_BOTTLE) ? dish.copyWithCount(1) : ItemStack.EMPTY;
        }
        if (container.getItem() instanceof BlockItem item && item.getBlock() instanceof PlateBlock) {
            // eaten off the plate, a stew leaves no bowl behind
            ItemStack food = dish.copyWithCount(1);
            food.remove(DataComponentTypes.USE_REMAINDER);
            ItemStack plate = new ItemStack(item);
            plate.set(DataComponentTypes.CONTAINER, ContainerComponent.fromStacks(List.of(food)));
            return plate;
        }
        var use = dish.get(DataComponentTypes.USE_REMAINDER);
        Item into = use == null ? Items.BOWL : use.convertInto().getItem();
        return container.isOf(into) ? dish.copyWithCount(1) : ItemStack.EMPTY;
    }

    /** True when {@code stack} is something a serving could be taken into. */
    public static boolean isContainer(ItemStack stack) {
        return stack.isOf(Items.BOWL) || stack.isOf(Items.GLASS_BOTTLE) || stack.isOf(Items.BUCKET) || stack.isOf(Items.PAPER)
            || stack.getItem() instanceof DrinkVesselItem && !DrinkVesselItem.isFull(stack)
            || stack.getItem() instanceof BlockItem item && item.getBlock() instanceof PlateBlock && !stack.contains(DataComponentTypes.CONTAINER);
    }

    /** One tick at {@code speed}; true when what is shown changed (the dish came out). */
    public boolean tick(ServerWorld world, Vec3d surface, boolean heated, float speed) {
        if (!heated) {
            warmth = 0;
            return false;
        }
        if (warmth < WARM_UP) {
            warmth++;
            return false;
        }
        if (!cooking()) return false;
        if (world.getTime() % 8 == 0) {
            world.spawnParticles(ParticleTypes.BUBBLE_POP, surface.x, surface.y, surface.z, 2, 0.08, 0, 0.08, 0);
            if (world.random.nextInt(6) == 0) {
                world.playSound(null, surface.x, surface.y, surface.z, SoundEvents.BLOCK_BUBBLE_COLUMN_BUBBLE_POP, SoundCategory.BLOCKS, 0.5F, 0.9F);
            }
        }
        cooked += speed;
        if (cooked < cookTicks()) return false;
        finish(world);
        world.playSound(null, surface.x, surface.y, surface.z, SoundEvents.BLOCK_BREWING_STAND_BREW, SoundCategory.BLOCKS, 0.8F, 0.8F);
        return true;
    }

    private void finish(ServerWorld world) {
        // a herb seasons the dish: one whose recipe calls for it (stewed coney), else the one the rest makes; with
        // nothing else in, or making a drink, it is an ingredient like any
        ItemStack herb = ingredients.stream().filter(Seasoning::isHerb).findFirst().orElse(ItemStack.EMPTY);
        List<ItemStack> rest = ingredients.stream().filter(stack -> stack != herb).toList();
        ItemStack called = herb.isEmpty() ? ItemStack.EMPTY : recipe(world, ingredients);
        // in milk the herbs are a cheese's own ingredients: never set one aside to make a different cheese
        ItemStack made = !called.isEmpty() ? called : herb.isEmpty() || rest.isEmpty() || inMilk() ? make(world, ingredients) : make(world, rest);
        if (made.isOf(net.sevenstars.middleearth.features.cooking.cheese.Cheese.CURD)) {
            // a cheese's herbs are part of its recipe, not a seasoning
        } else if (!herb.isEmpty() && !called.isEmpty()) Seasoning.season(made, herb.getItem());
        else if (!herb.isEmpty() && !rest.isEmpty()) {
            // a drink keeps its recipe; the herb just goes into the brew
            if (Seasoning.takes(made, herb.getItem())) Seasoning.season(made, herb.getItem());
            else if (!made.contains(DataComponentTypesME.BREW)) made = make(world, ingredients);
        }
        // a mulled brew keeps the age of the brew it was made from
        BrewContents drink = made.get(DataComponentTypesME.BREW);
        boolean curd = made.isOf(net.sevenstars.middleearth.features.cooking.cheese.Cheese.CURD);
        if (drink != null && liquid != null && !curd) made.set(DataComponentTypesME.BREW, new BrewContents(drink.brew(), liquid.age(), liquid.name(), liquid.artisan(),
            liquid.origin(), java.util.Optional.of(liquid.brew())));
        dish = curd && drink != null ? net.sevenstars.middleearth.features.cooking.cheese.Cheese.stamp(made, world, drink) : BrewContents.stamp(made, world);
        List<ItemStack> grapes = ingredients.stream().filter(net.sevenstars.middleearth.features.cooking.brew.Dorwinion::isGrape).toList();
        // must keeps the region its grapes all share
        String region = grapes.isEmpty() ? null : net.sevenstars.middleearth.features.cooking.brew.GrapeRegions.common(
            grapes.stream().map(g -> g.get(net.sevenstars.middleearth.features.cooking.brew.Dorwinion.GRAPES)).toList());
        if (dish.isOf(BrewItems.BASE_BOTTLE) && region != null) dish.set(net.sevenstars.middleearth.features.cooking.brew.Dorwinion.GRAPES, region);
        servings = water;
        water = 0;
        liquid = null;
        ingredients.clear();
        cooked = 0;
    }

    private ItemStack make(ServerWorld world, List<ItemStack> from) {
        ItemStack made = recipe(world, from);
        return made.isEmpty() ? net.sevenstars.middleearth.features.dishes.NamedStew.stamp(world, stew(from)) : made;
    }

    // the set dish these make, or empty
    private ItemStack recipe(ServerWorld world, List<ItemStack> from) {
        PotRecipeInput input = new PotRecipeInput(List.copyOf(from), liquid == null ? null : liquid.brew(), water);
        Optional<RecipeEntry<CrockpotRecipe>> recipe = world.getRecipeManager().getFirstMatch(CookingRecipes.CROCKPOT, input, world);
        return recipe.map(entry -> entry.value().craft(input, world.getRegistryManager()).copyWithCount(1)).orElse(ItemStack.EMPTY);
    }

    // a plain stew: what went in, and a serving's worth of their food, cut down so it stays below a set dish
    private ItemStack stew(List<ItemStack> from) {
        int total = 0;
        List<Item> in = new ArrayList<>();
        for (ItemStack stack : from) {
            FoodComponent food = stack.get(DataComponentTypes.FOOD);
            total += food == null ? 2 : food.nutrition();
            if (!in.contains(stack.getItem())) in.add(stack.getItem());
        }
        int nutrition = Math.clamp(Math.round(total * 0.75F / Math.max(1, water)) + 1, 1, 6);
        ItemStack stew = new ItemStack(CookingItems.STEW);
        stew.set(DataComponentTypes.FOOD, new FoodComponent(nutrition, nutrition * 1.2F, false));
        stew.set(DataComponentTypesME.STEW_INGREDIENTS, in);
        return stew;
    }

    public Heat heat(boolean heated) {
        if (!heated) return Heat.COLD;
        if (warmth < WARM_UP) return Heat.WARMING;
        return cooking() ? Heat.COOKING : Heat.WARM;
    }

    public float progress() {
        return cooking() ? Math.min(1F, cooked / cookTicks()) : -1F;
    }

    public void write(WriteView view) {
        view.putInt("pot_water", water);
        if (liquid != null) view.put("pot_liquid", BrewContents.CODEC, liquid);
        WriteView.ListAppender<ItemStack> list = view.getListAppender("pot_ingredients", ItemStack.CODEC);
        ingredients.forEach(list::add);
        if (!dish.isEmpty()) view.put("pot_dish", ItemStack.CODEC, dish);
        view.putInt("pot_servings", servings);
        view.putInt("pot_cooked", (int) cooked);
    }

    public void read(ReadView view) {
        water = view.getInt("pot_water", 0);
        liquid = view.read("pot_liquid", BrewContents.CODEC).orElse(null);
        ingredients.clear();
        for (ItemStack stack : view.getTypedListView("pot_ingredients", ItemStack.CODEC)) ingredients.add(stack);
        dish = view.read("pot_dish", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        servings = view.getInt("pot_servings", 0);
        cooked = view.getInt("pot_cooked", 0);
    }
}
