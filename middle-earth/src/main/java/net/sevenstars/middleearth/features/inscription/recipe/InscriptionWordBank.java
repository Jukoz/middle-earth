package net.sevenstars.middleearth.features.inscription.recipe;

import com.google.common.collect.ArrayListMultimap;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.sevenstars.middleearth.datageneration.content.TranslationEntries;
import net.sevenstars.middleearth.item.ResourceItemsME;

public class InscriptionWordBank {
    public static final ArrayListMultimap<Item, String> wordBank = ArrayListMultimap.create();

    public static void addWordsToBank(){
        wordBank.put(null, "resilient");
        wordBank.put(null, "blessing");

        wordBank.put(null, "warded");
        wordBank.put(null, "tidal");
        wordBank.put(null, "traveller");

        wordBank.put(null, "edge");
        wordBank.put(null, "cutter");
        wordBank.put(null, "piercer");
        wordBank.put(null, "core");

        wordBank.put(null, "giant");
        wordBank.put(null, "collector");

        wordBank.put(null, "draw");
        wordBank.put(null, "point");

        // Gems take their words from their gem type (see InscriptionTableScreenHandler#catalystWords); these
        // raw gem entries stay so every word keeps its translation.
        wordBank.put(ResourceItemsME.RAW_RUBY, "fierce");
        wordBank.put(ResourceItemsME.RAW_RUBY, "forceful");
        wordBank.put(ResourceItemsME.RAW_RUBY, "noiseless");
        wordBank.put(ResourceItemsME.RAW_RUBY, "bane");

        wordBank.put(ResourceItemsME.RAW_SAPPHIRE, "pierce");
        wordBank.put(ResourceItemsME.RAW_SAPPHIRE, "flame");
        wordBank.put(ResourceItemsME.RAW_SAPPHIRE, "sturdy");

        // emerald is unaligned like lapis now; beryl carries the utility words
        wordBank.put(ResourceItemsME.RAW_BERYL, "broad");
        wordBank.put(ResourceItemsME.RAW_BERYL, "careful");
        wordBank.put(ResourceItemsME.RAW_BERYL, "long");
        wordBank.put(ResourceItemsME.RAW_BERYL, "gifted");

        wordBank.put(ResourceItemsME.RAW_ADAMANT, "swift");

        TranslationEntries.inscriptionEntries.addAll(wordBank.values());
    }
}
