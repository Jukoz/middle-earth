package net.sevenstars.middleearth.features.inscription;

import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.sevenstars.middleearth.item.ResourceItemsME;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static net.sevenstars.middleearth.features.inscription.InscriptionWord.*;

public class InscriptionWordBank {
    private static final Map<Item, List<InscriptionWord>> GEM_WORDS = Map.of(
            ResourceItemsME.RUBY, List.of(FIERCE, FORCEFUL, NOISELESS, BANE),
            ResourceItemsME.SAPPHIRE, List.of(PIERCE, FLAME, STURDY),
            Items.EMERALD, List.of(BROAD, CAREFUL, LONG, GIFTED),
            ResourceItemsME.ADAMANT, List.of(SWIFT)
    );

    // Offered by every gem, lapis has only these
    private static final List<InscriptionWord> COMMON_WORDS = List.of(
            RESILIENT, BLESSING,
            WARDED, TIDAL, TRAVELLER,
            EDGE, CUTTER, PIERCER, CORE,
            GIANT, COLLECTOR,
            DRAW, POINT, SPIRIT
    );

    public static List<InscriptionWord> wordsFor(Item gem) {
        List<InscriptionWord> words = new ArrayList<>(GEM_WORDS.getOrDefault(gem, List.of()));
        words.addAll(COMMON_WORDS);
        return words;
    }

    public static boolean canSpell(List<InscriptionWord> words) {
        return GEM_WORDS.keySet().stream().anyMatch(gem -> wordsFor(gem).containsAll(words));
    }
}
