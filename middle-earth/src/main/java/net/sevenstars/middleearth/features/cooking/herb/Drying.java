package net.sevenstars.middleearth.features.cooking.herb;

import net.minecraft.item.Item;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * What the drying rack can dry: each fresh item, what it dries into, and what it dries into when most of its drying
 * was done in fire smoke (the same item for herbs; Smoked Malt for sprouted barley). {@code look} names the hung
 * bunch's models: stages 0-2 while drying, 3 dried, 4 smoke-dried when that differs.
 */
public record Drying(String look, Item dried, Item smoked) {
    private static final Map<Item, Drying> FRESH = new HashMap<>();
    private static final Map<Item, String[]> LOOKS = new HashMap<>();

    public static void add(Item fresh, String look, Item dried, Item smoked) {
        FRESH.put(fresh, new Drying(look, dried, smoked));
        LOOKS.put(fresh, new String[]{look, null});
        LOOKS.put(dried, new String[]{look, "3"});
        if (smoked != dried) LOOKS.put(smoked, new String[]{look, "4"});
    }

    /** Every fresh item the rack dries, for the REI page. */
    public static Map<Item, Drying> all() {
        return java.util.Collections.unmodifiableMap(FRESH);
    }

    public static @Nullable Drying of(Item fresh) {
        return FRESH.get(fresh);
    }

    public static boolean isDried(Item item) {
        return LOOKS.containsKey(item) && !FRESH.containsKey(item);
    }

    /** The bunch model name for anything hung on a rack, fresh or dried; null if it never hangs there. */
    public static @Nullable String look(Item item) {
        String[] look = LOOKS.get(item);
        return look == null ? null : look[0];
    }

    /** The fixed model stage of a dried item, or null for a fresh one (its stage is how far it has dried). */
    public static @Nullable String driedStage(Item item) {
        String[] look = LOOKS.get(item);
        return look == null ? null : look[1];
    }
}
