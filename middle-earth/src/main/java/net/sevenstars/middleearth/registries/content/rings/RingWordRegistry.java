package net.sevenstars.middleearth.registries.content.rings;

import net.minecraft.registry.Registerable;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryEntryLookup;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.structure.Structure;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import net.sevenstars.middleearth.resources.datas.gems.GemAspect;
import net.sevenstars.middleearth.resources.datas.rings.RingTheme;
import net.sevenstars.middleearth.resources.datas.rings.RingWord;
import net.sevenstars.middleearth.resources.datas.rings.RingWordRarity;
import net.sevenstars.middleearth.resources.datas.rings.RingWordSources;
import net.sevenstars.middleearth.features.generation.biomes.BiomeKeyRegistryME;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/** The built-in ring inscription words, the per-theme word tags and which themes allow each word. */
public class RingWordRegistry {
    private static final RegistryKey<Registry<RingWord>> RING_WORD_KEY = DynamicRegistriesME.RING_WORD;

    public static final RegistryKey<RingWord> NOURISHMENT = of("nourishment");
    public static final RegistryKey<RingWord> MORTALITY = of("mortality");
    public static final RegistryKey<RingWord> SPIRIT = of("spirit");
    public static final RegistryKey<RingWord> SIGHT = of("sight");
    public static final RegistryKey<RingWord> COMMAND = of("command");
    public static final RegistryKey<RingWord> COURAGE = of("courage");
    public static final RegistryKey<RingWord> PRESENCE = of("presence");
    public static final RegistryKey<RingWord> MIGHT = of("might");
    public static final RegistryKey<RingWord> WISDOM = of("wisdom");
    public static final RegistryKey<RingWord> LUCK = of("luck");
    public static final RegistryKey<RingWord> FLAME = of("flame");
    public static final RegistryKey<RingWord> WATER = of("water");
    public static final RegistryKey<RingWord> SKY = of("sky");
    public static final RegistryKey<RingWord> SUCCOR = of("succor");
    public static final RegistryKey<RingWord> EARTH = of("earth");
    public static final RegistryKey<RingWord> ENDURANCE = of("endurance");
    public static final RegistryKey<RingWord> SWIFTNESS = of("swiftness");
    public static final RegistryKey<RingWord> KINSHIP = of("kinship");
    public static final RegistryKey<RingWord> PRESERVATION = of("preservation");
    public static final RegistryKey<RingWord> NATURE = of("nature");

    public static final List<RegistryKey<RingWord>> ALL = List.of(NOURISHMENT, MORTALITY, SPIRIT, SIGHT, COMMAND,
            COURAGE, PRESENCE, MIGHT, WISDOM, LUCK, FLAME, WATER, SKY, SUCCOR, EARTH, ENDURANCE, SWIFTNESS, KINSHIP,
            PRESERVATION, NATURE);

    public static final TagKey<RingWord> SINDARIN_WORDS = tag("sindarin");
    public static final TagKey<RingWord> KHUZDUL_WORDS = tag("khuzdul");
    public static final TagKey<RingWord> ADUNAIC_WORDS = tag("adunaic");
    public static final TagKey<RingWord> BLACK_SPEECH_WORDS = tag("black_speech");

    public static final List<TagKey<RingWord>> THEME_TAGS = List.of(SINDARIN_WORDS, KHUZDUL_WORDS, ADUNAIC_WORDS,
            BLACK_SPEECH_WORDS);

    public static final Map<RegistryKey<RingWord>, List<TagKey<RingWord>>> THEMES = Map.ofEntries(
            Map.entry(NOURISHMENT, List.of(SINDARIN_WORDS, KHUZDUL_WORDS, BLACK_SPEECH_WORDS)),
            Map.entry(MORTALITY, List.of(ADUNAIC_WORDS, BLACK_SPEECH_WORDS)),
            Map.entry(SPIRIT, List.of(SINDARIN_WORDS, BLACK_SPEECH_WORDS)),
            Map.entry(SIGHT, THEME_TAGS),
            Map.entry(COMMAND, THEME_TAGS),
            Map.entry(COURAGE, List.of(SINDARIN_WORDS, ADUNAIC_WORDS, KHUZDUL_WORDS)),
            Map.entry(PRESENCE, THEME_TAGS),
            Map.entry(MIGHT, THEME_TAGS),
            Map.entry(WISDOM, THEME_TAGS),
            Map.entry(LUCK, List.of(KHUZDUL_WORDS, BLACK_SPEECH_WORDS)),
            Map.entry(FLAME, List.of(SINDARIN_WORDS, ADUNAIC_WORDS, KHUZDUL_WORDS)),
            Map.entry(WATER, List.of(SINDARIN_WORDS, ADUNAIC_WORDS, BLACK_SPEECH_WORDS)),
            Map.entry(SKY, List.of(SINDARIN_WORDS, ADUNAIC_WORDS)),
            Map.entry(SUCCOR, List.of(SINDARIN_WORDS, ADUNAIC_WORDS, KHUZDUL_WORDS)),
            Map.entry(EARTH, List.of(KHUZDUL_WORDS, BLACK_SPEECH_WORDS)),
            Map.entry(ENDURANCE, THEME_TAGS),
            Map.entry(SWIFTNESS, THEME_TAGS),
            Map.entry(KINSHIP, List.of(KHUZDUL_WORDS, ADUNAIC_WORDS)),
            Map.entry(PRESERVATION, THEME_TAGS),
            Map.entry(NATURE, List.of(SINDARIN_WORDS, BLACK_SPEECH_WORDS)));

    /** Each word's romanised form in Sindarin, Khuzdul, Adûnaic and Black Speech (docs/ring_word_analogues.md). */
    private static final Map<RegistryKey<RingWord>, List<String>> FORMS = Map.ofEntries(
            Map.entry(NOURISHMENT, List.of("math", "a'mâd", "barakh", "throk")),
            Map.entry(MORTALITY, List.of("gurth", "amrâd", "agan", "maturm")),
            Map.entry(SPIRIT, List.of("faer", "murb", "manô", "hûb")),
            Map.entry(SIGHT, List.of("cened", "asakh", "tudâr", "kin")),
            Map.entry(COMMAND, List.of("tûr", "azlâd", "makhal", "durb")),
            Map.entry(COURAGE, List.of("thalas", "aznâg", "bêrûn", "forurm")),
            Map.entry(PRESENCE, List.of("aglar", "fubsu", "aglar", "thukulurm")),
            Map.entry(MIGHT, List.of("tû", "ablâk", "tarag", "bal")),
            Map.entry(WISDOM, List.of("golu", "abhâr", "vidir", "golurm")),
            Map.entry(LUCK, List.of("alvar", "amsâl", "anga", "falt")),
            Map.entry(FLAME, List.of("lach", "hars", "zôr", "ghâsh")),
            Map.entry(WATER, List.of("nen", "shâlak", "azra", "nîn")),
            Map.entry(SKY, List.of("menel", "manl", "minal", "khîl")),
            Map.entry(SUCCOR, List.of("edraith", "ahas", "hizid", "bhok")),
            Map.entry(EARTH, List.of("ceven", "kâmin", "dâira", "ghâmp")),
            Map.entry(ENDURANCE, List.of("bronwe", "akhthâz", "abâr", "bronburm")),
            Map.entry(SWIFTNESS, List.of("lim", "amlâm", "lagâr", "hîs")),
            Map.entry(KINSHIP, List.of("noss", "ashkât", "nôthli", "rank")),
            Map.entry(PRESERVATION, List.of("caw", "ashmâr", "halad", "bharn")),
            Map.entry(NATURE, List.of("galas", "adnâkh", "inzil", "kîb")));

    private static final Map<RegistryKey<RingWord>, Integer> COLORS = Map.ofEntries(
            Map.entry(NOURISHMENT, 0xC9A227), Map.entry(SIGHT, 0x8A6FBF), Map.entry(LUCK, 0x2EAD6B),
            Map.entry(WATER, 0x2E6FB5), Map.entry(ENDURANCE, 0x8B5A2B), Map.entry(SWIFTNESS, 0xD8D8D8),
            Map.entry(NATURE, 0x6B8E23), Map.entry(COURAGE, 0xB22222), Map.entry(MIGHT, 0x5A5A5A),
            Map.entry(FLAME, 0xE25822), Map.entry(SKY, 0x87CEEB), Map.entry(EARTH, 0xA0782C),
            Map.entry(PRESERVATION, 0x2A8C82), Map.entry(PRESENCE, 0x6A3D9A), Map.entry(SUCCOR, 0xD46A8A),
            Map.entry(KINSHIP, 0xD98E04), Map.entry(WISDOM, 0x2F5DA8), Map.entry(MORTALITY, 0x2B2B2B),
            Map.entry(SPIRIT, 0xEDEDED), Map.entry(COMMAND, 0xD4AF37));

    private static final List<RegistryKey<Structure>> LONGBEARDS = List.of(structure("longbeards_hall"),
            structure("longbeards_house"), structure("longbeards_watch_tower"), structure("longbeards_hold"), structure("longbeards_deep"));
    private static final RegistryKey<Structure> SPIDER_BURROW = structure("mirkwood_spider_burrow");

    /**
     * Stand-in places until each word's real source exists (design doc, 19 Nov). Flame waits for the Khazad-dûm Balrog,
     * Command and Kinship for the faction reputation reward, so they drop nowhere yet.
     */
    private static final Map<RegistryKey<RingWord>, RingWordSources> SOURCES = Map.ofEntries(
            Map.entry(SPIRIT, biomes(BiomeKeyRegistryME.BARROW_DOWNS)),
            Map.entry(NATURE, new RingWordSources(List.of(BiomeKeyRegistryME.MIRKWOOD, BiomeKeyRegistryME.MIRKWOOD_EDGE,
                    BiomeKeyRegistryME.DARK_MIRKWOOD, BiomeKeyRegistryME.DARK_MIRKWOOD_EDGE, BiomeKeyRegistryME.LOTHLORIEN,
                    BiomeKeyRegistryME.LOTHLORIEN_GLADE, BiomeKeyRegistryME.LOTHLORIEN_BLOSSOM, BiomeKeyRegistryME.LORIEN_EDGE,
                    BiomeKeyRegistryME.EREGION, BiomeKeyRegistryME.EREGION_FOREST, BiomeKeyRegistryME.EREGION_GLADE),
                    List.of(SPIDER_BURROW), false)),
            Map.entry(MORTALITY, biomes(BiomeKeyRegistryME.BELFALAS, BiomeKeyRegistryME.BELFALAS_BEACH,
                    BiomeKeyRegistryME.BELFALAS_FOREST, BiomeKeyRegistryME.BELFALAS_HILLS)),
            Map.entry(SIGHT, new RingWordSources(List.of(), LONGBEARDS, false)),
            Map.entry(EARTH, new RingWordSources(List.of(BiomeKeyRegistryME.DRUWAITH_IAUR), LONGBEARDS, false)),
            Map.entry(WISDOM, new RingWordSources(List.of(), List.of(structure("limestone_ruin"), structure("limestone_well"),
                    structure("dolomite_ruins"), structure("dolomite_ruin_arch"), structure("dolomite_house_ruin")), false)),
            Map.entry(LUCK, new RingWordSources(List.of(), List.of(structure("brigand_dungeon"), SPIDER_BURROW), false)),
            Map.entry(WATER, biomes(BiomeKeyRegistryME.LINDON, BiomeKeyRegistryME.LINDON_FOREST, BiomeKeyRegistryME.LINDON_MEADOW,
                    BiomeKeyRegistryME.LINDON_HIDDEN_BLOSSOM, BiomeKeyRegistryME.LINDON_SHORES, BiomeKeyRegistryME.LINDON_SHORES_CLIFFS)),
            Map.entry(PRESENCE, biomes(BiomeKeyRegistryME.DOL_GULDUR, BiomeKeyRegistryME.DOL_GULDUR_HILL)),
            Map.entry(FLAME, RingWordSources.EXCLUSIVE),
            Map.entry(COMMAND, RingWordSources.EXCLUSIVE),
            Map.entry(KINSHIP, RingWordSources.EXCLUSIVE));

    public static void bootstrap(Registerable<RingWord> context) {
        RegistryEntryLookup<RingWord> lookup = context.getRegistryLookup(RING_WORD_KEY);
        register(context, lookup, NOURISHMENT, RingWordRarity.COMMON, GemAspect.UTILITY, 1, GemAspect.DWARVES, GemAspect.ELVES);
        register(context, lookup, MORTALITY, RingWordRarity.MYTHIC, GemAspect.DEFENSE, 2, GemAspect.MORGUL);
        register(context, lookup, SPIRIT, RingWordRarity.MYTHIC, GemAspect.UTILITY, 2, GemAspect.ELVES, GemAspect.MORGUL);
        register(context, lookup, SIGHT, RingWordRarity.COMMON, GemAspect.UTILITY, 1, GemAspect.DWARVES);
        register(context, lookup, COMMAND, RingWordRarity.MYTHIC, GemAspect.UTILITY, 2, GemAspect.MEN, GemAspect.MORGUL);
        register(context, lookup, COURAGE, RingWordRarity.UNCOMMON, GemAspect.DEFENSE, 1, GemAspect.MEN, GemAspect.ELVES);
        register(context, lookup, PRESENCE, RingWordRarity.RARE, GemAspect.SPEED, 2, GemAspect.ELVES, GemAspect.MORGUL);
        register(context, lookup, MIGHT, RingWordRarity.UNCOMMON, GemAspect.ATTACK, 1, GemAspect.DWARVES, GemAspect.MORGUL);
        register(context, lookup, WISDOM, RingWordRarity.RARE, GemAspect.UTILITY, 2, GemAspect.ELVES);
        register(context, lookup, LUCK, RingWordRarity.COMMON, GemAspect.UTILITY, 1, GemAspect.DWARVES);
        register(context, lookup, FLAME, RingWordRarity.UNCOMMON, GemAspect.ATTACK, 2, GemAspect.ELVES, GemAspect.MORGUL);
        register(context, lookup, WATER, RingWordRarity.COMMON, GemAspect.ATTACK, 1, GemAspect.MEN, GemAspect.ELVES);
        register(context, lookup, SKY, RingWordRarity.UNCOMMON, GemAspect.SPEED, 2, GemAspect.MEN, GemAspect.ELVES);
        register(context, lookup, SUCCOR, RingWordRarity.RARE, GemAspect.DEFENSE, 2, GemAspect.MEN, GemAspect.ELVES);
        register(context, lookup, EARTH, RingWordRarity.UNCOMMON, GemAspect.UTILITY, 2, GemAspect.DWARVES);
        register(context, lookup, ENDURANCE, RingWordRarity.COMMON, GemAspect.DEFENSE, 2, GemAspect.DWARVES);
        register(context, lookup, SWIFTNESS, RingWordRarity.COMMON, GemAspect.SPEED, 1, GemAspect.ELVES);
        register(context, lookup, KINSHIP, RingWordRarity.RARE, GemAspect.ATTACK, 2, GemAspect.MEN);
        register(context, lookup, PRESERVATION, RingWordRarity.UNCOMMON, GemAspect.DEFENSE, 1, GemAspect.ELVES);
        register(context, lookup, NATURE, RingWordRarity.COMMON, GemAspect.UTILITY, 1, GemAspect.ELVES);
    }

    private static void register(Registerable<RingWord> context, RegistryEntryLookup<RingWord> lookup,
                                 RegistryKey<RingWord> key, RingWordRarity rarity, GemAspect aspect, int minSlots,
                                 GemAspect... races) {
        List<String> forms = FORMS.get(key);
        Map<RegistryKey<RingTheme>, String> byTheme = Map.of(RingThemeRegistry.SINDARIN, forms.get(0), RingThemeRegistry.KHUZDUL,
                forms.get(1), RingThemeRegistry.ADUNAIC, forms.get(2), RingThemeRegistry.BLACK_SPEECH, forms.get(3));
        DynamicRegistriesME.register(context, lookup, key, new RingWord(aspect, List.of(races), minSlots, rarity, byTheme,
                COLORS.get(key), SOURCES.getOrDefault(key, RingWordSources.COMMON_POOL)));
    }

    @SafeVarargs
    private static RingWordSources biomes(RegistryKey<Biome>... biomes) {
        return new RingWordSources(List.of(biomes), List.of(), false);
    }

    private static RegistryKey<Structure> structure(String name) {
        return RegistryKey.of(RegistryKeys.STRUCTURE, MiddleEarth.id(name));
    }

    private static RegistryKey<RingWord> of(String name) {
        return DynamicRegistriesME.of(RING_WORD_KEY, MiddleEarth.id(name));
    }

    private static TagKey<RingWord> tag(String name) {
        return TagKey.of(RING_WORD_KEY, MiddleEarth.id(name));
    }

    public static Optional<RingWord> get(RegistryWrapper.WrapperLookup lookup, RegistryKey<RingWord> key) {
        if (lookup == null || key == null) {
            return Optional.empty();
        }
        return lookup.getOptional(RING_WORD_KEY).flatMap(registry -> registry.getOptional(key)).map(entry -> entry.value());
    }

    public static String translationKey(RegistryKey<RingWord> key) {
        return key.getValue().toTranslationKey("ring_word");
    }
}
