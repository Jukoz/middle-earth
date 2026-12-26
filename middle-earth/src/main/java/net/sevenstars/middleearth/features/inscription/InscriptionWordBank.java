package net.sevenstars.middleearth.features.inscription;

import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.sevenstars.middleearth.item.ResourceItemsME;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class InscriptionWordBank {
    private static final Map<Item, List<String>> GEM_WORDS = Map.of(
            ResourceItemsME.RUBY, List.of("fierce", "forceful", "noiseless", "bane"),
            ResourceItemsME.SAPPHIRE, List.of("pierce", "flame", "sturdy"),
            Items.EMERALD, List.of("broad", "careful", "long", "gifted"),
            ResourceItemsME.ADAMANT, List.of("swift")
    );

    // Offered by every gem, lapis has only these
    private static final List<String> COMMON_WORDS = List.of(
            "resilient", "blessing",
            "warded", "tidal", "traveller",
            "edge", "cutter", "piercer", "core",
            "giant", "collector",
            "draw", "point", "spirit"
    );

    public static List<String> wordsFor(Item gem) {
        List<String> words = new ArrayList<>(GEM_WORDS.getOrDefault(gem, List.of()));
        words.addAll(COMMON_WORDS);
        return words;
    }

    public static boolean canSpell(List<String> words) {
        return GEM_WORDS.keySet().stream().anyMatch(gem -> wordsFor(gem).containsAll(words));
    }

    public static List<String> allWords() {
        List<String> words = new ArrayList<>(COMMON_WORDS);
        GEM_WORDS.values().forEach(words::addAll);
        return words;
    }
}
