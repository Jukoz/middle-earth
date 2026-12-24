package net.sevenstars.middleearth.client.clouds;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;
import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;

/**
 * The skies around the camera as three textures of SIZE x SIZE texels, TEXEL blocks each, blended over a wide radius
 * so regions fade into each other. Rebuilt when the camera has moved a few texels.
 *  weather: coverage, darkness, base, thickness
 *  tint:    r, g, b, haze
 *  extra:   mist, caps, ash + plume, peak top
 *  terrain: ground y (mean of the texel), floor (lowest ground or water nearby), summit (highest nearby), summit id
 *  special: dust (sand, heat shimmer), sea (sea fog, squalls), gloom (shadowed skies), cold (snow, whiteout)
 *  reek:    the Reek over Mordor (see ReekField): density, base and top (y / 1280), sun getting through
 * plus the shader's wide cubic reads of weather, tint and the cloud base's floor, worked out once per texel here so the
 * march reads one filtered texel per step instead of sixteen for each:
 *  weather smooth, tint smooth: the weather and tint read over 16 texels
 *  base smooth: the valley floor read over 16 texels, then over 32
 */
@Environment(EnvType.CLIENT)
public final class CloudWeatherMap {
    public static final int SIZE = 256;
    public static final int TEXEL = 128;
    private static final int BLUR = 4;
    private static final int CHANNELS = 20;
    private static final int REEK = 20, SMOOTH = 24, ALL_CHANNELS = 36;

    private GpuTexture weather, tint, extra, terrain, special, reek, weatherSmooth, tintSmooth, baseSmooth;
    private GpuTextureView weatherView, tintView, extraView, terrainView, specialView, reekView, weatherSmoothView, tintSmoothView, baseSmoothView;
    private int originX = Integer.MIN_VALUE, originZ = Integer.MIN_VALUE;

    public int originX() {
        return originX;
    }

    public int originZ() {
        return originZ;
    }

    private volatile float[][] terrainChannels;

    /** The ground under the current map (mean, lowest, highest; y / 1024), null until the first build lands. */
    public float[][] terrainChannels() {
        return terrainChannels;
    }

    public GpuTextureView weatherView() {
        return weatherView;
    }

    public GpuTextureView tintView() {
        return tintView;
    }

    public GpuTextureView extraView() {
        return extraView;
    }

    public GpuTextureView terrainView() {
        return terrainView;
    }

    public GpuTextureView specialView() {
        return specialView;
    }

    public GpuTextureView reekView() {
        return reekView;
    }

    public GpuTextureView weatherSmoothView() {
        return weatherSmoothView;
    }

    public GpuTextureView tintSmoothView() {
        return tintSmoothView;
    }

    public GpuTextureView baseSmoothView() {
        return baseSmoothView;
    }

    public void update(double cameraX, double cameraZ) {
        int cx = Math.floorDiv((int) Math.floor(cameraX), TEXEL), cz = Math.floorDiv((int) Math.floor(cameraZ), TEXEL);
        int ox = (cx - SIZE / 2) * TEXEL, oz = (cz - SIZE / 2) * TEXEL;
        // the map is built on a worker and swapped in whole once ready, so travelling never stalls the frame
        if (pending != null) {
            if (!pending.isDone()) return;
            float[][] ready = pending.getNow(null);
            pending = null;
            if (ready != null) {
                originX = pendingX;
                originZ = pendingZ;
                uploadAll(ready);
                terrainChannels = new float[][]{ready[12], ready[13], ready[14]};
            }
        }
        boolean skiesChanged = SkyProfiles.version() != builtVersion;
        if (weather != null && !skiesChanged && Math.abs(ox - originX) < 8 * TEXEL && Math.abs(oz - originZ) < 8 * TEXEL) return;
        builtVersion = SkyProfiles.version();
        if (weather != null) {
            pendingX = ox;
            pendingZ = oz;
            // its own thread, so it never queues behind (or delays) chunk generation; a failed build just tries again
            pending = java.util.concurrent.CompletableFuture.supplyAsync(() -> build(ox, oz), BUILDER).exceptionally(e -> null);
            return;
        }
        // the first map too is built on the worker; until it lands the sky has plain defaults
        float[][] first = new float[ALL_CHANNELS][SIZE * SIZE];
        for (int c = 0; c < ALL_CHANNELS; c++) java.util.Arrays.fill(first[c], defaults(c));
        uploadAll(first);
        pendingX = ox;
        pendingZ = oz;
        pending = java.util.concurrent.CompletableFuture.supplyAsync(() -> build(ox, oz), BUILDER).exceptionally(e -> null);
    }

    private java.util.concurrent.CompletableFuture<float[][]> pending;
    private int builtVersion = -1;
    // held to the core budget's sky permits, shared with the airflow and the skyline
    private static final java.util.concurrent.ExecutorService BUILDER = net.sevenstars.middleearth.perf.cpu.CoreBudget.SKY.wrap(java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ME cloud map");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    }));
    private int pendingX, pendingZ;

    private void uploadAll(float[][] channels) {
        if (weather == null) {
            var device = RenderSystem.getDevice();
            int usage = GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
            weather = device.createTexture("ME cloud weather", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            tint = device.createTexture("ME cloud tint", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            extra = device.createTexture("ME cloud extra", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            terrain = device.createTexture("ME cloud terrain", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            terrainView = device.createTextureView(terrain);
            special = device.createTexture("ME cloud special", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            specialView = device.createTextureView(special);
            reek = device.createTexture("ME cloud reek", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            reekView = device.createTextureView(reek);
            weatherView = device.createTextureView(weather);
            tintView = device.createTextureView(tint);
            extraView = device.createTextureView(extra);
            weatherSmooth = device.createTexture("ME cloud weather smooth", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            weatherSmoothView = device.createTextureView(weatherSmooth);
            tintSmooth = device.createTexture("ME cloud tint smooth", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            tintSmoothView = device.createTextureView(tintSmooth);
            baseSmooth = device.createTexture("ME cloud base smooth", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            baseSmoothView = device.createTextureView(baseSmooth);
        }
        upload(weather, channels, 0);
        upload(tint, channels, 4);
        upload(extra, channels, 8);
        upload(terrain, channels, 12);
        upload(special, channels, 16);
        upload(reek, channels, REEK);
        upload(weatherSmooth, channels, SMOOTH);
        upload(tintSmooth, channels, SMOOTH + 4);
        upload(baseSmooth, channels, SMOOTH + 8);
    }

    private static void upload(GpuTexture texture, float[][] channels, int first) {
        try (NativeImage image = new NativeImage(SIZE, SIZE, false)) {
            for (int z = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++) {
                    int i = z * SIZE + x;
                    int r = byteOf(channels[first][i]), g = byteOf(channels[first + 1][i]), b = byteOf(channels[first + 2][i]), a = byteOf(channels[first + 3][i]);
                    image.setColorArgb(x, z, a << 24 | r << 16 | g << 8 | b);
                }
            }
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(texture, image);
        }
    }

    private static int byteOf(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255)));
    }

    // raw sky per texel, then a weighted box blur that skips texels with no sky of their own
    private static float[][] build(int ox, int oz) {
        float[][] raw = new float[CHANNELS][SIZE * SIZE];
        float[] weight = new float[SIZE * SIZE];
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                int i = z * SIZE + x;
                int wx = ox + x * TEXEL + TEXEL / 2, wz = oz + z * TEXEL + TEXEL / 2;
                int index = SkyProfiles.at(wx, wz);
                var p = SkyProfiles.profile(index);
                if (p == null) continue;
                float[] v = {p.coverage(), p.darkness(), (p.base() - 200) / 300f, p.thickness() / 300f,
                        p.r(), p.g(), p.b(), p.haze(), p.mist(), p.caps() / 2f, Math.min(1, p.ash() * 0.5f + p.plume() * 0.5f), 0,
                        0, 0, 0, 0, p.dust(), p.sea(), p.gloom(), p.cold()};
                for (int c = 0; c < v.length; c++) raw[c][i] = v[c];
                weight[i] = 1;
            }
        }
        float[][] out = blur(raw, weight);
        // the ground itself, from the same heights the world and the long views stand on: caps sit on the real
        // summits, belts hug the slopes at their own height and mist lies on each valley's own floor
        float[] mean = new float[SIZE * SIZE], lo = new float[SIZE * SIZE], hi = new float[SIZE * SIZE];
        // the coarse map: this spans up to 16 regions, which the runtime would load whole
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                float sum = 0, mn = Float.MAX_VALUE, mx = -Float.MAX_VALUE;
                var biome = net.sevenstars.middleearth.features.generation.map.MapSampler.nearest(ox + x * TEXEL + TEXEL / 2, oz + z * TEXEL + TEXEL / 2);
                int water = biome != null ? biome.getWaterHeight() : Integer.MIN_VALUE;
                for (int s = 0; s < 16; s++) {
                    int wx = ox + x * TEXEL + (s & 3) * (TEXEL / 4) + TEXEL / 8;
                    int wz = oz + z * TEXEL + (s >> 2) * (TEXEL / 4) + TEXEL / 8;
                    float y = groundY(wx, wz);
                    sum += y;
                    mx = Math.max(mx, y);
                    // the floor mist lies on is the water's surface where there is water
                    mn = Math.min(mn, Math.max(y, water));
                }
                int i = z * SIZE + x;
                mean[i] = sum / 16;
                lo[i] = mn;
                hi[i] = mx;
            }
        }
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                float mn = Float.MAX_VALUE, mx = -Float.MAX_VALUE;
                int best = z * SIZE + x;
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dx = -1; dx <= 1; dx++) {
                        int j = Math.max(0, Math.min(SIZE - 1, z + dz)) * SIZE + Math.max(0, Math.min(SIZE - 1, x + dx));
                        mn = Math.min(mn, lo[j]);
                        if (hi[j] > mx) {
                            mx = hi[j];
                            best = j;
                        }
                    }
                }
                int i = z * SIZE + x;
                // which summit this texel's top belongs to, as a hash, so each summit takes its own turn at a cap
                int sx = ox / TEXEL + best % SIZE, sz = oz / TEXEL + best / SIZE;
                long h = (sx * 73856093L) ^ (sz * 19349663L);
                h = (h ^ (h >>> 13)) * 1274126177L;
                out[11][i] = mx <= 200 ? 0 : Math.min(1, (mx - 200) / 600f);
                out[12][i] = mean[i] / 1024f;
                out[13][i] = mn / 1024f;
                out[14][i] = mx / 1024f;
                out[15][i] = ((h >>> 8) & 0xFF) / 255f;
            }
        }
        float[][] all = java.util.Arrays.copyOf(out, ALL_CHANNELS);
        for (int c = 0; c < 8; c++) all[SMOOTH + c] = smooth(out[c], 16);
        all[SMOOTH + 8] = smooth(out[13], 16);
        all[SMOOTH + 9] = smooth(out[13], 32);
        all[SMOOTH + 10] = new float[SIZE * SIZE];
        all[SMOOTH + 11] = new float[SIZE * SIZE];
        for (int c = REEK; c < SMOOTH; c++) {
            all[c] = new float[SIZE * SIZE];
            java.util.Arrays.fill(all[c], defaults(c));
        }
        // the Reek's own field, texel for texel: the map's texels line up with it
        ReekField reekField = ReekField.ensure();
        if (reekField != null) {
            for (int z = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++) {
                    int j = ReekField.index(Math.floorDiv(ox, TEXEL) + x, Math.floorDiv(oz, TEXEL) + z);
                    if (j < 0) continue;
                    int i = z * SIZE + x;
                    all[REEK][i] = reekField.density[j];
                    all[REEK + 1][i] = reekField.base[j] / ReekField.HEIGHT_SCALE;
                    all[REEK + 2][i] = reekField.top[j] / ReekField.HEIGHT_SCALE;
                    all[REEK + 3][i] = reekField.sun[j];
                }
            }
        }
        return all;
    }

    /**
     * The shader's cubic B-spline read over a grid {@code cells} texels wide (smoothTex in me_clouds.fsh), worked out at
     * every texel centre from the same 8-bit values the GPU holds. Bilinear filtering between these centres then stands
     * in for the cubic read: the curve spans 16 or 32 texels, so a straight line across one texel stays within a byte.
     */
    static float[] smooth(float[] channel, int cells) {
        float[] q = new float[SIZE * SIZE];
        for (int i = 0; i < q.length; i++) q[i] = byteOf(channel[i]) / 255f;
        // each output texel reads four taps; each tap is one hardware bilinear read between two texels (clamped to the
        // edge), the same along both axes, so the filter runs as a row pass then a column pass
        int[] lo = new int[SIZE * 4], hi = new int[SIZE * 4];
        float[] wLo = new float[SIZE * 4], wHi = new float[SIZE * 4];
        for (int x = 0; x < SIZE; x++) {
            double p = (x + 0.5) / cells - 0.5;
            double i = Math.floor(p), f = p - i;
            double[] w = {(1 - f) * (1 - f) * (1 - f) / 6, (4 - 6 * f * f + 3 * f * f * f) / 6,
                    (1 + 3 * f + 3 * f * f - 3 * f * f * f) / 6, f * f * f / 6};
            for (int k = 0; k < 4; k++) {
                double s = (i + k - 0.5) * cells - 0.5;
                int j = (int) Math.floor(s);
                double fr = s - j;
                lo[x * 4 + k] = Math.max(0, Math.min(SIZE - 1, j));
                hi[x * 4 + k] = Math.max(0, Math.min(SIZE - 1, j + 1));
                wLo[x * 4 + k] = (float) (w[k] * (1 - fr));
                wHi[x * 4 + k] = (float) (w[k] * fr);
            }
        }
        float[] rows = new float[SIZE * SIZE];
        for (int z = 0; z < SIZE; z++) {
            int r = z * SIZE;
            for (int x = 0; x < SIZE; x++) {
                float v = 0;
                for (int k = 0; k < 4; k++) v += wLo[x * 4 + k] * q[r + lo[x * 4 + k]] + wHi[x * 4 + k] * q[r + hi[x * 4 + k]];
                rows[r + x] = v;
            }
        }
        float[] out = new float[SIZE * SIZE];
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                float v = 0;
                for (int k = 0; k < 4; k++) v += wLo[z * 4 + k] * rows[lo[z * 4 + k] * SIZE + x] + wHi[z * 4 + k] * rows[hi[z * 4 + k] * SIZE + x];
                out[z * SIZE + x] = v;
            }
        }
        return out;
    }

    static float groundY(int x, int z) {
        if (net.sevenstars.middleearth.features.generation.chunkgen.map.ReliefLayer.ENABLED) {
            return net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator.DIRT_HEIGHT
                    + net.sevenstars.middleearth.features.generation.chunkgen.map.ReliefLayer.height(x, z);
        }
        return 66 + MiddleEarthHeightMap.getHeight(x, z);
    }

    /** The area's valley floor near a point (the lowest ground 128 blocks around), as the cloud base follows it. */
    static float floorY(int x, int z) {
        float mn = Float.MAX_VALUE;
        for (int dz = -1; dz <= 1; dz++) {
            for (int dx = -1; dx <= 1; dx++) mn = Math.min(mn, groundY(x + dx * TEXEL, z + dz * TEXEL));
        }
        return mn;
    }

    private static float[][] blur(float[][] raw, float[] weight) {
        float[][] tmp = new float[CHANNELS][SIZE * SIZE];
        float[] tmpWeight = new float[SIZE * SIZE];
        float[] sum = new float[CHANNELS];
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                float w = 0;
                java.util.Arrays.fill(sum, 0);
                for (int d = -BLUR; d <= BLUR; d++) {
                    int xx = Math.max(0, Math.min(SIZE - 1, x + d));
                    int j = z * SIZE + xx;
                    if (weight[j] == 0) continue;
                    w += weight[j];
                    for (int c = 0; c < CHANNELS; c++) sum[c] += raw[c][j] * weight[j];
                }
                int i = z * SIZE + x;
                tmpWeight[i] = w;
                for (int c = 0; c < CHANNELS; c++) tmp[c][i] = w == 0 ? 0 : sum[c] / w;
            }
        }
        float[][] out = new float[CHANNELS][SIZE * SIZE];
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                float w = 0;
                java.util.Arrays.fill(sum, 0);
                for (int d = -BLUR; d <= BLUR; d++) {
                    int zz = Math.max(0, Math.min(SIZE - 1, z + d));
                    int j = zz * SIZE + x;
                    if (tmpWeight[j] == 0) continue;
                    w += tmpWeight[j];
                    for (int c = 0; c < CHANNELS; c++) sum[c] += tmp[c][j] * tmpWeight[j];
                }
                int i = z * SIZE + x;
                for (int c = 0; c < CHANNELS; c++) out[c][i] = w == 0 ? defaults(c) : sum[c] / w;
            }
        }
        return out;
    }

    private static float defaults(int channel) {
        return switch (channel) {
            case 0 -> 0.45f;
            case 1 -> 0.1f;
            case 2 -> 0.4f;
            case 3 -> 0.33f;
            case 4, 5, 6, REEK + 3 -> 1;
            // the smoothed copies of a constant sky are that constant
            case SMOOTH, SMOOTH + 1, SMOOTH + 2, SMOOTH + 3, SMOOTH + 4, SMOOTH + 5, SMOOTH + 6 -> defaults(channel - SMOOTH);
            default -> 0;
        };
    }

    public void close() {
        pending = null;
        if (weather != null) {
            weatherView.close();
            tintView.close();
            extraView.close();
            terrainView.close();
            terrain.close();
            specialView.close();
            special.close();
            reekView.close();
            reek.close();
            weather.close();
            tint.close();
            extra.close();
            weatherSmoothView.close();
            weatherSmooth.close();
            tintSmoothView.close();
            tintSmooth.close();
            baseSmoothView.close();
            baseSmooth.close();
            weather = null;
        }
    }
}
