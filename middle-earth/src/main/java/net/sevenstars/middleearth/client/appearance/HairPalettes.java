package net.sevenstars.middleearth.client.appearance;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.appearance.AppearanceOptions;
import org.jetbrains.annotations.Nullable;

import java.io.InputStream;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Reads the hair textures so the customisation screen needs no list of its own: which palette colours are the
 * adornments (the ones that differ between palettes of the same hair colour), whether a beard or hair style draws
 * any adornment, and how dark each hair colour is, for ordering. Anything that cannot be read counts as adorned.
 */
@Environment(EnvType.CLIENT)
public final class HairPalettes {
    private static final String FOLDER = "textures/character/hairs/";
    private static final Identifier BASE = MiddleEarth.id(FOLDER + "color_palettes/base_palette.png");
    /** The palette key strip each pattern texture carries in its top-left corner. */
    private static final int KEY_W = 8, KEY_H = 3;

    @Nullable private final Set<Integer> adornmentKeys;
    private final Map<String, Float> brightness = new HashMap<>();
    private final Map<Identifier, Boolean> adorned = new HashMap<>();

    public HairPalettes(List<Identifier> materials) {
        int[] base = pixels(BASE);
        Map<String, int[]> firstOfColour = new HashMap<>();
        Set<Integer> varying = new HashSet<>();
        for (Identifier material : materials) {
            if (material == null) {
                continue;
            }
            int[] palette = pixels(Identifier.of(material.getNamespace(), FOLDER + "color_palettes/" + material.getPath() + ".png"));
            if (palette == null || palette.length == 0) {
                continue;
            }
            String colour = AppearanceOptions.hairColour(material);
            brightness.putIfAbsent(colour, luminance(palette[0]));
            int[] first = firstOfColour.putIfAbsent(colour, palette);
            if (first != null) {
                for (int i = 0; i < Math.min(first.length, palette.length); i++) {
                    if (first[i] != palette[i]) {
                        varying.add(i);
                    }
                }
            }
        }
        if (base == null || varying.isEmpty()) {
            adornmentKeys = null;
        } else {
            adornmentKeys = new HashSet<>();
            for (int i : varying) {
                if (i < base.length) {
                    adornmentKeys.add(base[i]);
                }
            }
        }
    }

    /** 0 (black) to 1 (white); unknown colours sort last. */
    public float brightness(String colour) {
        return brightness.getOrDefault(colour, 2F);
    }

    /** Whether the style, or its add-on layer, draws any adornment pixel. */
    public boolean adorned(@Nullable Identifier style) {
        if (style == null) {
            return false;
        }
        if (adornmentKeys == null) {
            return true;
        }
        return adorned.computeIfAbsent(style, id -> {
            Boolean main = scan(Identifier.of(id.getNamespace(), FOLDER + id.getPath() + ".png"));
            Boolean addon = scan(Identifier.of(id.getNamespace(), FOLDER + id.getPath() + "_addon.png"));
            return main == null && addon == null || Boolean.TRUE.equals(main) || Boolean.TRUE.equals(addon);
        });
    }

    @Nullable
    private Boolean scan(Identifier texture) {
        try (NativeImage image = read(texture)) {
            if (image == null) {
                return null;
            }
            for (int y = 0; y < image.getHeight(); y++) {
                for (int x = y < KEY_H ? KEY_W : 0; x < image.getWidth(); x++) {
                    if (adornmentKeys.contains(image.getColorArgb(x, y))) {
                        return true;
                    }
                }
            }
            return false;
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    private static int[] pixels(Identifier texture) {
        try (NativeImage image = read(texture)) {
            if (image == null) {
                return null;
            }
            int[] out = new int[image.getWidth()];
            for (int x = 0; x < out.length; x++) {
                out[x] = image.getColorArgb(x, 0);
            }
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    @Nullable
    private static NativeImage read(Identifier texture) throws java.io.IOException {
        Optional<Resource> resource = MinecraftClient.getInstance().getResourceManager().getResource(texture);
        if (resource.isEmpty()) {
            return null;
        }
        try (InputStream in = resource.get().getInputStream()) {
            return NativeImage.read(in);
        }
    }

    private static float luminance(int argb) {
        return (0.299F * ((argb >> 16) & 0xFF) + 0.587F * ((argb >> 8) & 0xFF) + 0.114F * (argb & 0xFF)) / 255F;
    }
}
