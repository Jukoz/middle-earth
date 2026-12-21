package net.sevenstars.middleearth.client.clouds;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;

import java.util.concurrent.CompletableFuture;

/**
 * Tileable 3D cloud noise, RES^3, laid out as RES slices in an 8 x 8 atlas. Each slice tile carries a one texel wrapped
 * border so bilinear sampling inside a tile never bleeds into its neighbour.
 *  r: perlin-worley (the billows)  g, b, a: worley at 2x, 4x, 8x (erosion detail)
 */
@Environment(EnvType.CLIENT)
public final class CloudNoise {
    public static final int RES = 64;
    public static final int TILE = RES + 2;
    public static final int GRID = 8;
    public static final int ATLAS = TILE * GRID;

    private CompletableFuture<int[]> pending;
    private GpuTexture texture;
    private GpuTextureView view;

    public GpuTextureView view() {
        if (texture == null) {
            if (pending == null) pending = CompletableFuture.supplyAsync(CloudNoise::generate);
            if (!pending.isDone()) return null;
            int[] argb = pending.join();
            var device = RenderSystem.getDevice();
            texture = device.createTexture("ME cloud noise", GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST, TextureFormat.RGBA8, ATLAS, ATLAS, 1, 1);
            view = device.createTextureView(texture);
            try (NativeImage image = new NativeImage(ATLAS, ATLAS, false)) {
                for (int y = 0; y < ATLAS; y++) for (int x = 0; x < ATLAS; x++) image.setColorArgb(x, y, argb[y * ATLAS + x]);
                device.createCommandEncoder().writeToTexture(texture, image);
            }
        }
        return view;
    }

    private static int[] generate() {
        float[][] points1 = points(4, 1), points2 = points(8, 2), points3 = points(16, 3), points4 = points(32, 4);
        int[] argb = new int[ATLAS * ATLAS];
        for (int z = 0; z < RES; z++) {
            int tx = (z % GRID) * TILE, ty = (z / GRID) * TILE;
            for (int y = -1; y <= RES; y++) {
                for (int x = -1; x <= RES; x++) {
                    int wx = Math.floorMod(x, RES), wy = Math.floorMod(y, RES);
                    float u = (wx + 0.5f) / RES, v = (wy + 0.5f) / RES, w = (z + 0.5f) / RES;
                    float perlin = fbmPerlin(u, v, w);
                    float worleyBase = 1 - worley(points1, 4, u, v, w);
                    float pw = remap(perlin, worleyBase - 1, 1, 0, 1);
                    float w2 = 1 - worley(points2, 8, u, v, w);
                    float w3 = 1 - worley(points3, 16, u, v, w);
                    float w4 = 1 - worley(points4, 32, u, v, w);
                    int r = clampByte(pw), g = clampByte(w2), b = clampByte(w3), a = clampByte(w4);
                    argb[(ty + y + 1) * ATLAS + tx + x + 1] = a << 24 | r << 16 | g << 8 | b;
                }
            }
        }
        return argb;
    }

    private static float remap(float value, float lo, float hi, float newLo, float newHi) {
        return newLo + (value - lo) / Math.max(1e-4f, hi - lo) * (newHi - newLo);
    }

    private static int clampByte(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255)));
    }

    // one feature point per cell of a cells^3 grid, wrapping

    private static float[][] points(int cells, long salt) {
        float[][] p = new float[cells * cells * cells][3];
        java.util.Random random = new java.util.Random(0x5EED0000L + salt);
        for (float[] q : p) {
            q[0] = random.nextFloat();
            q[1] = random.nextFloat();
            q[2] = random.nextFloat();
        }
        return p;
    }

    private static float worley(float[][] points, int cells, float u, float v, float w) {
        float x = u * cells, y = v * cells, z = w * cells;
        int cx = (int) Math.floor(x), cy = (int) Math.floor(y), cz = (int) Math.floor(z);
        float best = 9;
        for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
            int nx = cx + dx, ny = cy + dy, nz = cz + dz;
            float[] q = points[(Math.floorMod(nz, cells) * cells + Math.floorMod(ny, cells)) * cells + Math.floorMod(nx, cells)];
            float ddx = nx + q[0] - x, ddy = ny + q[1] - y, ddz = nz + q[2] - z;
            best = Math.min(best, ddx * ddx + ddy * ddy + ddz * ddz);
        }
        return Math.min(1, (float) Math.sqrt(best));
    }

    private static float fbmPerlin(float u, float v, float w) {
        float sum = 0, amp = 1, total = 0;
        int period = 4;
        for (int o = 0; o < 4; o++) {
            sum += amp * perlin(u * period, v * period, w * period, period);
            total += amp;
            amp *= 0.5f;
            period *= 2;
        }
        return sum / total * 0.5f + 0.5f;
    }

    // tileable gradient noise with the given integer period
    private static float perlin(float x, float y, float z, int period) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
        float fx = x - x0, fy = y - y0, fz = z - z0;
        float ux = fade(fx), uy = fade(fy), uz = fade(fz);
        float result = 0;
        for (int c = 0; c < 8; c++) {
            int dx = c & 1, dy = (c >> 1) & 1, dz = (c >> 2) & 1;
            int h = hash(Math.floorMod(x0 + dx, period), Math.floorMod(y0 + dy, period), Math.floorMod(z0 + dz, period));
            int[] g = GRADIENTS[Math.floorMod(h, 12)];
            float dot = g[0] * (fx - dx) + g[1] * (fy - dy) + g[2] * (fz - dz);
            float wgt = (dx == 1 ? ux : 1 - ux) * (dy == 1 ? uy : 1 - uy) * (dz == 1 ? uz : 1 - uz);
            result += dot * wgt;
        }
        return result;
    }

    private static final int[][] GRADIENTS = {{1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1},
            {1, 0, -1}, {-1, 0, -1}, {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}};

    private static float fade(float t) {
        return t * t * t * (t * (t * 6 - 15) + 10);
    }

    private static int hash(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        return h ^ (h >>> 16);
    }

    public void close() {
        if (texture != null) {
            view.close();
            texture.close();
            texture = null;
        }
    }
}
