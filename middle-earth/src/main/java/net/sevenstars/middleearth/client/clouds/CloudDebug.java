package net.sevenstars.middleearth.client.clouds;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Test levers for tuning the clouds one type at a time: /meclouds solo draws a single type, /meclouds weather forces
 * the weather the clouds see where you stand, /meclouds height prints the layer heights overhead.
 */
public final class CloudDebug {
    public static final List<String> TYPES = List.of("all", "cumulus", "stratus", "middeck", "cirrus", "storm", "caps", "belts", "mist");
    public static final List<String> WEATHERS = List.of("auto", "clear", "fair", "cloudy", "overcast", "rain", "storm");

    // parts switched off for timing them one at a time; "steps" halves the march's step count, "vanilla" hands the sky back to vanilla's clouds as the cost to beat
    public static final List<String> PARTS = List.of("none", "shadows", "moon", "mountains", "cirrus", "steps", "vanilla", "speedups");
    public static int offMask;
    /** C: march a quarter of the pixels each frame, the history filling in the rest */
    public static boolean quarter;
    public static int solo;
    public static int weather;
    // the last heights the renderer worked out at the camera, for /meclouds height
    public static float floorY, base, top, rain, thunder, coverage;

    private CloudDebug() {
    }

    public static void register() {
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(ClientCommandManager.literal("meclouds")
                .then(ClientCommandManager.literal("solo").then(ClientCommandManager.argument("type", StringArgumentType.word())
                        .suggests((c, b) -> CommandSource.suggestMatching(TYPES, b))
                        .executes(c -> {
                            int i = TYPES.indexOf(StringArgumentType.getString(c, "type"));
                            if (i < 0) { c.getSource().sendError(Text.literal("Types: " + String.join(", ", TYPES))); return 0; }
                            solo = i;
                            c.getSource().sendFeedback(Text.literal("Clouds: " + (i == 0 ? "all types" : "only " + TYPES.get(i))));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("weather").then(ClientCommandManager.argument("kind", StringArgumentType.word())
                        .suggests((c, b) -> CommandSource.suggestMatching(WEATHERS, b))
                        .executes(c -> {
                            int i = WEATHERS.indexOf(StringArgumentType.getString(c, "kind"));
                            if (i < 0) { c.getSource().sendError(Text.literal("Weather: " + String.join(", ", WEATHERS))); return 0; }
                            weather = i;
                            c.getSource().sendFeedback(Text.literal("Cloud weather: " + WEATHERS.get(i)));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("off").then(ClientCommandManager.argument("part", StringArgumentType.word())
                        .suggests((c, b) -> CommandSource.suggestMatching(PARTS, b))
                        .executes(c -> {
                            int i = PARTS.indexOf(StringArgumentType.getString(c, "part"));
                            if (i < 0) { c.getSource().sendError(Text.literal("Parts: " + String.join(", ", PARTS))); return 0; }
                            offMask = i == 0 ? 0 : offMask ^ (1 << (i - 1));
                            StringBuilder off = new StringBuilder();
                            for (int k = 1; k < PARTS.size(); k++) if ((offMask & (1 << (k - 1))) != 0) off.append(off.isEmpty() ? "" : ", ").append(PARTS.get(k));
                            c.getSource().sendFeedback(Text.literal("Cloud parts off: " + (off.isEmpty() ? "none" : off)));
                            return 1;
                        })))
                .then(ClientCommandManager.literal("quarter").executes(c -> {
                    quarter = !quarter;
                    c.getSource().sendFeedback(Text.literal("Clouds: " + (quarter ? "a quarter of the pixels marched each frame" : "every pixel marched each frame")));
                    return 1;
                }))
                .then(ClientCommandManager.literal("height").executes(c -> {
                    c.getSource().sendFeedback(Text.literal(String.format(
                            "Valley floor y %.0f | main layer base y %.0f, top y %.0f | mid deck y 560-615 | cirrus y 1150-1550 | rain %.2f thunder %.2f cover %.2f",
                            floorY, base, top, rain, thunder, coverage)));
                    return 1;
                }))));
    }

    // forced weather as rain, thunder, fair mood, cover nudge
    public static float[] forced() {
        return switch (weather) {
            case 1 -> new float[]{0, 0, 0, -0.35f};
            case 2 -> new float[]{0, 0, 0.35f, 0};
            case 3 -> new float[]{0, 0, 0.8f, 0.1f};
            case 4 -> new float[]{0, 0, 1, 0.35f};
            case 5 -> new float[]{1, 0, 1, 0.2f};
            case 6 -> new float[]{1, 1, 1, 0.2f};
            default -> null;
        };
    }
}
