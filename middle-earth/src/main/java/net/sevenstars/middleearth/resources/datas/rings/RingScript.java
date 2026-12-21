package net.sevenstars.middleearth.resources.datas.rings;

import com.mojang.serialization.Codec;
import net.minecraft.util.Identifier;
import net.minecraft.util.StringIdentifiable;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Locale;

/**
 * The scripts ring themes are written in, each a bitmap font of private-use glyphs ({@code font/tengwar},
 * {@code font/tengwar_ring}, {@code font/tengwar_eregion}, {@code font/cirth}). {@link #write} turns a romanised word
 * into glyphs, each a letter with an optional mark drawn over it (a tehta, or a long-vowel mark):
 * <ul>
 * <li>Beleriand (Sindarin): vowels are full letters, long vowels take the andaith.</li>
 * <li>Númenórean (Adûnaic): a vowel tehta sits on the consonant before it, else on a carrier.</li>
 * <li>Ring inscription (Black Speech): a vowel tehta sits on the consonant after it, else on a carrier.</li>
 * <li>Angerthas Moria (Khuzdul): one rune per sound, long vowels marked, the glottal stop as a divider.</li>
 * </ul>
 * In both tehta modes long vowels go on the long carrier, r is rómen only before a vowel (óre otherwise), and s takes
 * silme nuquerna when it carries a tehta.
 */
public enum RingScript implements StringIdentifiable {
    BELERIAND("beleriand", "tengwar_eregion"),
    NUMENOREAN("numenorean", "tengwar"),
    RING_INSCRIPTION("ring_inscription", "tengwar_ring"),
    ANGERTHAS_MORIA("angerthas_moria", "cirth");

    public static final Codec<RingScript> CODEC = StringIdentifiable.createCodec(RingScript::values);

    /** One written letter and the mark over it ({@code 0} for none). */
    public record Glyph(char base, char mark) {
    }

    private static final char ORE = '';
    private static final char ROMEN = '';
    private static final char SILME = '';
    private static final char SILME_NUQUERNA = '';
    private static final char SHORT_CARRIER = '';
    private static final char LONG_CARRIER = '';
    private static final char ANDAITH = '';
    private static final Map<Character, Character> TEHTAR = Map.of('a', '', 'e', '', 'i', '',
            'o', '', 'u', '', 'y', '');
    private static final Map<Character, Character> BELERIAND_VOWELS = Map.of('a', '', 'e', '',
            'i', SHORT_CARRIER, 'o', '', 'u', '', 'y', SILME_NUQUERNA);
    private static final Map<String, Character> TENGWAR = Map.ofEntries(
            Map.entry("t", ''), Map.entry("p", ''), Map.entry("k", ''), Map.entry("c", ''),
            Map.entry("d", ''), Map.entry("b", ''), Map.entry("j", ''), Map.entry("g", ''),
            Map.entry("th", ''), Map.entry("f", ''), Map.entry("sh", ''), Map.entry("kh", ''),
            Map.entry("ch", ''), Map.entry("dh", ''), Map.entry("v", ''), Map.entry("bh", ''),
            Map.entry("zh", ''), Map.entry("gh", ''), Map.entry("n", ''), Map.entry("m", ''),
            Map.entry("ng", ''), Map.entry("w", ''), Map.entry("r", ROMEN), Map.entry("l", ''),
            Map.entry("s", SILME), Map.entry("z", ''), Map.entry("h", ''), Map.entry("x", ''));
    private static final List<String> CIRTH_SOUNDS = List.of("p", "b", "f", "v", "m", "t", "d", "th", "dh", "n", "k",
            "g", "kh", "gh", "ng", "s", "z", "sh", "h", "r", "l", "w", "y", "j", "ch", "a", "e", "i", "o", "u");
    private static final char CIRTH_LONG = '';
    private static final char CIRTH_DIVIDER = '';
    private static final List<String> DIGRAPHS = List.of("th", "dh", "kh", "ch", "gh", "sh", "bh", "zh");

    private final String name;
    private final Identifier font;

    RingScript(String name, String font) {
        this.name = name;
        this.font = MiddleEarth.id(font);
    }

    public Identifier font() {
        return font;
    }

    @Override
    public String asString() {
        return name;
    }

    /** A sound in a word: a consonant (or digraph), a vowel (long or short), or a glottal-stop divider. */
    private record Sound(String consonant, char vowel, boolean isLong) {
        boolean isVowel() {
            return consonant == null && vowel != 0;
        }
    }

    public List<Glyph> write(String word) {
        List<Sound> sounds = sounds(word);
        return switch (this) {
            case BELERIAND -> beleriand(sounds);
            case NUMENOREAN -> tehtar(sounds, false);
            case RING_INSCRIPTION -> tehtar(sounds, true);
            case ANGERTHAS_MORIA -> cirth(sounds);
        };
    }

    private static List<Sound> sounds(String word) {
        String text = word.toLowerCase(Locale.ROOT);
        List<Sound> sounds = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            char plain = plainVowel(c);
            if (plain != 0) {
                sounds.add(new Sound(null, plain, plain != c));
                i++;
            } else if (c == '\'') {
                sounds.add(new Sound(null, (char) 0, false));
                i++;
            } else if (Character.isLetter(c)) {
                String two = i + 1 < text.length() ? text.substring(i, i + 2) : "";
                boolean finalNg = two.equals("ng") && i + 2 == text.length();
                if (DIGRAPHS.contains(two) || finalNg) {
                    sounds.add(new Sound(two, (char) 0, false));
                    i += 2;
                } else {
                    sounds.add(new Sound(String.valueOf(c), (char) 0, false));
                    i++;
                }
            } else {
                i++;
            }
        }
        return sounds;
    }

    /** The bare vowel of {@code c} (â → a), or 0 if it is no vowel. */
    private static char plainVowel(char c) {
        String vowels = "aeiouyâêîôûáéíóúäëïöü";
        int at = vowels.indexOf(c);
        return at < 0 ? 0 : "aeiouyaeiouaeiouaeiou".charAt(at);
    }

    private static char tengwa(Sound sound, Sound next) {
        if (sound.consonant().equals("r") && (next == null || !next.isVowel())) {
            return ORE;
        }
        return TENGWAR.getOrDefault(sound.consonant(), '');
    }

    private static List<Glyph> beleriand(List<Sound> sounds) {
        List<Glyph> glyphs = new ArrayList<>();
        for (Sound sound : sounds) {
            if (sound.isVowel()) {
                glyphs.add(new Glyph(BELERIAND_VOWELS.get(sound.vowel()), sound.isLong() ? ANDAITH : 0));
            } else if (sound.consonant() != null) {
                glyphs.add(new Glyph(TENGWAR.getOrDefault(sound.consonant(), ''), (char) 0));
            }
        }
        return glyphs;
    }

    /** Tehta modes: on the consonant before the vowel, or ({@code onNext}) the consonant after it. */
    private static List<Glyph> tehtar(List<Sound> sounds, boolean onNext) {
        List<Glyph> glyphs = new ArrayList<>();
        char pending = 0;
        boolean lastBare = false;
        for (int i = 0; i < sounds.size(); i++) {
            Sound sound = sounds.get(i);
            if (sound.consonant() != null) {
                char base = tengwa(sound, i + 1 < sounds.size() ? sounds.get(i + 1) : null);
                char mark = onNext ? pending : 0;
                glyphs.add(new Glyph(mark != 0 && base == SILME ? SILME_NUQUERNA : base, mark));
                pending = 0;
                lastBare = mark == 0;
            } else if (sound.isVowel()) {
                char tehta = TEHTAR.get(sound.vowel());
                if (sound.isLong()) {
                    if (pending != 0) {
                        glyphs.add(new Glyph(SHORT_CARRIER, pending));
                        pending = 0;
                    }
                    glyphs.add(new Glyph(LONG_CARRIER, tehta));
                    lastBare = false;
                } else if (onNext) {
                    if (pending != 0) {
                        glyphs.add(new Glyph(SHORT_CARRIER, pending));
                    }
                    pending = tehta;
                } else if (lastBare && !glyphs.isEmpty()) {
                    Glyph last = glyphs.removeLast();
                    glyphs.add(new Glyph(last.base() == SILME ? SILME_NUQUERNA : last.base(), tehta));
                    lastBare = false;
                } else {
                    glyphs.add(new Glyph(SHORT_CARRIER, tehta));
                }
            }
        }
        if (pending != 0) {
            glyphs.add(new Glyph(SHORT_CARRIER, pending));
        }
        return glyphs;
    }

    private static List<Glyph> cirth(List<Sound> sounds) {
        List<Glyph> glyphs = new ArrayList<>();
        for (Sound sound : sounds) {
            String key = sound.consonant() != null ? sound.consonant() : sound.vowel() != 0 ? String.valueOf(sound.vowel()) : null;
            if (key == null) {
                glyphs.add(new Glyph(CIRTH_DIVIDER, (char) 0));
                continue;
            }
            if (key.equals("y") && sound.isVowel()) {
                key = "i";
            }
            int at = CIRTH_SOUNDS.indexOf(key.equals("c") || key.equals("x") ? "k" : key.equals("bh") ? "v" : key.equals("zh") ? "z" : key);
            if (at >= 0) {
                glyphs.add(new Glyph((char) ('' + at), sound.isLong() ? CIRTH_LONG : 0));
            }
        }
        return glyphs;
    }
}
