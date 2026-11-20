package net.sevenstars.middleearth.registries.content.rings;

import net.minecraft.registry.Registerable;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.rings.RingLoreTome;
import net.sevenstars.middleearth.resources.datas.rings.RingTheme;

import java.util.List;
import java.util.Optional;

/**
 * The built-in Ring Lore Tomes: Craft of the Mírdain by Celebrimbor (Sindarin and Khuzdul), and Forbidden Arts and
 * Knowledge by Annatar (Adûnaic and Black Speech).
 */
public class RingLoreTomeRegistry {
    private static final RegistryKey<Registry<RingLoreTome>> KEY = DynamicRegistriesME.RING_LORE_TOME;

    public static final RegistryKey<RingLoreTome> CRAFT_OF_THE_MIRDAIN = of("craft_of_the_mirdain");
    public static final RegistryKey<RingLoreTome> FORBIDDEN_ARTS_AND_KNOWLEDGE = of("forbidden_arts_and_knowledge");

    public static final List<RegistryKey<RingLoreTome>> ALL = List.of(CRAFT_OF_THE_MIRDAIN, FORBIDDEN_ARTS_AND_KNOWLEDGE);
    /** Textures the item model knows; a datapack tome using another texture also needs its own item model case. */
    public static final List<String> TEXTURES = List.of("craft_of_the_mirdain", "forbidden_arts_and_knowledge");

    public static void bootstrap(Registerable<RingLoreTome> context) {
        RegistryEntryLookup<RingLoreTome> lookup = context.getRegistryLookup(KEY);
        register(context, lookup, CRAFT_OF_THE_MIRDAIN, "craft_of_the_mirdain", RingThemeRegistry.SINDARIN, RingThemeRegistry.KHUZDUL);
        register(context, lookup, FORBIDDEN_ARTS_AND_KNOWLEDGE, "forbidden_arts_and_knowledge", RingThemeRegistry.ADUNAIC,
                RingThemeRegistry.BLACK_SPEECH);
    }

    private static void register(Registerable<RingLoreTome> context, RegistryEntryLookup<RingLoreTome> lookup,
                                 RegistryKey<RingLoreTome> key, String texture, RegistryKey<RingTheme>... themes) {
        String translation = translationKey(key);
        DynamicRegistriesME.register(context, lookup, key, new RingLoreTome(Text.translatable(translation),
                Text.translatable(translation + ".author"), texture, List.of(themes)));
    }

    private static RegistryKey<RingLoreTome> of(String name) {
        return DynamicRegistriesME.of(KEY, MiddleEarth.id(name));
    }

    public static Optional<RingLoreTome> get(RegistryWrapper.WrapperLookup lookup, RegistryKey<RingLoreTome> key) {
        if (lookup == null || key == null) {
            return Optional.empty();
        }
        return lookup.getOptional(KEY).flatMap(registry -> registry.getOptional(key)).map(RegistryEntry::value);
    }

    public static String translationKey(RegistryKey<RingLoreTome> key) {
        return key.getValue().toTranslationKey("ring_lore_tome");
    }
}
