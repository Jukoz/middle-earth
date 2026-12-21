package net.sevenstars.middleearth.features.world.names;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.server.MinecraftServer;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Checks names players give to settlements, fellowships and market stalls. A name must be 3 to 24 letters,
 * spaces, hyphens or apostrophes, and must not hit a blocked pattern from the name_filter data. Before
 * matching, the name is lower-cased, accents and look-alike digits are undone, and allowed words are cut out;
 * "word" patterns only match whole words, "anywhere" patterns also match inside words and across s.p.a.c.e.d letters.
 */
public final class NameFilter {
    public static final int MIN_LENGTH = 3;
    public static final int MAX_LENGTH = 24;

    private static List<Pattern> words = List.of();
    private static List<Pattern> anywhere = List.of();
    private static List<String> allowed = List.of();

    public enum Result { OK, TOO_SHORT, TOO_LONG, BAD_CHARACTERS, NOT_ALLOWED }

    private NameFilter() {}

    public static void register() {
        ServerLifecycleEvents.SERVER_STARTED.register(server -> load(server.getRegistryManager()));
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((server, resources, success) -> load(server.getRegistryManager()));
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            words = List.of();
            anywhere = List.of();
            allowed = List.of();
        });
    }

    public static Result check(MinecraftServer server, String name) {
        String trimmed = name.strip();
        if (trimmed.length() < MIN_LENGTH)
            return Result.TOO_SHORT;
        if (trimmed.length() > MAX_LENGTH)
            return Result.TOO_LONG;
        if (!trimmed.equals(name) || name.contains("  ") || !name.chars().allMatch(c -> Character.isLetter(c) || c == ' ' || c == '-' || c == '\''))
            return Result.BAD_CHARACTERS;
        if (ServerConfigME.NAME_FILTER && blocked(name)) {
            MiddleEarth.LOGGER.logInfoMsg("Name filter refused \"" + name + "\"");
            return Result.NOT_ALLOWED;
        }
        return Result.OK;
    }

    public static boolean blocked(String name) {
        String text = cutAllowed(normalize(name));
        for (String variant : List.of(text, squeeze(text, 1), squeeze(text, 2))) {
            if (anyFind(words, variant) || anyFind(anywhere, variant))
                return true;
            if (anyFind(anywhere, joinSpacedLetters(variant)))
                return true;
        }
        return false;
    }

    static void load(DynamicRegistryManager registries) {
        List<Pattern> w = new ArrayList<>(), a = new ArrayList<>();
        List<String> ok = new ArrayList<>();
        for (NameFilterList list : registries.getOrThrow(WorldRegistries.NAME_FILTER)) {
            for (NameFilterList.Blocked blocked : list.blocked()) {
                try {
                    String regex = blocked.mode() == NameFilterList.Mode.WORD
                            ? "(?<![a-z])(?:" + blocked.pattern() + ")(?![a-z])" : blocked.pattern();
                    (blocked.mode() == NameFilterList.Mode.WORD ? w : a).add(Pattern.compile(regex));
                } catch (PatternSyntaxException e) {
                    MiddleEarth.LOGGER.logError("Name filter pattern \"" + blocked.pattern() + "\" is not a valid regex: " + e.getDescription());
                }
            }
            for (String word : list.allowed())
                ok.add(normalize(word));
        }
        ok.sort(Comparator.comparingInt(String::length).reversed());
        words = List.copyOf(w);
        anywhere = List.copyOf(a);
        allowed = List.copyOf(ok);
    }

    // Lower case, accents dropped, look-alike digits and symbols turned into the letters they stand for
    static String normalize(String name) {
        String plain = Normalizer.normalize(name.toLowerCase(java.util.Locale.ROOT), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        StringBuilder out = new StringBuilder(plain.length());
        for (char c : plain.toCharArray())
            out.append(switch (c) {
                case '0' -> 'o';
                case '1', '!', '|' -> 'i';
                case '3' -> 'e';
                case '4', '@' -> 'a';
                case '5', '$' -> 's';
                case '7' -> 't';
                case '8' -> 'b';
                case '9' -> 'g';
                default -> c;
            });
        return out.toString();
    }

    private static String cutAllowed(String text) {
        for (String word : allowed)
            text = text.replace(word, " ".repeat(word.length()));
        return text;
    }

    // Runs of one letter cut to at most `keep`, so "fuuuck" and "asssss" read as the words they stretch
    private static String squeeze(String text, int keep) {
        StringBuilder out = new StringBuilder(text.length());
        int run = 0;
        for (int i = 0; i < text.length(); i++) {
            run = i > 0 && text.charAt(i) == text.charAt(i - 1) ? run + 1 : 1;
            if (run <= keep)
                out.append(text.charAt(i));
        }
        return out.toString();
    }

    // Joins runs of single letters split by spaces or punctuation ("f u c k", "f.u.c.k") and drops everything else
    private static String joinSpacedLetters(String text) {
        StringBuilder out = new StringBuilder();
        Matcher m = Pattern.compile("(?<![a-z])[a-z](?:[^a-z]+[a-z](?![a-z]))+").matcher(text);
        while (m.find())
            out.append(m.group().replaceAll("[^a-z]", "")).append(' ');
        return out.toString();
    }

    private static boolean anyFind(List<Pattern> patterns, String text) {
        for (Pattern pattern : patterns)
            if (pattern.matcher(text).find())
                return true;
        return false;
    }
}
