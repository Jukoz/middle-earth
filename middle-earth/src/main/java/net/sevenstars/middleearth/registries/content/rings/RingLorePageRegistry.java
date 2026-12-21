package net.sevenstars.middleearth.registries.content.rings;

import net.minecraft.registry.Registerable;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.rings.RingLorePage;
import net.sevenstars.middleearth.resources.datas.rings.RingLoreTome;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** The built-in lost pages of Craft of the Mírdain and Forbidden Arts and Knowledge. */
public class RingLorePageRegistry {
    private static final RegistryKey<Registry<RingLorePage>> KEY = DynamicRegistriesME.RING_LORE_PAGE;

    public static final RegistryKey<RingLorePage> METALS_REFINED = of("of_metals_refined");
    public static final RegistryKey<RingLorePage> SHAPING_SONG = of("the_shaping_song");
    public static final RegistryKey<RingLorePage> SINDARIN_MODE = of("the_sindarin_mode");
    public static final RegistryKey<RingLorePage> RUNES_OF_NARVI = of("the_runes_of_narvi");
    public static final RegistryKey<RingLorePage> STONES_SET_IN_RINGS = of("of_stones_set_in_rings");
    public static final RegistryKey<RingLorePage> FATE_OF_THE_THREE = of("fate_of_the_three");
    public static final RegistryKey<RingLorePage> FATE_OF_THE_SEVEN = of("fate_of_the_seven");

    public static final RegistryKey<RingLorePage> FEA_BOUND = of("of_fea_bound");
    public static final RegistryKey<RingLorePage> ADUNAIC_MODE = of("the_adunaic_mode");
    public static final RegistryKey<RingLorePage> BLACK_TONGUE = of("the_black_tongue");
    public static final RegistryKey<RingLorePage> PURGING_THE_DROSS = of("of_purging_the_dross");
    public static final RegistryKey<RingLorePage> FLAWS_AND_FETTERS = of("of_flaws_and_fetters");
    public static final RegistryKey<RingLorePage> FATE_OF_THE_NINE = of("fate_of_the_nine");
    public static final RegistryKey<RingLorePage> THE_ONE = of("the_one");

    public static final List<RegistryKey<RingLorePage>> ALL = List.of(METALS_REFINED, SHAPING_SONG, SINDARIN_MODE,
            RUNES_OF_NARVI, STONES_SET_IN_RINGS, FATE_OF_THE_THREE, FATE_OF_THE_SEVEN, FEA_BOUND, ADUNAIC_MODE, BLACK_TONGUE,
            PURGING_THE_DROSS, FLAWS_AND_FETTERS, FATE_OF_THE_NINE, THE_ONE);

    private static final RegistryKey<RingLoreTome> MIRDAIN = RingLoreTomeRegistry.CRAFT_OF_THE_MIRDAIN;
    private static final RegistryKey<RingLoreTome> ANNATAR = RingLoreTomeRegistry.FORBIDDEN_ARTS_AND_KNOWLEDGE;

    public static void bootstrap(Registerable<RingLorePage> context) {
        RegistryEntryLookup<RingLorePage> lookup = context.getRegistryLookup(KEY);
        register(context, lookup, METALS_REFINED, MIRDAIN, 1, "refining", "normal", "silver");
        register(context, lookup, SHAPING_SONG, MIRDAIN, 2, "shaping", "normal", "ultramarine");
        register(context, lookup, SINDARIN_MODE, MIRDAIN, 3, "theme/sindarin", "normal", "teal");
        register(context, lookup, RUNES_OF_NARVI, MIRDAIN, 4, "theme/khuzdul", "tattered", "oak_gall");
        register(context, lookup, STONES_SET_IN_RINGS, MIRDAIN, 5, "gem_adornment", "normal", "oak_gall");
        register(context, lookup, FATE_OF_THE_THREE, MIRDAIN, 6, null, "tattered", "silver");
        register(context, lookup, FATE_OF_THE_SEVEN, MIRDAIN, 7, null, "tattered", "teal");
        register(context, lookup, FEA_BOUND, ANNATAR, 1, "inscription", "normal", "blood");
        register(context, lookup, ADUNAIC_MODE, ANNATAR, 2, "theme/adunaic", "normal", "tyrian");
        register(context, lookup, BLACK_TONGUE, ANNATAR, 3, "theme/black_speech", "normal", "iron_gall");
        register(context, lookup, PURGING_THE_DROSS, ANNATAR, 4, "catalysts", "tattered", "iron_gall");
        register(context, lookup, FLAWS_AND_FETTERS, ANNATAR, 5, "curses", "tattered", "blood");
        register(context, lookup, FATE_OF_THE_NINE, ANNATAR, 6, null, "burnt", "tyrian");
        register(context, lookup, THE_ONE, ANNATAR, 7, null, "burnt", "blood");
    }

    private static void register(Registerable<RingLorePage> context, RegistryEntryLookup<RingLorePage> lookup,
                                 RegistryKey<RingLorePage> key, RegistryKey<RingLoreTome> tome, int order, String unlocks,
                                 String sheet, String ink) {
        DynamicRegistriesME.register(context, lookup, key, new RingLorePage(tome, order, Optional.ofNullable(unlocks), sheet, ink));
    }

    private static RegistryKey<RingLorePage> of(String name) {
        return DynamicRegistriesME.of(KEY, MiddleEarth.id(name));
    }

    /** Every page of a tome, in reading order; empty without registries. */
    public static List<RegistryEntry.Reference<RingLorePage>> pagesOf(RegistryWrapper.WrapperLookup lookup, RegistryKey<RingLoreTome> tome) {
        if (lookup == null) {
            return List.of();
        }
        return lookup.getOptional(KEY).map(registry -> registry.streamEntries()
                .filter(entry -> entry.value().tome().equals(tome))
                .sorted(Comparator.comparingInt(entry -> entry.value().order()))
                .toList()).orElse(List.of());
    }

    public static Optional<RingLorePage> get(RegistryWrapper.WrapperLookup lookup, RegistryKey<RingLorePage> key) {
        if (lookup == null || key == null) {
            return Optional.empty();
        }
        return lookup.getOptional(KEY).flatMap(registry -> registry.getOptional(key)).map(RegistryEntry::value);
    }

    public static String translationKey(RegistryKey<RingLorePage> key) {
        return key.getValue().toTranslationKey("ring_lore_page");
    }
}
