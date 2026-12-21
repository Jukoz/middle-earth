package net.sevenstars.middleearth.gui.lapidarytable;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.resource.ResourceManager;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.resources.datas.gems.GemType;
import org.jetbrains.annotations.Nullable;

/**
 * Reads a gem item's 16x16 sprite as ARGB pixels so the faceting board can morph one cut into the next.
 * Follows the item definition's select cases by gem type, and applies the gem palette swap when the
 * tinted texture is not a file of its own.
 */
@Environment(EnvType.CLIENT)
final class LapidaryGemArt {
    private final Map<String, int[]> artCache = new HashMap<>();
    private final Map<int[], int[][]> paletteCache = new IdentityHashMap<>();

    int @Nullable [] art(ItemStack stack) {
        if (stack.isEmpty()) {
            return null;
        }
        Identifier itemId = Registries.ITEM.getId(stack.getItem());
        RegistryKey<GemType> type = stack.get(DataComponentTypesME.GEM_TYPE);
        String key = itemId + "|" + type;
        if (artCache.containsKey(key)) {
            return artCache.get(key);
        }
        int[] pixels = null;
        try {
            JsonObject definition = readJson(itemId.withPath(path -> "items/" + path + ".json"));
            String model = findModel(definition.getAsJsonObject("model"),
                type == null ? null : type.getValue().toString());
            if (model != null) {
                JsonObject modelJson = readJson(Identifier.of(model).withPath(path -> "models/" + path + ".json"));
                String layer = modelJson.getAsJsonObject("textures").get("layer0").getAsString();
                pixels = readSprite(Identifier.of(layer));
            }
        } catch (IOException | RuntimeException e) {
            MiddleEarth.LOGGER.logError("Lapidary Table: could not read the sprite of " + key + ": " + e);
        }
        artCache.put(key, pixels);
        return pixels;
    }

    /** Splits a sprite's colours into {bright sparkle colours, the rest}, sorted by luminance. */
    int[][] palette(int @Nullable [] art) {
        if (art == null) {
            return new int[][] {{0xFFFFFF, 0xE0E0E0}, {0x9A9A9A, 0x6A6A6A}};
        }
        return paletteCache.computeIfAbsent(art, pixels -> {
            List<Integer> colors = new ArrayList<>();
            for (int pixel : pixels) {
                if ((pixel >>> 24) > 16 && !colors.contains(pixel & 0xFFFFFF)) {
                    colors.add(pixel & 0xFFFFFF);
                }
            }
            if (colors.isEmpty()) {
                return new int[][] {{0xFFFFFF}, {0x9A9A9A}};
            }
            colors.sort(Comparator.comparingInt(c -> -((c >> 16 & 0xFF) * 3 + (c >> 8 & 0xFF) * 6 + (c & 0xFF))));
            int light = Math.max(1, colors.size() / 3);
            int[] sparkles = colors.subList(0, light).stream().mapToInt(Integer::intValue).toArray();
            List<Integer> rest = colors.subList(Math.min(light, colors.size() - 1),
                Math.max(Math.min(light, colors.size() - 1) + 1, colors.size() - 1));
            return new int[][] {sparkles, rest.stream().mapToInt(Integer::intValue).toArray()};
        });
    }

    private static ResourceManager resources() {
        return MinecraftClient.getInstance().getResourceManager();
    }

    private static JsonObject readJson(Identifier file) throws IOException {
        try (InputStream in = resources().open(file)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static String findModel(JsonObject node, String when) {
        if (node == null || !node.has("type")) {
            return null;
        }
        String kind = node.get("type").getAsString();
        if (kind.endsWith("model") && node.has("model") && node.get("model").isJsonPrimitive()) {
            return node.get("model").getAsString();
        }
        if (kind.endsWith("select")) {
            for (JsonElement entry : node.getAsJsonArray("cases")) {
                JsonObject option = entry.getAsJsonObject();
                JsonElement cases = option.get("when");
                boolean match = cases.isJsonArray()
                    ? cases.getAsJsonArray().contains(new JsonPrimitive(String.valueOf(when)))
                    : cases.getAsString().equals(when);
                if (match) {
                    return findModel(option.getAsJsonObject("model"), when);
                }
            }
            return node.has("fallback") ? findModel(node.getAsJsonObject("fallback"), when) : null;
        }
        return null;
    }

    /** A sprite named base_palette with no file of its own is the base sprite recoloured key -> palette. */
    private static int[] readSprite(Identifier sprite) throws IOException {
        Identifier file = sprite.withPath(path -> "textures/" + path + ".png");
        if (resources().getResource(file).isPresent()) {
            return readPixels(file);
        }
        String path = sprite.getPath();
        int split = path.lastIndexOf('_');
        if (split < 0) {
            throw new FileNotFoundException(file.toString());
        }
        int[] base = readPixels(sprite.withPath("textures/" + path.substring(0, split) + ".png"));
        int[] key = readRow(Identifier.of(sprite.getNamespace(), "textures/gem_palettes/key.png"));
        int[] palette = readRow(Identifier.of(sprite.getNamespace(),
            "textures/gem_palettes/" + path.substring(split + 1) + ".png"));
        Map<Integer, Integer> swap = new HashMap<>();
        for (int i = 0; i < Math.min(key.length, palette.length); i++) {
            swap.put(key[i] | 0xFF000000, palette[i]);
        }
        for (int i = 0; i < base.length; i++) {
            int alpha = base[i] >>> 24;
            Integer to = alpha == 0 ? null : swap.get(base[i] | 0xFF000000);
            if (to != null) {
                base[i] = (alpha << 24) | (to & 0xFFFFFF);
            }
        }
        return base;
    }

    private static int[] readRow(Identifier file) throws IOException {
        try (InputStream in = resources().open(file); NativeImage image = NativeImage.read(in)) {
            int[] colors = new int[image.getWidth() * image.getHeight()];
            for (int py = 0; py < image.getHeight(); py++) {
                for (int px = 0; px < image.getWidth(); px++) {
                    colors[py * image.getWidth() + px] = image.getColorArgb(px, py);
                }
            }
            return colors;
        }
    }

    /** Samples any square texture down to 16x16. */
    private static int[] readPixels(Identifier file) throws IOException {
        try (InputStream in = resources().open(file); NativeImage image = NativeImage.read(in)) {
            int[] pixels = new int[256];
            int size = image.getWidth();
            for (int py = 0; py < 16; py++) {
                for (int px = 0; px < 16; px++) {
                    pixels[py * 16 + px] = image.getColorArgb(px * size / 16, py * size / 16);
                }
            }
            return pixels;
        }
    }
}
