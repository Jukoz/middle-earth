package net.sevenstars.middleearth.client.clouds;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.chunkgen.map.ReliefLayer;
import net.sevenstars.middleearth.features.generation.map.MapSampler;

import java.util.Set;

/**
 * The Reek: the everyday canopy of smoke and fume over Mordor. It lies over the core (Gorgoroth, Udûn, the plateau and
 * the ranges that enclose them), spills a little past the ranges on every side and further west, downwind of Mordor's
 * east wind, and thins to nothing over Nurn and the mountain arm that walls it. Its base climbs from the cloud base
 * around Mordor to the crests of the ranges and on to just above Orodruin's rim over Gorgoroth, so the summit and its
 * vent stand clear beneath it; its top rises with it.
 * <p>
 * A fixed grid of 128-block texels over Mordor, built once off the render thread from the biome map and the ground:
 * density, base, top and how much sun gets through. The cloud map copies it into its Reek texture for the clouds, and
 * the light under it is dimmed by its sun term.
 */
@Environment(EnvType.CLIENT)
public final class ReekField {
    private static final int TEX = CloudWeatherMap.TEXEL;
    private static final int X0 = 96000, Z0 = 83968, X1 = 184064, Z1 = 140032;
    public static final int W = (X1 - X0) / TEX, H = (Z1 - Z0) / TEX;

    private static final Set<String> CORE = Set.of("gorgoroth", "gorgoroth_ashen_woods", "gorgoroth_delta", "udun", "mordor",
            "mordor_ashen_forest", "mordor_hill", "mordor_wastes", "mount_doom", "mount_doom_pit", "ephel_duath", "ephel_duath_base",
            "ephel_duath_peaks", "ered_lithui", "ered_lithui_base", "ered_lithui_peaks", "torogwaith");
    private static final Set<String> NURN = Set.of("nurn", "nurn_forest", "nurn_hill", "nurn_edge", "nurn_edge_woods",
            "eastern_nurn", "nurn_river", "nurn_sea");
    // the Ephel Dúath, whose southern arm walls Nurn and thins with it over a longer reach
    private static final Set<String> ARM = Set.of("ephel_duath", "ephel_duath_base", "ephel_duath_peaks");

    private static final float REGIONAL_BASE = 330; // the cloud base round Mordor
    private static final float EDGE_BASE = 430, CORE_BASE = 680; // over the enclosing crests, and over Gorgoroth
    private static final float EDGE_TOP = 640, CORE_TOP = 1060;
    private static final float RISE = 3200; // inside the core's edge, over which base and top climb to the core's
    private static final float SPILL = 1200, SPILL_WEST = 2600;
    private static final float NURN_FADE = 2400, NURN_CLEAR = 400, ARM_FADE = 4800;
    private static final float CREST_CLEARANCE = 60;
    private static final float ASH_PER_BLOCK = 0.0065f;
    public static final float HEIGHT_SCALE = 1280;

    private static volatile ReekField current;
    private static volatile Boolean builtWithRelief;

    public final float[] density, base, top, sun;

    private ReekField(float[] density, float[] base, float[] top, float[] sun) {
        this.density = density;
        this.base = base;
        this.top = top;
        this.sun = sun;
    }

    /** the field, or null until it has been built */
    public static ReekField current() {
        return current;
    }

    /** builds the field if it isn't yet (a second or so); call off the render thread */
    public static ReekField ensure() {
        ReekField f = current;
        if (f != null && builtWithRelief == ReliefLayer.ENABLED) return f;
        synchronized (ReekField.class) {
            if (current == null || builtWithRelief != ReliefLayer.ENABLED) {
                ReekField built = build();
                if (built == null) return null;
                builtWithRelief = ReliefLayer.ENABLED;
                current = built;
            }
            return current;
        }
    }

    /** the texel index of a world texel (in TEXEL units), -1 outside the field */
    public static int index(int tx, int tz) {
        int x = tx - X0 / TEX, z = tz - Z0 / TEX;
        return x < 0 || z < 0 || x >= W || z >= H ? -1 : z * W + x;
    }

    /** sun getting through at a point, 1 outside the field; bilinear between texel centres */
    public float sunAt(double x, double z) {
        return sample(sun, x, z, 1);
    }

    public float densityAt(double x, double z) {
        return sample(density, x, z, 0);
    }

    private static float sample(float[] a, double x, double z, float outside) {
        double fx = (x - X0) / TEX - 0.5, fz = (z - Z0) / TEX - 0.5;
        if (fx < -1 || fz < -1 || fx > W || fz > H) return outside;
        int ix = MathHelper.floor(fx), iz = MathHelper.floor(fz);
        float tx = (float) (fx - ix), tz = (float) (fz - iz);
        float a00 = at(a, ix, iz), a10 = at(a, ix + 1, iz), a01 = at(a, ix, iz + 1), a11 = at(a, ix + 1, iz + 1);
        return MathHelper.lerp(tz, MathHelper.lerp(tx, a00, a10), MathHelper.lerp(tx, a01, a11));
    }

    private static float at(float[] a, int x, int z) {
        return a[Math.clamp(z, 0, H - 1) * W + Math.clamp(x, 0, W - 1)];
    }

    // BUILD

    private static ReekField build() {
        int n = W * H;
        boolean[] core = new boolean[n], nurn = new boolean[n], arm = new boolean[n];
        float[] crest = new float[n];
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                int i = z * W + x;
                int wx = X0 + x * TEX + TEX / 2, wz = Z0 + z * TEX + TEX / 2;
                MapBasedCustomBiome biome = MapSampler.nearest(wx, wz);
                if (biome == null) return null;
                String id = biome.getBiomeKey() != null ? biome.getBiomeKey().getValue().getPath() : "";
                core[i] = CORE.contains(id);
                nurn[i] = NURN.contains(id);
                arm[i] = ARM.contains(id);
                float mx = -Float.MAX_VALUE;
                for (int s = 0; s < 16; s++) {
                    mx = Math.max(mx, CloudWeatherMap.groundY(X0 + x * TEX + (s & 3) * (TEX / 4) + TEX / 8, Z0 + z * TEX + (s >> 2) * (TEX / 4) + TEX / 8));
                }
                crest[i] = mx;
            }
        }
        core = dilate(erode(core));
        float[] dOut = edt(core, false), dIn = edt(core, true);
        // the west spill: the core carried west, so the falloff past its west edge is longer
        int shift = (int) (SPILL_WEST / TEX);
        boolean[] westward = core.clone();
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                if (!core[z * W + x]) continue;
                for (int s = 1; s <= shift && x - s >= 0; s++) westward[z * W + x - s] = true;
            }
        }
        float[] nurnDist = edt(nurn, false);
        float[] density = new float[n];
        for (int i = 0; i < n; i++) {
            float spill = Math.max(1 - clip01(dOut[i] / SPILL), westward[i] && !core[i] ? 1 - clip01(dOut[i] / SPILL_WEST) : 0);
            float d = core[i] ? 1 : smooth(spill);
            float v = smooth(clip01((nurnDist[i] - NURN_CLEAR) / NURN_FADE));
            if (arm[i]) v = Math.min(v, smooth(clip01((nurnDist[i] - NURN_CLEAR) / ARM_FADE)));
            density[i] = nurn[i] ? 0 : d * v;
        }
        density = gaussian(density, 2);
        float[] base = new float[n], top = new float[n];
        float[] crestMax = maxFilter(crest, 2);
        for (int i = 0; i < n; i++) {
            float u = smooth(clip01(dIn[i] / RISE));
            if (core[i]) {
                base[i] = EDGE_BASE + (CORE_BASE - EDGE_BASE) * u;
                top[i] = EDGE_TOP + (CORE_TOP - EDGE_TOP) * u;
            } else {
                base[i] = REGIONAL_BASE + (EDGE_BASE - REGIONAL_BASE) * density[i];
                top[i] = REGIONAL_BASE + 120 + (EDGE_TOP - REGIONAL_BASE - 120) * density[i];
            }
            // never nearer the ground under it than the clearance
            if (density[i] > 0.05f) base[i] = Math.max(base[i], crestMax[i] + CREST_CLEARANCE);
        }
        base = gaussian(base, 3);
        top = gaussian(top, 3);
        float[] sun = new float[n];
        for (int i = 0; i < n; i++) {
            top[i] = Math.max(top[i], base[i] + 120);
            sun[i] = (float) Math.exp(-ASH_PER_BLOCK * (top[i] - base[i]) * density[i]);
        }
        return new ReekField(density, base, top, sun);
    }

    private static float clip01(float v) {
        return Math.min(Math.max(v, 0), 1);
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    // opening with the 4-neighbour cross; the grid's border counts as outside
    private static boolean[] erode(boolean[] m) {
        boolean[] out = new boolean[m.length];
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                int i = z * W + x;
                out[i] = m[i] && x > 0 && x < W - 1 && z > 0 && z < H - 1 && m[i - 1] && m[i + 1] && m[i - W] && m[i + W];
            }
        }
        return out;
    }

    private static boolean[] dilate(boolean[] m) {
        boolean[] out = new boolean[m.length];
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                int i = z * W + x;
                out[i] = m[i] || (x > 0 && m[i - 1]) || (x < W - 1 && m[i + 1]) || (z > 0 && m[i - W]) || (z < H - 1 && m[i + W]);
            }
        }
        return out;
    }

    // exact Euclidean distance in blocks from each texel of the given kind to the nearest texel of the other: with
    // inside, from the mask's texels out to its edge, otherwise from outside it in to the mask (0 on the mask itself)
    private static float[] edt(boolean[] mask, boolean inside) {
        double far = 1e12;
        double[] f = new double[W * H];
        for (int i = 0; i < f.length; i++) f[i] = mask[i] == inside ? far : 0;
        int m = Math.max(W, H);
        double[] col = new double[m], d = new double[m], zz = new double[m + 1];
        int[] v = new int[m];
        for (int x = 0; x < W; x++) {
            for (int z = 0; z < H; z++) col[z] = f[z * W + x];
            pass(col, H, d, v, zz);
            for (int z = 0; z < H; z++) f[z * W + x] = d[z];
        }
        float[] out = new float[W * H];
        for (int z = 0; z < H; z++) {
            System.arraycopy(f, z * W, col, 0, W);
            pass(col, W, d, v, zz);
            for (int x = 0; x < W; x++) out[z * W + x] = (float) (Math.sqrt(d[x]) * TEX);
        }
        return out;
    }

    // one dimension of the squared distance transform (Felzenszwalb and Huttenlocher)
    private static void pass(double[] f, int n, double[] d, int[] v, double[] z) {
        int k = 0;
        v[0] = 0;
        z[0] = Double.NEGATIVE_INFINITY;
        z[1] = Double.POSITIVE_INFINITY;
        for (int q = 1; q < n; q++) {
            double s = ((f[q] + (double) q * q) - (f[v[k]] + (double) v[k] * v[k])) / (2.0 * q - 2.0 * v[k]);
            while (s <= z[k]) {
                k--;
                s = ((f[q] + (double) q * q) - (f[v[k]] + (double) v[k] * v[k])) / (2.0 * q - 2.0 * v[k]);
            }
            k++;
            v[k] = q;
            z[k] = s;
            z[k + 1] = Double.POSITIVE_INFINITY;
        }
        k = 0;
        for (int q = 0; q < n; q++) {
            while (z[k + 1] < q) k++;
            double dq = q - v[k];
            d[q] = dq * dq + f[v[k]];
        }
    }

    // separable gaussian, reaching four sigmas, mirrored at the grid's border
    private static float[] gaussian(float[] a, float sigma) {
        int r = (int) (4 * sigma + 0.5f);
        float[] k = new float[2 * r + 1];
        float sum = 0;
        for (int i = -r; i <= r; i++) sum += k[i + r] = (float) Math.exp(-0.5 * i * i / (sigma * sigma));
        for (int i = 0; i < k.length; i++) k[i] /= sum;
        float[] tmp = new float[a.length], out = new float[a.length];
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                float s = 0;
                for (int i = -r; i <= r; i++) s += k[i + r] * a[z * W + mirror(x + i, W)];
                tmp[z * W + x] = s;
            }
        }
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                float s = 0;
                for (int i = -r; i <= r; i++) s += k[i + r] * tmp[mirror(z + i, H) * W + x];
                out[z * W + x] = s;
            }
        }
        return out;
    }

    private static float[] maxFilter(float[] a, int r) {
        float[] tmp = new float[a.length], out = new float[a.length];
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                float m = -Float.MAX_VALUE;
                for (int i = -r; i <= r; i++) m = Math.max(m, a[z * W + mirror(x + i, W)]);
                tmp[z * W + x] = m;
            }
        }
        for (int z = 0; z < H; z++) {
            for (int x = 0; x < W; x++) {
                float m = -Float.MAX_VALUE;
                for (int i = -r; i <= r; i++) m = Math.max(m, tmp[mirror(z + i, H) * W + x]);
                out[z * W + x] = m;
            }
        }
        return out;
    }

    private static int mirror(int i, int n) {
        while (i < 0 || i >= n) i = i < 0 ? -i - 1 : 2 * n - i - 1;
        return i;
    }
}
