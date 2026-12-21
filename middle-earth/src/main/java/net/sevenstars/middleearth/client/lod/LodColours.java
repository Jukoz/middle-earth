package net.sevenstars.middleearth.client.lod;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Block;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.client.render.model.BlockModelPart;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.Sprite;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The colour a block face shows from a distance: the average of its texture, read once from the resources, and whether
 * the game tints it with the biome's grass or foliage colour.
 */
@Environment(EnvType.CLIENT)
final class LodColours {
    /** rgb in the low 24 bits; bit 24 set when the face takes the biome tint. */
    private static final Map<String, Integer> CACHE = new ConcurrentHashMap<>();
    // keyed without building strings: the tile builders ask for faces millions of times
    private static final Map<Long, Integer> FACES = new ConcurrentHashMap<>();
    private static final Map<Identifier, Integer> TEXTURES = new ConcurrentHashMap<>();
    static final int TINTED = 1 << 24;

    private LodColours() {
    }

    static void clear() {
        CACHE.clear();
        FACES.clear();
        TEXTURES.clear();
        PATTERNS.clear();
    }

    static int face(Block block, Direction side) {
        return FACES.computeIfAbsent((long) Registries.BLOCK.getRawId(block) << 3 | side.ordinal(), k -> read(block, side));
    }

    static int texture(Identifier sprite) {
        return TEXTURES.computeIfAbsent(sprite, k -> average(sprite));
    }

    private static final Map<Long, int[]> PATTERNS = new ConcurrentHashMap<>();

    /** The face's texture boxed down to n x n: ARGB, alpha 255 where at least half the box is opaque, else 0. */
    static int[] pattern(Block block, Direction side, int n) {
        return PATTERNS.computeIfAbsent((long) Registries.BLOCK.getRawId(block) << 8 | side.ordinal() << 5 | n, k -> {
            Identifier sprite = sprite(block, side);
            return sprite == null ? null : boxed(sprite, n);
        });
    }

    private static Identifier sprite(Block block, Direction side) {
        try {
            var model = MinecraftClient.getInstance().getBlockRenderManager().getModels().getModel(block.getDefaultState());
            for (BlockModelPart part : model.getParts(Random.create(42))) {
                List<BakedQuad> quads = part.getQuads(side);
                if (!quads.isEmpty()) return quads.getFirst().sprite().getContents().getId();
            }
            return model.particleSprite().getContents().getId();
        } catch (Throwable t) {
            return null;
        }
    }

    private static int[] boxed(Identifier sprite, int n) {
        Identifier file = Identifier.of(sprite.getNamespace(), "textures/" + sprite.getPath() + ".png");
        var resource = MinecraftClient.getInstance().getResourceManager().getResource(file);
        if (resource.isEmpty()) return null;
        try (InputStream in = resource.get().getInputStream(); NativeImage image = NativeImage.read(in)) {
            int w = image.getWidth(), h = Math.min(image.getHeight(), w), cell = Math.max(1, w / n);
            int[] out = new int[n * n];
            for (int j = 0; j < n; j++) {
                for (int i = 0; i < n; i++) {
                    long r = 0, g = 0, b = 0, opaque = 0, all = 0;
                    for (int y = j * cell; y < Math.min(h, (j + 1) * cell); y++) {
                        for (int x = i * cell; x < Math.min(w, (i + 1) * cell); x++) {
                            int c = image.getColorArgb(x, y);
                            all++;
                            if ((c >>> 24) < 128) continue;
                            r += (c >> 16) & 0xFF;
                            g += (c >> 8) & 0xFF;
                            b += c & 0xFF;
                            opaque++;
                        }
                    }
                    if (opaque == 0) continue;
                    int a = opaque * 2 >= all ? 0xFF : 0;
                    out[j * n + i] = a << 24 | (int) (r / opaque) << 16 | (int) (g / opaque) << 8 | (int) (b / opaque);
                }
            }
            return out;
        } catch (Exception e) {
            return null;
        }
    }

    private static int read(Block block, Direction side) {
        try {
            var model = MinecraftClient.getInstance().getBlockRenderManager().getModels().getModel(block.getDefaultState());
            List<BlockModelPart> parts = model.getParts(Random.create(42));
            for (BlockModelPart part : parts) {
                List<BakedQuad> quads = part.getQuads(side);
                if (quads.isEmpty()) continue;
                BakedQuad quad = quads.getFirst();
                return average(quad.sprite()) | (quad.hasTint() ? TINTED : 0);
            }
            return average(model.particleSprite());
        } catch (Throwable t) {
            return 0x7D7D7D;
        }
    }

    private static int average(Sprite sprite) {
        return average(sprite.getContents().getId());
    }

    private static int average(Identifier sprite) {
        Identifier file = Identifier.of(sprite.getNamespace(), "textures/" + sprite.getPath() + ".png");
        var resource = MinecraftClient.getInstance().getResourceManager().getResource(file);
        if (resource.isEmpty()) return 0x7D7D7D;
        try (InputStream in = resource.get().getInputStream(); NativeImage image = NativeImage.read(in)) {
            int w = image.getWidth(), h = Math.min(image.getHeight(), w); // animated strips: first frame
            long r = 0, g = 0, b = 0, n = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int c = image.getColorArgb(x, y);
                    if ((c >>> 24) < 128) continue;
                    r += (c >> 16) & 0xFF;
                    g += (c >> 8) & 0xFF;
                    b += c & 0xFF;
                    n++;
                }
            }
            if (n == 0) return 0x7D7D7D;
            return (int) (r / n) << 16 | (int) (g / n) << 8 | (int) (b / n);
        } catch (Exception e) {
            return 0x7D7D7D;
        }
    }
}
