package net.sevenstars.middleearth.features.cooking.hearth;

import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CampfireCookingRecipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.storage.ReadView;
import net.minecraft.storage.WriteView;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * An iron grille laid over a coal forge's coals, with four spots of food each cooking on its own clock by the
 * campfire recipes. The fire warms up for a few seconds before anything cooks; finished food stays on as Warm while
 * the fire burns and never burns. Only the stacks are synced; the clocks are read server-side by the hover HUD.
 */
public final class HearthGrille {
    public static final int SPOTS = 4;
    public static final int WARM_UP = 100;
    // block pixels, a forge facing north; the layout is symmetric so it needs no turning
    private static final double[][] PLACES = {{5, 5}, {11, 5}, {5, 11}, {11, 11}};
    private static final float[] YAWS = {20, -35, 50, -10};
    public static final double TOP = 9; // the bars' upper face, in pixels

    public enum Heat { COLD, WARMING, COOKING, WARM }

    private final DefaultedList<ItemStack> food = DefaultedList.ofSize(SPOTS, ItemStack.EMPTY);
    private final float[] cooked = new float[SPOTS];
    // the recipe's time; 0 once done
    private final int[] needed = new int[SPOTS];
    private int warmth;

    public ItemStack get(int spot) {
        return food.get(spot);
    }

    public DefaultedList<ItemStack> food() {
        return food;
    }

    public boolean isEmpty() {
        return food.stream().allMatch(ItemStack::isEmpty);
    }

    public boolean hasFree() {
        return food.stream().anyMatch(ItemStack::isEmpty);
    }

    public static Vec3d place(int spot) {
        return new Vec3d(PLACES[spot][0] / 16, (TOP + 0.3) / 16, PLACES[spot][1] / 16);
    }

    public static float yaw(int spot) {
        return YAWS[spot];
    }

    /** The free (or, when {@code taken}, filled) spot nearest a point given in block units, or -1. */
    public int nearest(Vec3d local, boolean taken) {
        int best = -1;
        double bestDist = Double.MAX_VALUE;
        for (int i = 0; i < SPOTS; i++) {
            if (food.get(i).isEmpty() == taken) continue;
            double dx = PLACES[i][0] / 16 - local.x, dz = PLACES[i][1] / 16 - local.z;
            double d = dx * dx + dz * dz;
            if (d < bestDist) {
                bestDist = d;
                best = i;
            }
        }
        return best;
    }

    public static Optional<RecipeEntry<CampfireCookingRecipe>> recipe(ServerWorld world, ItemStack stack) {
        return world.getRecipeManager().getFirstMatch(RecipeType.CAMPFIRE_COOKING, new SingleStackRecipeInput(stack), world);
    }

    /** Lays one of {@code stack} on {@code spot}; false when the spot is taken or nothing cooks it. */
    public boolean put(ServerWorld world, int spot, ItemStack stack) {
        if (spot < 0 || !food.get(spot).isEmpty()) return false;
        Optional<RecipeEntry<CampfireCookingRecipe>> recipe = recipe(world, stack);
        if (recipe.isEmpty()) return false;
        food.set(spot, stack.split(1));
        cooked[spot] = 0;
        needed[spot] = Math.max(1, recipe.get().value().getCookingTime());
        return true;
    }

    /** Takes the food off a spot: still raw if it was cooking. */
    public ItemStack take(int spot) {
        ItemStack out = food.get(spot);
        food.set(spot, ItemStack.EMPTY);
        cooked[spot] = 0;
        needed[spot] = 0;
        return out;
    }

    /** One tick; true when a stack changed (something finished cooking). */
    public boolean tick(ServerWorld world, boolean burning, boolean blown) {
        if (!burning) {
            warmth = 0;
            return false;
        }
        if (warmth < WARM_UP) {
            warmth++;
            return false;
        }
        boolean changed = false;
        float step = blown ? 1.5F : 1F;
        for (int i = 0; i < SPOTS; i++) {
            if (food.get(i).isEmpty() || needed[i] == 0) continue;
            cooked[i] += step;
            if (cooked[i] < needed[i]) continue;
            ItemStack raw = food.get(i);
            ItemStack done = recipe(world, raw).map(entry -> entry.value().craft(new SingleStackRecipeInput(raw), world.getRegistryManager())).orElse(raw);
            food.set(i, done.isEmpty() ? raw : done);
            needed[i] = 0;
            cooked[i] = 0;
            changed = true;
        }
        return changed;
    }

    public Heat heat(boolean burning) {
        if (!burning) return Heat.COLD;
        if (warmth < WARM_UP) return Heat.WARMING;
        for (int i = 0; i < SPOTS; i++) if (!food.get(i).isEmpty() && needed[i] > 0) return Heat.COOKING;
        return Heat.WARM;
    }

    /** The share of cooking done across what is still cooking, or -1 with nothing cooking. */
    public float progress() {
        float sum = 0;
        int n = 0;
        for (int i = 0; i < SPOTS; i++) {
            if (food.get(i).isEmpty() || needed[i] == 0) continue;
            sum += Math.min(1F, cooked[i] / needed[i]);
            n++;
        }
        return n == 0 ? -1F : sum / n;
    }

    public void write(WriteView view) {
        WriteView.ListAppender<ItemStack> list = view.getListAppender("grille_food", ItemStack.OPTIONAL_CODEC);
        food.forEach(list::add);
        view.putIntArray("grille_needed", needed.clone());
        int[] done = new int[SPOTS];
        for (int i = 0; i < SPOTS; i++) done[i] = (int) cooked[i];
        view.putIntArray("grille_cooked", done);
    }

    public static @Nullable HearthGrille read(ReadView view) {
        if (!view.getBoolean("grille", false)) return null;
        HearthGrille grille = new HearthGrille();
        int i = 0;
        for (ItemStack stack : view.getTypedListView("grille_food", ItemStack.OPTIONAL_CODEC)) {
            if (i >= SPOTS) break;
            grille.food.set(i++, stack);
        }
        int[] needed = view.getOptionalIntArray("grille_needed").orElse(new int[0]);
        int[] cooked = view.getOptionalIntArray("grille_cooked").orElse(new int[0]);
        for (int j = 0; j < SPOTS; j++) {
            grille.needed[j] = j < needed.length ? needed[j] : 0;
            grille.cooked[j] = j < cooked.length ? cooked[j] : 0;
        }
        return grille;
    }
}
