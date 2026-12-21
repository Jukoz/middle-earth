package net.sevenstars.middleearth.features.generation.chunkgen.map;

import net.sevenstars.middleearth.features.generation.noise.SaltedSimplexNoise;

// Our own lowland landforms, all built from the mod's salted simplex: layered noise, bent by a second noise so the
// hills don't line up, shaped per landform and held under a soft ceiling. Heights are blocks above the biome base.
final class LandformShape {
    private static final double CEILING_RATE = 1 / 3.0;   // growth above a landform's top
    private static final double VARIATION_SCALE = 2400;   // some country is hillier than the rest
    private static final double VARIATION = 0.3;

    private LandformShape() {
    }

    static double height(Landform f, double x, double z, int seed) {
        // Harad sets its own heights per sub-biome, with no ceiling or variation on top
        if (f.shape.equals("dune_sea")) return HaradDesert.height(x, z, Double.NaN);
        int s = seed * 31 + f.salt * 1013;
        double wx = x, wz = z;
        if (f.warp > 0) {
            wx += f.warp * f.scale * fbm(x, z, f.scale * 1.7, 2, s + 1);
            wz += f.warp * f.scale * fbm(x, z, f.scale * 1.7, 2, s + 2);
        }
        double h = switch (f.shape) {
            case "downs" -> downs(f, wx, wz, s);
            case "vales" -> vales(f, wx, wz, s);
            case "slopes" -> slopes(f, wx, wz, s);
            case "terraces" -> terraces(f, wx, wz, s);
            case "high_plain" -> highPlain(f, wx, wz, s);
            case "frozen" -> frozen(f, wx, wz, s);
            case "mesas" -> mesas(f, wx, wz, s);
            case "dunes" -> dunes(f, x, z, s);
            case "knolls" -> knolls(f, wx, wz, s);
            case "wetland" -> f.amp * fbm(wx, wz, f.scale, 3, s);
            default -> 0;
        };
        if (f.rugged > 0) h += f.rugged * f.amp * ridged(wx, wz, f.scale / 3, 3, s + 7) * unit(fbm(x, z, f.scale * 2, 2, s + 8));
        if (f.detail > 0) h += f.detail * f.amp * fbm(x, z, f.scale / 6, 2, s + 9);
        if (!f.shape.equals("wetland")) h *= 1 + VARIATION * fbm(x, z, VARIATION_SCALE, 2, s + 11);
        return softCeiling(h + f.lift, f.top + f.lift);
    }

    // broad soft swells with wide shallow lows between them
    private static double downs(Landform f, double x, double z, int s) {
        return f.amp * Math.pow(unit(fbm(x, z, f.scale, 3, s)), 1.6);
    }

    // ridges along the noise's zero lines with long flanks, so most of the land is wide valley floor between them
    private static double vales(Landform f, double x, double z, int s) {
        double ridge = 1 - smooth(0, 0.8, Math.abs(fbm(x, z, f.scale, 3, s)));
        return f.amp * Math.pow(ridge, 1.4) + 0.2 * f.amp * unit(fbm(x, z, f.scale * 0.6, 2, s + 12));
    }

    // rolling ground cut by narrow stream gullies
    private static double slopes(Landform f, double x, double z, int s) {
        double gully = 1 - smooth(0, 0.07, Math.abs(fbm(x, z, f.scale / 2.5, 3, s + 3)));
        return downs(f, x, z, s) - f.gully * gully;
    }

    // hill shoulders broken into flat benches with short risers
    private static double terraces(Landform f, double x, double z, int s) {
        double t = downs(f, x, z, s) / f.step;
        double frac = t - Math.floor(t);
        return f.step * (Math.floor(t) + smooth(0.7, 1, frac));
    }

    // a level raised plain with low rises and thin cracked dips
    private static double highPlain(Landform f, double x, double z, int s) {
        double crack = 1 - smooth(0, 0.035, Math.abs(fbm(x, z, f.scale / 2, 2, s + 4)));
        return f.amp * unit(fbm(x, z, f.scale, 3, s)) - f.crack * crack;
    }

    // flat ground with small frost mounds and shallow hollows
    private static double frozen(Landform f, double x, double z, int s) {
        double mound = Math.max(0, 0.3 - Math.abs(fbm(x, z, f.scale / 5, 2, s + 5))) / 0.3;
        return f.amp * (0.5 * Math.pow(unit(fbm(x, z, f.scale, 3, s)), 2) + 0.5 * mound * mound);
    }

    // flat-topped mesas with steep stepped sides over low broken ground
    private static double mesas(Landform f, double x, double z, int s) {
        double n = fbm(x, z, f.scale, 3, s);
        double top = smooth(0.12, 0.2, n);
        double lower = smooth(-0.05, 0.02, n) * 0.35;
        return f.amp * Math.max(top, lower) + 0.15 * f.amp * unit(fbm(x, z, f.scale / 4, 2, s + 6));
    }

    // long ridges across the wind, bent and broken up by noise
    private static double dunes(Landform f, double x, double z, int s) {
        double a = Math.toRadians(f.wind);
        double along = x * Math.cos(a) + z * Math.sin(a);
        double bend = f.wavelength * 0.7 * fbm(x, z, f.scale, 2, s + 3);
        double wave = 0.5 + 0.5 * Math.sin(2 * Math.PI * (along + bend) / f.wavelength);
        return f.amp * Math.pow(wave, 2.5) * smooth(0.2, 0.8, unit(fbm(x, z, f.scale, 2, s)));
    }

    // steep rounded knolls scattered over low ground
    private static double knolls(Landform f, double x, double z, int s) {
        return f.amp * smooth(0.05, 0.45, fbm(x, z, f.scale, 2, s));
    }

    static double softCeiling(double h, double top) {
        return h <= top ? h : top + (h - top) * CEILING_RATE;
    }

    // layered simplex, roughly -1..1
    static double fbm(double x, double z, double scale, int octaves, int salt) {
        double sum = 0, amp = 1, norm = 0, f = 1 / scale;
        for (int i = 0; i < octaves; i++) {
            sum += amp * SaltedSimplexNoise.noise(x * f, z * f, salt + i * 7919);
            norm += amp;
            amp *= 0.5;
            f *= 2;
        }
        return sum / norm * 1.6;
    }

    // sharp crests where the noise crosses zero, 0..1
    private static double ridged(double x, double z, double scale, int octaves, int salt) {
        double r = 1 - Math.abs(fbm(x, z, scale, octaves, salt));
        return r * r;
    }

    private static double unit(double n) {
        return Math.clamp(0.5 + 0.5 * n, 0, 1);
    }

    private static double smooth(double a, double b, double v) {
        double t = Math.clamp((v - a) / (b - a), 0, 1);
        return t * t * (3 - 2 * t);
    }
}
