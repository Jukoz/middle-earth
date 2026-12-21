package net.sevenstars.middleearth.client.appearance;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * Heights for the customisation screen in feet and inches or centimetres. A body at scale 1 stands 1.8 m, so the
 * shown height is always the size the character really has in game. The unit choice is kept on this computer in
 * config/middle-earth/appearance.properties; without one, English (US) shows feet and inches, others centimetres.
 */
@Environment(EnvType.CLIENT)
public final class HeightUnits {
    private static final float METRES_AT_SCALE_ONE = 1.8F;
    private static final String KEY = "heightUnits";
    private static Boolean metric;

    private HeightUnits() {
    }

    public static boolean metric() {
        if (metric == null) {
            String saved = load().getProperty(KEY);
            metric = saved != null ? "metric".equalsIgnoreCase(saved.trim())
                : !"en_us".equals(MinecraftClient.getInstance().getLanguageManager().getLanguage());
        }
        return metric;
    }

    public static void toggle() {
        metric = !metric();
        Properties properties = load();
        properties.setProperty(KEY, metric ? "metric" : "imperial");
        try {
            Files.createDirectories(path().getParent());
            try (Writer out = Files.newBufferedWriter(path(), StandardCharsets.UTF_8)) {
                properties.store(out, "Middle-earth appearance screen: heightUnits is metric or imperial");
            }
        } catch (Exception ignored) {
        }
    }

    public static String format(float scale) {
        float metres = scale * METRES_AT_SCALE_ONE;
        if (metric()) {
            return Math.round(metres * 100) + " cm";
        }
        int inches = Math.round(metres / 0.0254F);
        return String.format(Locale.ROOT, "%d'%d\"", inches / 12, inches % 12);
    }

    private static Properties load() {
        Properties properties = new Properties();
        if (Files.isRegularFile(path())) {
            try (Reader in = Files.newBufferedReader(path(), StandardCharsets.UTF_8)) {
                properties.load(in);
            } catch (Exception ignored) {
            }
        }
        return properties;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("middle-earth").resolve("appearance.properties");
    }
}
