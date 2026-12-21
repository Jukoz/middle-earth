package net.sevenstars.middleearth.features.cooking.herb;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.registry.entry.RegistryEntry;
import org.jetbrains.annotations.Nullable;

/**
 * The pot-herbs of Ithilien. Each one seasons a dish, and the seasoned dish, eaten, clears one bad effect. All but bay grow as wild plants
 * and garden crops; bay leaves come from the bay laurel tree.
 */
public enum Herb {
    THYME("thyme", StatusEffects.HUNGER, true),
    SAGE("sage", StatusEffects.WEAKNESS, true),
    MARJORAM("marjoram", StatusEffects.MINING_FATIGUE, true),
    PARSLEY("parsley", StatusEffects.NAUSEA, true),
    BAY("bay_leaf", StatusEffects.SLOWNESS, false);

    public final String id;
    public final RegistryEntry<StatusEffect> cure;
    public final boolean grows;

    Herb(String id, RegistryEntry<StatusEffect> cure, boolean grows) {
        this.id = id;
        this.cure = cure;
        this.grows = grows;
    }

    public static @Nullable Herb of(Item item) {
        for (Herb herb : values()) {
            if (HerbItems.FRESH.get(herb) == item || HerbItems.DRIED.get(herb) == item) return herb;
        }
        return null;
    }
}
