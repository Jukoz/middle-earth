package net.sevenstars.middleearth.dev;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapConfigs;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Locale;

/**
 * Development only: /meview [label] flies through the lore viewpoints in terrain_views.txt and saves a screenshot at each.
 * Line format: "name mapX mapZ eye yaw pitch" with map pixels of the 3000 px map; eye is blocks above the ground there,
 * or "y<number>" for an absolute height. /meview one <name> [label] takes a single view.
 */
public final class TerrainViews {
    private static final int MIN_WAIT = 80, SETTLED = 40, TIMEOUT = 2400;

    private record View(String name, double x, double z, String eye, float yaw, float pitch) {}

    private static final Deque<View> queue = new ArrayDeque<>();
    private static String label = "base";
    private static View current;
    private static int waited, settled;
    private static boolean hudWas;

    private TerrainViews() {
    }

    public static void register() {
        // the viewpoint tour and /meclouds are tools for building the terrain, not for players
        if (!net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment() && !Boolean.getBoolean("middleearth.devCommands")) return;
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(ClientCommandManager.literal("meview")
                .executes(c -> start(null, "base"))
                .then(ClientCommandManager.argument("label", StringArgumentType.word()).executes(c -> start(null, StringArgumentType.getString(c, "label"))))
                .then(ClientCommandManager.literal("one").then(ClientCommandManager.argument("name", StringArgumentType.word())
                        .executes(c -> start(StringArgumentType.getString(c, "name"), "base"))
                        .then(ClientCommandManager.argument("label", StringArgumentType.word())
                                .executes(c -> start(StringArgumentType.getString(c, "name"), StringArgumentType.getString(c, "label"))))))));
        ClientTickEvents.END_CLIENT_TICK.register(TerrainViews::tick);
        net.sevenstars.middleearth.client.clouds.CloudDebug.register();
    }

    private static int start(String only, String newLabel) {
        MinecraftClient client = MinecraftClient.getInstance();
        queue.clear();
        Path file = client.runDirectory.toPath().resolve("terrain_views.txt");
        try {
            for (String line : Files.readAllLines(file)) {
                String[] p = line.trim().split("\\s+");
                if (p.length < 6 || p[0].startsWith("#")) continue;
                if (only != null && !only.equals(p[0])) continue;
                queue.add(new View(p[0], Double.parseDouble(p[1]), Double.parseDouble(p[2]), p[3], Float.parseFloat(p[4]), Float.parseFloat(p[5])));
            }
        } catch (IOException | NumberFormatException e) {
            client.player.sendMessage(Text.literal("meview: can't read " + file + ": " + e.getMessage()), false);
            return 0;
        }
        label = newLabel;
        hudWas = client.options.hudHidden;
        client.player.networkHandler.sendChatCommand("gamemode spectator");
        client.player.sendMessage(Text.literal("meview: " + queue.size() + " views, label " + label), false);
        next(client);
        return 1;
    }

    private static void next(MinecraftClient client) {
        current = queue.poll();
        waited = 0;
        settled = 0;
        if (current == null) {
            client.options.hudHidden = hudWas;
            return;
        }
        double scale = MiddleEarthMapConfigs.FULL_MAP_SIZE / 3000.0;
        int x = (int) Math.round(current.x * scale), z = (int) Math.round(current.z * scale);
        double y = current.eye.startsWith("y") ? Double.parseDouble(current.eye.substring(1))
                : MiddleEarthChunkGenerator.DIRT_HEIGHT + MiddleEarthHeightMap.getHeight(x, z) + Double.parseDouble(current.eye);
        client.options.hudHidden = true;
        client.player.networkHandler.sendChatCommand(String.format(Locale.ROOT, "tp @s %d %.1f %d %.1f %.1f", x, y, z, current.yaw, current.pitch));
    }

    // waits for the terrain around the view to finish building, then shoots
    private static void tick(MinecraftClient client) {
        if (current == null || client.player == null || client.worldRenderer == null) return;
        waited++;
        settled = client.worldRenderer.isTerrainRenderComplete() ? settled + 1 : 0;
        if (waited < MIN_WAIT || (settled < SETTLED && waited < TIMEOUT)) return;
        String name = "view-" + label + "-" + current.name + (settled < SETTLED ? "-unsettled" : "") + ".png";
        ScreenshotRecorder.saveScreenshot(client.runDirectory, name, client.getFramebuffer(), 1, text -> {});
        next(client);
    }
}
