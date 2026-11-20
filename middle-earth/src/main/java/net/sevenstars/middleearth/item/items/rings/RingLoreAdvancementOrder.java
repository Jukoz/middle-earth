package net.sevenstars.middleearth.item.items.rings;

import net.minecraft.advancement.PlacedAdvancement;
import net.minecraft.registry.RegistryKey;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.content.rings.RingLorePageRegistry;
import net.sevenstars.middleearth.registries.content.rings.RingLoreTomeRegistry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Ring Lore advancement tab order: grimoires as registered, then each grimoire's pages in reading order, Restored last. */
public final class RingLoreAdvancementOrder {
    private static final String TAB = "ring_lore/";

    private RingLoreAdvancementOrder() {
    }

    public static Iterable<PlacedAdvancement> children(PlacedAdvancement parent, Iterable<PlacedAdvancement> children) {
        Identifier id = parent.getAdvancementEntry().id();
        if (!id.getNamespace().equals(MiddleEarth.MOD_ID) || !id.getPath().startsWith(TAB)) {
            return children;
        }
        List<PlacedAdvancement> sorted = new ArrayList<>();
        children.forEach(sorted::add);
        sorted.sort(Comparator.<PlacedAdvancement>comparingInt(child -> rank(child.getAdvancementEntry().id()))
                .thenComparing(child -> child.getAdvancementEntry().id().toString()));
        return sorted;
    }

    private static int rank(Identifier id) {
        String[] parts = id.getPath().split("/");
        if (parts.length != 3) {
            return Integer.MAX_VALUE;
        }
        if (parts[2].equals("found")) {
            return indexOf(RingLoreTomeRegistry.ALL, parts[1]);
        }
        if (parts[2].equals("restored")) {
            return Integer.MAX_VALUE;
        }
        return indexOf(RingLorePageRegistry.ALL, parts[2]);
    }

    private static int indexOf(List<? extends RegistryKey<?>> keys, String path) {
        for (int i = 0; i < keys.size(); i++) {
            if (keys.get(i).getValue().getPath().equals(path)) {
                return i;
            }
        }
        return Integer.MAX_VALUE - 1;
    }
}
