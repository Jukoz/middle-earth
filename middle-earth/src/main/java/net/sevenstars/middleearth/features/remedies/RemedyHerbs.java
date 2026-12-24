package net.sevenstars.middleearth.features.remedies;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.Item;
import net.minecraft.registry.entry.RegistryEntry;
import net.sevenstars.middleearth.block.registration.NatureBlockRegistryME;
import net.sevenstars.middleearth.features.cooking.herb.Herb;
import net.sevenstars.middleearth.features.cooking.herb.HerbItems;
import net.sevenstars.middleearth.features.deepcreatures.DeepCreatures;
import net.sevenstars.middleearth.features.wildlife.EastPlants;
import net.sevenstars.middleearth.statusEffects.StatusEffectRegistryME;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What each herb does in a remedy. The pot-herbs clear the effect they clear in food; yarrow adds to the instant heal,
 * comfrey strengthens Mending Wounds, chamomile also clears Hallucination, meadowsweet eases Weakness and Mining Fatigue, and
 * athelas clears the shadow and poisons and turns a grind into the salve.
 */
public final class RemedyHerbs {
    public record Role(List<RegistryEntry<StatusEffect>> clears, float heal, int mending) {
    }

    private static Map<Item, Role> roles;

    private RemedyHerbs() {
    }

    public static @Nullable Role of(Item item) {
        return roles().get(item);
    }

    public static boolean isAthelas(Item item) {
        return item == NatureBlockRegistryME.ATHELAS.asItem();
    }

    private static synchronized Map<Item, Role> roles() {
        if (roles != null) return roles;
        Map<Item, Role> map = new HashMap<>();
        for (Herb herb : Herb.values()) {
            List<RegistryEntry<StatusEffect>> clears = herb.cure == null ? List.of() : List.of(herb.cure);
            Role role = switch (herb) {
                case YARROW -> new Role(clears, 4, 0);
                case COMFREY -> new Role(clears, 0, 1);
                case CHAMOMILE -> new Role(List.of(StatusEffects.BLINDNESS, StatusEffectRegistryME.HALLUCINATION), 0, 0);
                default -> new Role(clears, 0, 0);
            };
            map.put(HerbItems.FRESH.get(herb), role);
            map.put(HerbItems.DRIED.get(herb), role);
        }
        map.put(NatureBlockRegistryME.ATHELAS.asItem(), new Role(List.of(StatusEffects.POISON, StatusEffects.WITHER, StatusEffects.DARKNESS,
            DeepCreatures.DREAD, StatusEffectRegistryME.ENSHROUDED), 0, 0));
        // meadowsweet eases aches, as it did for fevers and sore joints
        map.put(EastPlants.MEADOWSWEET.asItem(), new Role(List.of(StatusEffects.WEAKNESS, StatusEffects.MINING_FATIGUE), 0, 0));
        roles = map;
        return roles;
    }
}
