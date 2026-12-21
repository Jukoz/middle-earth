package net.sevenstars.middleearth.client.settings;

import java.io.BufferedReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Reads startup settings straight from options.txt, for code that runs before the game options load (the perf mixin
 * plugin, restart-only levers). Touches nothing but the JDK.
 */
public final class OptionsFile {
    private OptionsFile() {
    }

    /** -Dmiddleearth.<property> wins; otherwise options.txt's me_engine_<name>; otherwise on. */
    public static boolean engineSwitch(Path gameDir, String property, String name) {
        String dev = System.getProperty("middleearth." + property);
        if (dev != null) return Boolean.parseBoolean(dev);
        String v = read(gameDir, "me_engine_" + name);
        return v == null || !"false".equals(v);
    }

    /** options.txt's integer under key, or def when missing or unreadable. */
    public static int level(Path gameDir, String key, int def) {
        String v = read(gameDir, key);
        if (v == null) return def;
        try {
            return Integer.parseInt(v);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static String read(Path gameDir, String key) {
        Path file = gameDir.resolve("options.txt");
        if (!Files.isRegularFile(file)) return null;
        String prefix = key + ":";
        try (BufferedReader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.startsWith(prefix)) return line.substring(prefix.length()).trim();
            }
        } catch (Exception ignored) {
        }
        return null;
    }
}
