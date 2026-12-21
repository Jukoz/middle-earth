package net.sevenstars.middleearth.features.carving;

import net.sevenstars.middleearth.resources.datas.rings.RingScript;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The mode of Erebor, the Dwarves' Cirth for Mannish speech (Appendix E): s and h swap back from Moria (s is the
 * angle certh, h the forked one), z, j and zh take their own runes, x is ks, and ps and ts have runes of their own.
 * Long vowels (accented or doubled) take a bar below. Glyphs are font {@code cirth_erebor}, from U+E200 in sound order.
 */
public final class AngerthasErebor {
    private static final List<String> SOUNDS = List.of("p", "b", "f", "v", "hw", "m", "mb", "t", "d", "th", "dh", "r", "ch", "j",
        "sh", "zh", "ks", "k", "g", "kh", "gh", "n", "kw", "gw", "l", "nd", "s", "ng", "i", "y", "u", "z", "w", "e", "a", "o", "h",
        "ps", "ts");
    private static final char FIRST = '\ue200';
    public static final char LONG = (char) (FIRST + 39);
    public static final char DOT = (char) (FIRST + 40);
    private static final List<String> DIGRAPHS = List.of("th", "dh", "ch", "sh", "zh", "kh", "gh", "ng", "nd", "ps", "ts", "hw",
        "wh", "ph", "ck", "qu");

    private AngerthasErebor() {
    }

    public static List<RingScript.Glyph> write(String word) {
        String text = word.toLowerCase(Locale.ROOT);
        List<RingScript.Glyph> glyphs = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            char next = i + 1 < text.length() ? text.charAt(i + 1) : 0;
            char vowel = c == 'y' && plainVowel(next) == 0 ? 'i' : plainVowel(c);
            if (vowel != 0) {
                boolean doubled = next == c;
                glyphs.add(new RingScript.Glyph(rune(String.valueOf(vowel)), vowel != c && c != 'y' || doubled ? LONG : 0));
                i += doubled ? 2 : 1;
                continue;
            }
            if (!Character.isLetter(c)) {
                i++;
                continue;
            }
            String two = next == 0 ? "" : "" + c + next;
            String sound;
            if (DIGRAPHS.contains(two)) {
                sound = switch (two) {
                    case "wh" -> "hw";
                    case "ph" -> "f";
                    case "ck" -> "k";
                    case "qu" -> "kw";
                    default -> two;
                };
                i += 2;
            } else {
                sound = switch (c) {
                    case 'c' -> "eiy".indexOf(next) >= 0 && next != 0 ? "s" : "k";
                    case 'x' -> "ks";
                    case 'q' -> "k";
                    default -> String.valueOf(c);
                };
                i++;
            }
            if (SOUNDS.contains(sound)) glyphs.add(new RingScript.Glyph(rune(sound), (char) 0));
        }
        return glyphs;
    }

    private static char rune(String sound) {
        return (char) (FIRST + SOUNDS.indexOf(sound));
    }

    /** The bare vowel of {@code c} (â → a), or 0 if it is none; y is decided by the caller. */
    private static char plainVowel(char c) {
        int at = "aeiouâêîôûáéíóúäëïöü".indexOf(c);
        return at < 0 ? 0 : "aeiouaeiouaeiouaeiou".charAt(at);
    }
}
