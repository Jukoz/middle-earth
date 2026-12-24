package net.sevenstars.middleearth.client.clouds;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import com.mojang.blaze3d.textures.TextureFormat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;

/**
 * Air crossing the land around the camera, from linear mountain-wave theory (Smith 1980/2004) and its orographic rain
 * model (Smith and Barstad 2004), solved by FFT on the cloud map's terrain grid on a worker thread. Rebuilt when the
 * cloud map moves or the wind turns. Two textures on the cloud map's grid:
 *  flow:  how far the air is lifted (blocks) at y 200, 400 and 700, and how fast it rises off the ground (-1 sinks, 1 rises)
 *  flow2: the dividing streamline (below it slow, stable air goes round a mountain, not over), lee-wave strength,
 *         distance downwind of the lee slope feeding the waves, and the rain factor (1 = the weather's own rain)
 */
@Environment(EnvType.CLIENT)
public final class AirflowField {
    private static final int SIZE = CloudWeatherMap.SIZE, PAD = 2 * SIZE;
    private static final float UP = 6.8f, ACROSS = 20f;          // metres per block up and across
    private static final float U = 12f, N = 0.01f;                // wind m/s, buoyancy frequency 1/s
    private static final float HW = 2500f, TAU = 1000f, CW = 0.004f, RAIN_BG = 1f;
    private static final float SEA = 63f;
    private static final float[] LEVELS = {200f, 400f, 700f};
    /** lee wavelength 2 pi U / N in blocks */
    public static final float LEE_WAVE = (float) (2 * Math.PI * U / N / ACROSS);
    private static final float LEE_REACH = 6 * LEE_WAVE;

    private GpuTexture flow, flow2;
    private GpuTextureView flowView, flow2View;
    private java.util.concurrent.CompletableFuture<float[][]> pending;
    private int pendingX, pendingZ, builtX = Integer.MIN_VALUE, builtZ;
    private float pendingDx, pendingDz, builtDx, builtDz;
    private static volatile float[] rainField;
    private static volatile int rainX, rainZ;

    // held to the core budget's sky permits, shared with the cloud map and the skyline
    private static final java.util.concurrent.ExecutorService WORKER = net.sevenstars.middleearth.perf.cpu.CoreBudget.SKY.wrap(java.util.concurrent.Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "ME airflow");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    }));

    /** Where the textures were built, in texels from the cloud map's origin, packed for the shader (Cond.w). */
    public float packedOffset(CloudWeatherMap map) {
        if (builtX == Integer.MIN_VALUE) return 128 * 256 + 128;
        int dx = Math.max(-128, Math.min(127, (builtX - map.originX()) / CloudWeatherMap.TEXEL));
        int dz = Math.max(-128, Math.min(127, (builtZ - map.originZ()) / CloudWeatherMap.TEXEL));
        return (dx + 128) * 256 + dz + 128;
    }

    public GpuTextureView flowView() {
        return flowView;
    }

    public GpuTextureView flow2View() {
        return flow2View;
    }

    /** The rain factor at a block, 1 where the airflow model has nothing yet. */
    public static float rainFactor(double x, double z) {
        float[] f = rainField;
        if (f == null) return 1;
        int i = (int) Math.floor((x - rainX) / CloudWeatherMap.TEXEL), j = (int) Math.floor((z - rainZ) / CloudWeatherMap.TEXEL);
        if (i < 0 || j < 0 || i >= SIZE || j >= SIZE) return 1;
        return f[j * SIZE + i];
    }

    public void update(CloudWeatherMap map, float dirX, float dirZ) {
        if (flow == null) {
            var device = RenderSystem.getDevice();
            int usage = GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_COPY_DST;
            flow = device.createTexture("ME airflow", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            flow2 = device.createTexture("ME airflow 2", usage, TextureFormat.RGBA8, SIZE, SIZE, 1, 1);
            flowView = device.createTextureView(flow);
            flow2View = device.createTextureView(flow2);
            float[][] calm = new float[8][SIZE * SIZE];
            java.util.Arrays.fill(calm[7], 1);
            upload(calm);
        }
        if (pending != null) {
            if (!pending.isDone()) return;
            float[][] ready = pending.getNow(null);
            pending = null;
            if (ready != null) {
                builtX = pendingX;
                builtZ = pendingZ;
                builtDx = pendingDx;
                builtDz = pendingDz;
                upload(ready);
                rainX = builtX;
                rainZ = builtZ;
                rainField = ready[7];
            }
        }
        float[][] terrain = map.terrainChannels();
        if (terrain == null) return;
        boolean moved = map.originX() != builtX || map.originZ() != builtZ;
        boolean turned = dirX * builtDx + dirZ * builtDz < 0.985f;   // about 10 degrees
        if (!moved && !turned) return;
        pendingX = map.originX();
        pendingZ = map.originZ();
        pendingDx = dirX;
        pendingDz = dirZ;
        pending = java.util.concurrent.CompletableFuture.supplyAsync(() -> solve(terrain, dirX, dirZ), WORKER).exceptionally(e -> null);
    }

    private void upload(float[][] c) {
        write(flow, c[0] , c[1], c[2], c[3], v -> v / 600f + 0.5f, v -> v / 600f + 0.5f, v -> v / 600f + 0.5f, v -> v * 0.5f + 0.5f);
        write(flow2, c[4], c[5], c[6], c[7], v -> v / 1024f, v -> v, v -> v / LEE_REACH, v -> v / 3f);
    }

    private static void write(GpuTexture tex, float[] r, float[] g, float[] b, float[] a,
                              Enc er, Enc eg, Enc eb, Enc ea) {
        try (NativeImage image = new NativeImage(SIZE, SIZE, false)) {
            for (int z = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++) {
                    int i = z * SIZE + x;
                    image.setColorArgb(x, z, b8(ea.f(a[i])) << 24 | b8(er.f(r[i])) << 16 | b8(eg.f(g[i])) << 8 | b8(eb.f(b[i])));
                }
            }
            RenderSystem.getDevice().createCommandEncoder().writeToTexture(tex, image);
        }
    }

    private interface Enc {
        float f(float v);
    }

    private static int b8(float v) {
        return Math.max(0, Math.min(255, Math.round(v * 255)));
    }

    // terrain: the cloud map's channels 12-14 (mean ground, lowest, highest, all y / 1024)
    static float[][] solve(float[][] terrain, float dirX, float dirZ) {
        float[] mean = terrain[0], lo = terrain[1], hi = terrain[2];
        float dx = CloudWeatherMap.TEXEL * ACROSS;
        // heights in metres above sea, about their mean
        float[] h = new float[SIZE * SIZE];
        double sum = 0;
        for (int i = 0; i < h.length; i++) {
            h[i] = Math.max(0, mean[i] * 1024f - SEA) * UP;
            sum += h[i];
        }
        float avg = (float) (sum / h.length);
        // padded to twice the size, the edges eased down to the mean, so the FFT's wrap brings no false mountains in
        float[] re = new float[PAD * PAD], im = new float[PAD * PAD];
        int off = (PAD - SIZE) / 2;
        for (int z = 0; z < PAD; z++) {
            for (int x = 0; x < PAD; x++) {
                int sx = Math.max(0, Math.min(SIZE - 1, x - off)), sz = Math.max(0, Math.min(SIZE - 1, z - off));
                float out = Math.max(Math.max(off - x, x - off - SIZE + 1), Math.max(off - z, z - off - SIZE + 1));
                float t = Math.max(0, Math.min(1, out / off));
                float taper = 0.5f * (1 + (float) Math.cos(Math.PI * t));
                re[z * PAD + x] = (h[sz * SIZE + sx] - avg) * taper;
            }
        }
        fft2(re, im, false);

        int nOut = LEVELS.length + 2;   // levels, rise rate, rain
        float[][] sRe = new float[nOut][PAD * PAD], sIm = new float[nOut][PAD * PAD];
        for (int j = 0; j < PAD; j++) {
            float kz = (float) (2 * Math.PI * (j < PAD / 2 ? j : j - PAD) / (PAD * dx));
            for (int i = 0; i < PAD; i++) {
                float kx = (float) (2 * Math.PI * (i < PAD / 2 ? i : i - PAD) / (PAD * dx));
                int idx = j * PAD + i;
                float hr = re[idx], hi2 = im[idx];
                float K = (float) Math.hypot(kx, kz);
                if (K == 0) continue;
                float sigma = U * (kx * dirX + kz * dirZ);
                // displacement at each height: vertically propagating waves (tilting upwind with height) where the
                // flow is slow against the buoyancy, decaying ones for short, fast-crossed bumps
                for (int l = 0; l < LEVELS.length; l++) {
                    // height above the mean ground, the surface linear theory's z counts from
                    float zm = Math.max(0, (LEVELS[l] - SEA) * UP - avg);
                    float fr, fi;
                    if (Math.abs(sigma) < 1e-7f) {
                        fr = (float) Math.exp(-K * zm);
                        fi = 0;
                    } else {
                        float m2 = K * K * (N * N / (sigma * sigma) - 1);
                        if (m2 > 0) {
                            float m = Math.signum(sigma) * (float) Math.sqrt(m2);
                            fr = (float) Math.cos(m * zm);
                            fi = (float) Math.sin(m * zm);
                        } else {
                            fr = (float) Math.exp(-Math.sqrt(-m2) * zm);
                            fi = 0;
                        }
                    }
                    sRe[l][idx] = hr * fr - hi2 * fi;
                    sIm[l][idx] = hr * fi + hi2 * fr;
                }
                // rising speed off the ground: i sigma h
                sRe[3][idx] = -sigma * hi2;
                sIm[3][idx] = sigma * hr;
                // orographic rain (Smith and Barstad): Cw i sigma h / ((1 - i m Hw)(1 + i sigma tau)^2), hydrostatic m
                if (Math.abs(sigma) > 1e-7f) {
                    float m = Math.signum(sigma) * N * K / Math.abs(sigma);
                    // numerator Cw i sigma h
                    float nr = -CW * sigma * hi2, ni = CW * sigma * hr;
                    // denominator (1 - i m Hw)(1 + i sigma tau)^2
                    float ar = 1, ai = -m * HW;
                    float br = 1 - sigma * sigma * TAU * TAU, bi = 2 * sigma * TAU;
                    float dr = ar * br - ai * bi, di = ar * bi + ai * br;
                    float den = dr * dr + di * di;
                    sRe[4][idx] = (nr * dr + ni * di) / den;
                    sIm[4][idx] = (ni * dr - nr * di) / den;
                }
            }
        }
        float[][] out = new float[8][SIZE * SIZE];
        for (int c = 0; c < nOut; c++) {
            fft2(sRe[c], sIm[c], true);
            for (int z = 0; z < SIZE; z++) {
                for (int x = 0; x < SIZE; x++) {
                    float v = sRe[c][(z + off) * PAD + x + off];
                    int i = z * SIZE + x;
                    if (c < LEVELS.length) {
                        // around the area's mean ground only: the cloud base already rides the valley floors
                        out[c][i] = Math.max(-280, Math.min(280, v / UP));
                    } else if (c == 3) {
                        out[3][i] = Math.max(-1, Math.min(1, v / 2f));
                    } else {
                        float mmPerHour = v * 3600f;
                        out[7][i] = Math.max(0, Math.min(3, (RAIN_BG + mmPerHour) / RAIN_BG));
                    }
                }
            }
        }
        // blocking: where the wind is weak against a high, stable obstacle (Froude number U / (N h) under 1), air below
        // the dividing streamline, h (1 - Fr) up from the valley floor, goes round instead of over
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                float mn = Float.MAX_VALUE, mx = -Float.MAX_VALUE;
                for (int dz = -4; dz <= 4; dz++) {
                    for (int dxx = -4; dxx <= 4; dxx++) {
                        int j = Math.max(0, Math.min(SIZE - 1, z + dz)) * SIZE + Math.max(0, Math.min(SIZE - 1, x + dxx));
                        mn = Math.min(mn, lo[j] * 1024f);
                        mx = Math.max(mx, hi[j] * 1024f);
                    }
                }
                float relief = (mx - mn) * UP;
                float fr = relief > 1 ? U / (N * relief) : 99;
                out[4][z * SIZE + x] = fr < 1 ? mn + (mx - mn) * (1 - fr) : 0;
            }
        }
        // lee waves: downwind of a lee slope the air keeps bobbing at 2 pi U / N; each texel takes the strongest sinking
        // slope upwind of it (fading over three wavelengths) and how far downwind of it it lies
        float[] w = out[3];
        float stepT = 0.5f;
        for (int z = 0; z < SIZE; z++) {
            for (int x = 0; x < SIZE; x++) {
                float best = 0, bestS = 0;
                for (float s = stepT; s * CloudWeatherMap.TEXEL <= LEE_REACH; s += stepT) {
                    int sx = Math.round(x - s * dirX), sz = Math.round(z - s * dirZ);
                    if (sx < 0 || sz < 0 || sx >= SIZE || sz >= SIZE) break;
                    float sb = s * CloudWeatherMap.TEXEL;
                    float wt = Math.max(0, -w[sz * SIZE + sx]) * (float) Math.exp(-sb / (3 * LEE_WAVE));
                    if (wt > best) {
                        best = wt;
                        bestS = sb;
                    }
                }
                out[5][z * SIZE + x] = Math.min(1, best * 1.5f);
                out[6][z * SIZE + x] = bestS;
            }
        }
        return out;
    }

    // in-place 2D FFT (radix 2) of PAD x PAD
    private static void fft2(float[] re, float[] im, boolean inverse) {
        float[] r = new float[PAD], i = new float[PAD];
        for (int row = 0; row < PAD; row++) {
            System.arraycopy(re, row * PAD, r, 0, PAD);
            System.arraycopy(im, row * PAD, i, 0, PAD);
            fft(r, i, inverse);
            System.arraycopy(r, 0, re, row * PAD, PAD);
            System.arraycopy(i, 0, im, row * PAD, PAD);
        }
        for (int col = 0; col < PAD; col++) {
            for (int k = 0; k < PAD; k++) {
                r[k] = re[k * PAD + col];
                i[k] = im[k * PAD + col];
            }
            fft(r, i, inverse);
            for (int k = 0; k < PAD; k++) {
                re[k * PAD + col] = r[k];
                im[k * PAD + col] = i[k];
            }
        }
    }

    private static void fft(float[] re, float[] im, boolean inverse) {
        int n = re.length;
        for (int j = 1, k = 0; j < n; j++) {
            int bit = n >> 1;
            for (; (k & bit) != 0; bit >>= 1) k ^= bit;
            k ^= bit;
            if (j < k) {
                float t = re[j]; re[j] = re[k]; re[k] = t;
                t = im[j]; im[j] = im[k]; im[k] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double ang = 2 * Math.PI / len * (inverse ? 1 : -1);
            float wr = (float) Math.cos(ang), wi = (float) Math.sin(ang);
            for (int s = 0; s < n; s += len) {
                float cr = 1, ci = 0;
                for (int k = 0; k < len / 2; k++) {
                    int a = s + k, b = a + len / 2;
                    float br = re[b] * cr - im[b] * ci, bi = re[b] * ci + im[b] * cr;
                    re[b] = re[a] - br;
                    im[b] = im[a] - bi;
                    re[a] += br;
                    im[a] += bi;
                    float ncr = cr * wr - ci * wi;
                    ci = cr * wi + ci * wr;
                    cr = ncr;
                }
            }
        }
        if (inverse) {
            for (int k = 0; k < n; k++) {
                re[k] /= n;
                im[k] /= n;
            }
        }
    }

    public void close() {
        pending = null;
        if (flow != null) {
            flowView.close();
            flow2View.close();
            flow.close();
            flow2.close();
            flow = null;
        }
    }
}
