package net.sevenstars.middleearth.features.cooking.herb;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.registry.entry.RegistryEntry;
import org.jetbrains.annotations.Nullable;

/**
 * The pot-herbs of Ithilien and the healing herbs. Each one seasons a dish, and the seasoned dish, eaten, clears its bad effect if it has one. All but bay grow as wild plants
 * and garden crops; bay leaves come from the bay laurel tree.
 */
public enum Herb {
    THYME("thyme", StatusEffects.HUNGER, true),
    SAGE("sage", StatusEffects.WEAKNESS, true),
    MARJORAM("marjoram", StatusEffects.MINING_FATIGUE, true),
    PARSLEY("parsley", StatusEffects.NAUSEA, true),
    BAY("bay_leaf", StatusEffects.SLOWNESS, false),
    // the healing herbs: yarrow and comfrey season without curing anything; their worth is in a poultice
    YARROW("yarrow", null, true),
    COMFREY("comfrey", null, true),
    FEVERFEW("feverfew", StatusEffects.POISON, true),
    CHAMOMILE("chamomile", StatusEffects.BLINDNESS, true),
    MINT("mint", StatusEffects.NAUSEA, true);

    public final String id;
    public final @Nullable RegistryEntry<StatusEffect> cure;
    public final boolean grows;

    Herb(String id, @Nullable RegistryEntry<StatusEffect> cure, boolean grows) {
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
