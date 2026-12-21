package net.sevenstars.middleearth.features.generation.chunkgen;

import net.sevenstars.middleearth.features.generation.chunkgen.map.MiddleEarthHeightMap;

// The high ground's shape. Ranges get a network of curving main ridges with spurs branching off them and broad
// U-shaped valleys between, smooth throughout and never mirrored; low ground is left alone. The named mountains of
// the books and films are then sculpted over that, each to its own silhouette and summit height.
public final class Mountains {
    private static final float RELIEF_FROM = 110; // heights relative to DIRT_HEIGHT
    private static final float RELIEF_FULL = 300;

    private Mountains() {}

    public interface Sampler {
        float height(int x, int z);
    }

    public static float shape(int x, int z, float h, Sampler map) {
        h = ranges(x, z, h);
        for (Peak p : PEAKS) h = p.sculpt(x, z, h, map);
        return h;
    }

    public static boolean near(int x, int z) {
        for (Peak p : PEAKS) if (p.near(x, z)) return true;
        return false;
    }

    // ridges: warped smooth noise folded about its middle, so crests are long curving lines; a finer fold, weighted by
    // the first, gives spurs off the main ridges; the low half of the fold is flattened into the valley floors
    public static float ranges(int x, int z, float h) {
        float m = smooth((h - RELIEF_FROM) / (RELIEF_FULL - RELIEF_FROM)) * (1 - kept(x, z));
        if (m <= 0) return h;
        double wx = x + 260 * (noise(x / 700.0 + 11.3, z / 700.0) - 0.5) * 2;
        double wz = z + 260 * (noise(x / 700.0 - 7.1, z / 700.0 + 3.7) - 0.5) * 2;
        double main = fold(noise(wx / 950.0, wz / 950.0));
        double spur = fold(noise(wx / 340.0 + 31.7, wz / 340.0 - 12.9));
        double ridge = main * 0.7 + spur * 0.3 * (0.4 + 0.6 * main);
        double shaped = smooth((float) ((ridge - 0.25) / 0.6)); // U-floors below, rounded crests above
        float relief = (h - RELIEF_FROM) * 0.42f;
        return h + m * relief * (float) (shaped - 0.5) * 2;
    }

    // Erebor keeps the shape it has, and the ground under Minas Tirith stays as the city was built on
    private static final int[][] KEPT = {{64624, 22858, 1500, 500}, {62240, 57120, 350, 150}};

    private static float kept(int x, int z) {
        float k = 0;
        for (int[] c : KEPT) {
            float dx = x - c[0], dz = z - c[1];
            float d = (float) Math.sqrt(dx * dx + dz * dz);
            k = Math.max(k, 1 - smooth((d - c[2]) / c[3]));
        }
        return k;
    }

    private static double fold(double n) {
        double d = n * 2 - 1;
        return 1 - Math.sqrt(d * d + 0.015); // softened at the crest so it never comes to a saw edge
    }

    enum Form { HORN, SPIRE, BROAD, DOME, CRAG, HILL, THREE, SAW, TWIN, MINDOLLUIN }

    record Peak(String name, int x, int z, int summitY, Form form, int radius, float axis) {
        boolean near(int px, int pz) {
            float dx = px - x, dz = pz - z;
            return dx * dx + dz * dz < radius * radius;
        }

        float sculpt(int px, int pz, float h, Sampler map) {
            float dx = px - x, dz = pz - z;
            float d = (float) Math.sqrt(dx * dx + dz * dz);
            if (d >= radius) return h;
            float base = foot(this, map);
            float top = summitY - MiddleEarthChunkGenerator.DIRT_HEIGHT;
            float f = profile(dx, dz, d);
            float sculpt = base + (top - base) * f;
            float core = 1 - smooth((d / radius - 0.35f) / 0.25f);
            float outer = 1 - smooth((d / radius - 0.6f) / 0.4f);
            float blended = h + (Math.max(h, sculpt) - h) * outer;
            return blended + (sculpt - blended) * core;
        }

        // 0 at the foot, 1 at the summit
        private float profile(float dx, float dz, float d) {
            double a = Math.atan2(dz, dx) - axis;
            float r = d / radius;
            // every mountain a little out of round, so no two flanks match
            r /= 1 + 0.12f * (float) (noise(Math.cos(a) * 1.7 + x * 0.001, Math.sin(a) * 1.7 + z * 0.001) * 2 - 1);
            switch (form) {
                case HORN, CRAG -> {
                    // three or four buttress ridges running down from the top, concave faces between them
                    float buttress = 1 + 0.16f * (float) Math.cos(3 * a + 0.6) * Math.min(1, r * 3);
                    return pow(1 - Math.min(1, r / buttress), form == Form.HORN ? 1.35f : 1.15f);
                }
                case SPIRE -> {
                    return pow(1 - Math.min(1, r), 1.75f);
                }
                case BROAD -> {
                    float along = (float) (Math.cos(a) * r), across = (float) (Math.sin(a) * r) * 1.7f;
                    return pow(1 - Math.min(1, (float) Math.sqrt(along * along + across * across)), 1.2f);
                }
                case DOME, HILL -> {
                    float q = Math.min(1, r);
                    return pow(1 - q * q, form == Form.HILL ? 1.6f : 1.3f);
                }
                case THREE, TWIN, SAW -> {
                    int n = form == Form.THREE ? 3 : form == Form.TWIN ? 2 : 5;
                    float best = 0;
                    for (int i = 0; i < n; i++) {
                        double ox, oz;
                        if (form == Form.THREE) {
                            double b = axis + i * Math.PI * 2 / 3;
                            ox = Math.cos(b) * radius * 0.22;
                            oz = Math.sin(b) * radius * 0.22;
                        } else {
                            double t = (i - (n - 1) / 2.0) * radius * (form == Form.TWIN ? 0.34 : 0.17);
                            ox = Math.cos(axis) * t;
                            oz = Math.sin(axis) * t;
                        }
                        float tooth = 1 - (form == Form.SAW ? 0.08f * ((i * 7) % 3) : 0.05f * i);
                        float rr = (float) Math.sqrt((dx - ox) * (dx - ox) + (dz - oz) * (dz - oz)) / (radius * 0.6f);
                        best = Math.max(best, tooth * pow(1 - Math.min(1, rr), 1.4f));
                    }
                    // the teeth stand on one shared massif
                    return Math.max(best, 0.6f * pow(1 - Math.min(1, r), 1.1f));
                }
                case MINDOLLUIN -> {
                    // a tall snow peak with its long eastern shoulder, on whose end Minas Tirith stands
                    float peak = pow(1 - Math.min(1, r * 1.55f), 1.4f);
                    float along = (float) (Math.cos(a) * r), across = (float) Math.abs(Math.sin(a) * r);
                    float shoulder = along > 0 ? 0.55f * pow(1 - Math.min(1, along), 0.9f) * pow(1 - Math.min(1, across * 4.5f), 1.3f) : 0;
                    float massif = 0.42f * pow(1 - Math.min(1, r), 1.1f);
                    return Math.max(peak, Math.max(shoulder, massif));
                }
            }
            return 0;
        }
    }

    // ground round each mountain's foot, measured once per seed from the map without the sculpts
    private static final float[] FEET = new float[64];
    private static volatile long feetSeed = Long.MIN_VALUE;

    private static float foot(Peak p, Sampler map) {
        long seed = MiddleEarthHeightMap.getSeed();
        if (feetSeed != seed) {
            synchronized (FEET) {
                if (feetSeed != seed) {
                    for (int i = 0; i < PEAKS.length; i++) {
                        Peak q = PEAKS[i];
                        float sum = 0;
                        for (int k = 0; k < 32; k++) {
                            double a = k * Math.PI * 2 / 32;
                            sum += ranges((int) (q.x + Math.cos(a) * q.radius), (int) (q.z + Math.sin(a) * q.radius),
                                    map.height((int) (q.x + Math.cos(a) * q.radius), (int) (q.z + Math.sin(a) * q.radius)));
                        }
                        FEET[i] = Math.min(sum / 32, q.summitY - MiddleEarthChunkGenerator.DIRT_HEIGHT - 60);
                    }
                    feetSeed = seed;
                }
            }
        }
        for (int i = 0; i < PEAKS.length; i++) if (PEAKS[i] == p) return FEET[i];
        return 0;
    }

    private static final double EAST = 0, NORTH = -Math.PI / 2, NE = -Math.PI / 4, SE = Math.PI / 4;
    // summits from the lore height table, on our scale; positions from the map
    static final Peak[] PEAKS = {
            new Peak("Caradhras", 48464, 35970, 679, Form.HORN, 320, 0),
            new Peak("Celebdil", 48376, 36657, 662, Form.SPIRE, 240, 0),
            new Peak("Fanuidhol", 49197, 36254, 653, Form.BROAD, 330, (float) NE),
            new Peak("Gundabad", 50550, 20010, 619, Form.BROAD, 420, (float) EAST),
            new Peak("Methedras", 43878, 47155, 600, Form.HORN, 300, 0),
            new Peak("Mount Gram", 48722, 22593, 520, Form.CRAG, 240, 0),
            new Peak("Mount Rerir", 18018, 18126, 580, Form.TWIN, 300, (float) NORTH),
            new Peak("Mount Dolmed", 17463, 21093, 600, Form.DOME, 320, 0),
            new Peak("Mindolluin", 61400, 57300, 560, Form.MINDOLLUIN, 520, (float) EAST),
            new Peak("Starkhorn", 47307, 52926, 560, Form.HORN, 280, 0),
            new Peak("Irensaga", 50776, 54201, 480, Form.SAW, 320, (float) NE),
            new Peak("Dwimorberg", 48800, 52816, 520, Form.SPIRE, 240, 0),
            new Peak("Thrihyrne", 47320, 50936, 430, Form.THREE, 260, (float) SE),
            new Peak("Amon Hen", 57000, 50850, 230, Form.HILL, 170, 0),
            new Peak("Amon Lhaw", 58350, 50850, 230, Form.HILL, 170, 0),
            new Peak("Weathertop", 38750, 29500, 210, Form.HILL, 190, 0),
            new Peak("Amon Din", 61886, 56000, 240, Form.HILL, 150, 0),
            new Peak("Eilenach", 60857, 56528, 280, Form.HILL, 160, 0),
            new Peak("Nardol", 59828, 56592, 260, Form.HILL, 160, 0),
            new Peak("Erelas", 58784, 56160, 200, Form.HILL, 140, 0),
            new Peak("Min-Rimmon", 57771, 55936, 250, Form.HILL, 150, 0),
            new Peak("Calenhad", 56726, 55360, 220, Form.HILL, 150, 0),
            new Peak("Halifirien", 55682, 54800, 270, Form.HILL, 170, 0),
    };

    private static float pow(float v, float e) {
        return (float) Math.pow(Math.max(0, v), e);
    }

    private static float smooth(float t) {
        t = Math.max(0, Math.min(1, t));
        return t * t * (3 - 2 * t);
    }

    static double noise(double x, double z) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
        double fx = x - xi, fz = z - zi;
        fx = fx * fx * fx * (fx * (fx * 6 - 15) + 10);
        fz = fz * fz * fz * (fz * (fz * 6 - 15) + 10);
        double p = lattice(xi, zi), q = lattice(xi + 1, zi), s = lattice(xi, zi + 1), t = lattice(xi + 1, zi + 1);
        return (p + (q - p) * fx) * (1 - fz) + (s + (t - s) * fx) * fz;
    }

    private static double lattice(int x, int z) {
        long h = x * 0x2545F4914F6CDD1DL ^ z * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return (h & 0xFFFFFF) / (double) 0xFFFFFF;
    }
}
