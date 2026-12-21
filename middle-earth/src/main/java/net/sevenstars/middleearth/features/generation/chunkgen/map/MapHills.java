package net.sevenstars.middleearth.features.generation.chunkgen.map;

import net.sevenstars.middleearth.features.generation.chunkgen.MiddleEarthChunkGenerator;
import net.sevenstars.middleearth.features.generation.noise.SaltedSimplexNoise;

import java.util.HashMap;
import java.util.Map;

// Named hills set by hand on top of the map height. Positions in initial map pixels, sizes in blocks.
public final class MapHills {
    private static final int CELL = 512;
    private static final float WOBBLE = 0.12f;
    private static final double WOBBLE_SCALE = 48;
    private static final int WOBBLE_SALT = 0x7f4a7c15;
    private static final int CRAG_SALT = 0x2c1b3a59;
    private static final double CRAG_SCALE = 22;

    // plateau: flat share of the radius. sharpness above 1 gives steep crowns, below 1 round domes.
    // stretch lengthens along an angle (degrees from east, clockwise). level flattens the top.
    private static final class Hill {
        final float x;
        final float z;
        final float radius;
        final float height;
        float plateau;
        float sharpness = 1;
        float stretch = 1;
        float cos = 1;
        float sin;
        float level;
        boolean island; // skips the river fade
        // footprint lobes (share of the radius), crags on the flanks (share of the height), and one steeper side
        float lobes = 0.16f;
        float rough = 0.07f;
        float wobble = WOBBLE; // radius noise; on tall flanks it reads as vertical flutes, so cliffs turn it off
        boolean merge; // merged hills take the highest of the group instead of adding up, so parts of one landmark join
        float scarp;
        float scarpCos = 1;
        float scarpSin;
        final PerSeedHeight centreBase;

        Hill(float mapX, float mapZ, float radius, float height) {
            this.x = mapX * MiddleEarthChunkGenerator.mapMultiplier;
            this.z = mapZ * MiddleEarthChunkGenerator.mapMultiplier;
            this.radius = radius;
            this.height = height;
            this.centreBase = new PerSeedHeight(() -> MiddleEarthHeightMap.getUnraisedHeight((int) this.x, (int) this.z));
        }

        Hill plateau(float plateau) { this.plateau = plateau; return this; }
        Hill sharpness(float sharpness) { this.sharpness = sharpness; return this; }
        Hill level(float level) { this.level = level; return this; }
        Hill island() { this.island = true; return this; }
        Hill lobes(float lobes) { this.lobes = lobes; return this; }
        Hill rough(float rough) { this.rough = rough; return this; }
        Hill wobble(float wobble) { this.wobble = wobble; return this; }
        Hill merge() { this.merge = true; return this; }

        // the side facing this angle (degrees from east, clockwise) falls away `strength` times faster
        Hill scarp(float strength, float degrees) {
            this.scarp = strength;
            this.scarpCos = (float) Math.cos(Math.toRadians(degrees));
            this.scarpSin = (float) Math.sin(Math.toRadians(degrees));
            return this;
        }

        Hill stretch(float stretch, float degrees) {
            this.stretch = stretch;
            this.cos = (float) Math.cos(Math.toRadians(degrees));
            this.sin = (float) Math.sin(Math.toRadians(degrees));
            return this;
        }
    }

    private static final Map<Long, Hill[]> BY_CELL = new HashMap<>();

    static {
        // Heights at ~5 m a block, "vista first": each sized to read from where it is seen in the books and films.
        // THE SHIRE
        add(new Hill(930, 882, 75, 30).sharpness(1.15f).stretch(1.25f, 10).scarp(0.35f, 270)); // the Hill, Bag End; Bagshot Row under its steep south-west face
        add(new Hill(922, 930, 80, 26).sharpness(1.05f).stretch(1.2f, 75)); // Great Smials, Tuckborough
        add(new Hill(966, 876, 60, 28).sharpness(1.6f).rough(0.18f)); // Hills of Scary, with the quarry
        add(new Hill(974, 868, 55, 24).sharpness(1.6f).rough(0.18f));
        add(new Hill(958, 868, 50, 20).sharpness(1.6f).rough(0.16f));
        add(new Hill(1003, 960, 60, 22).sharpness(1.1f).stretch(1.5f, 90).scarp(0.6f, 180)); // Buck Hill, Brandy Hall, steep to the river

        // EMYN BERAID, a ridge of three, Elostirion the tallest and westernmost, its tower seeing the Sea
        add(new Hill(776, 898, 110, 46).sharpness(1.5f).plateau(0.08f).level(0.6f).stretch(1.4f, 20));
        add(new Hill(786, 905, 100, 36).sharpness(1.35f).stretch(1.5f, 25));
        add(new Hill(796, 911, 90, 30).sharpness(1.3f).stretch(1.5f, 25));

        // BREE-LAND
        add(new Hill(1085, 900, 140, 32).sharpness(1.2f).stretch(1.4f, 20).scarp(0.7f, 0)); // Bree-hill, gentle west to Bree, steep east over Combe
        add(new Hill(1046, 940, 40, 10).sharpness(0.9f)); // Tom Bombadil's knoll

        // WEATHER HILLS, a long crested ridge running north, Weathertop standing a little apart at its south end above the Road.
        // Weathertop stays at 1166, 906 (not Mountains.java's 1211, 922): the south end of the chain, the Road passing south of it
        // and the Midgewater between it and Bree, as on Tolkien's map and the Atlas; 1211, 922 is ~45 px east, past the hills
        add(new Hill(1166, 906, 150, 76).sharpness(2.1f).plateau(0.12f).level(1).rough(0.12f).lobes(0.1f)); // Weathertop, Amon Sûl, level crown for the ring
        add(new Hill(1160, 887, 150, 42).sharpness(1.6f).stretch(2.2f, 100).rough(0.16f));
        add(new Hill(1156, 870, 160, 50).sharpness(1.6f).stretch(2.3f, 95).rough(0.16f));
        add(new Hill(1151, 852, 150, 44).sharpness(1.6f).stretch(2.2f, 105).rough(0.16f));
        add(new Hill(1146, 834, 140, 38).sharpness(1.5f).stretch(2.0f, 100).rough(0.16f));

        // NEN HITHOEL
        add(new Hill(1792, 1585, 130, 70).sharpness(1.5f).plateau(0.12f).level(1).rough(0.12f)); // Amon Hen
        add(new Hill(1823, 1582, 130, 70).sharpness(1.5f).plateau(0.12f).level(1).rough(0.12f)); // Amon Lhaw
        add(new Hill(1812, 1596, 40, 46).sharpness(2.4f).island().rough(0.15f)); // Tol Brandir

        add(new Hill(1614, 1215, 55, 16).sharpness(0.9f).plateau(0.2f).level(0.8f).lobes(0.05f).rough(0)); // Cerin Amroth, a green mound

        // ROHAN
        add(new Hill(1516, 1589, 70, 32).sharpness(1.7f).plateau(0.25f).level(1).stretch(1.35f, 135).scarp(0.4f, 315).rough(0.1f)); // Edoras on its green hill
        add(new Hill(1600, 1660, 90, 22).sharpness(1.3f).plateau(0.2f).level(1)); // Aldburg
        add(new Hill(1398, 1497, 110, 36).sharpness(1.3f).rough(0.14f)); // Dol Baran
        for (int i = 0; i < 4; i++) { // the Barrowfield, two rows of mounds beside the road out of Edoras
            add(new Hill(1520.2f + i * 0.55f, 1586.6f - i * 0.3f, 7, 4).sharpness(0.6f).lobes(0).rough(0));
            add(new Hill(1520.8f + i * 0.55f, 1587.6f - i * 0.3f, 7, 4).sharpness(0.6f).lobes(0).rough(0));
        }

        // THE BEACONS, from the Rohan border east to Minas Tirith
        add(new Hill(1745, 1715, 170, 70).sharpness(1.5f).plateau(0.06f).rough(0.12f)); // Halifirien
        add(new Hill(1770, 1728, 100, 38).sharpness(1.4f).rough(0.12f)); // Calenhad
        add(new Hill(1805, 1745, 120, 58).sharpness(2.0f).rough(0.14f)); // Min-Rimmon
        add(new Hill(1840, 1750, 100, 34).sharpness(1.4f).rough(0.12f)); // Erelas
        add(new Hill(1870, 1755, 130, 50).sharpness(1.6f).stretch(1.6f, 0).rough(0.12f)); // Nardol
        add(new Hill(1893, 1758, 100, 54).sharpness(2.2f).rough(0.14f)); // Eilenach
        add(new Hill(1912, 1752, 120, 46).sharpness(1.8f).rough(0.12f)); // Amon Dîn

        // GONDOR
        // Minas Tirith: no hand-made hill; the base map's painted shoulder of Mindolluin carries the city
        add(new Hill(1515, 1722, 90, 30).sharpness(1.4f).plateau(0.15f).level(1)); // Hill of Erech
        add(new Hill(1975, 1820, 130, 36).sharpness(1.3f)); // Emyn Arnen
        add(new Hill(1986, 1832, 110, 30).sharpness(1.3f));
        add(new Hill(1972, 1836, 100, 26).sharpness(1.3f));
    }

    private MapHills() {
    }

    private static void add(Hill hill) {
        int reach = (int) Math.ceil(hill.radius * Math.max(1, hill.stretch) * (1 + hill.wobble + hill.lobes));
        for (int cx = Math.floorDiv((int) hill.x - reach, CELL); cx <= Math.floorDiv((int) hill.x + reach, CELL); cx++) {
            for (int cz = Math.floorDiv((int) hill.z - reach, CELL); cz <= Math.floorDiv((int) hill.z + reach, CELL); cz++) {
                BY_CELL.merge(key(cx, cz), new Hill[]{hill}, (a, b) -> {
                    Hill[] joined = new Hill[a.length + 1];
                    System.arraycopy(a, 0, joined, 0, a.length);
                    joined[a.length] = b[0];
                    return joined;
                });
            }
        }
    }

    private static long key(int cx, int cz) {
        return ((long) cx << 32) | (cz & 0xFFFFFFFFL);
    }

    static float raise(int x, int z, float height) {
        Hill[] hills = BY_CELL.get(key(Math.floorDiv(x, CELL), Math.floorDiv(z, CELL)));
        if (hills == null) return height;
        float base = height;
        float river = Float.NaN;
        float merged = 0;
        for (Hill hill : hills) {
            float dx = x - hill.x;
            float dz = z - hill.z;
            float along = (dx * hill.cos + dz * hill.sin) / hill.stretch;
            float across = -dx * hill.sin + dz * hill.cos;
            float distance = (float) Math.sqrt(along * along + across * across) / hill.radius;
            if (distance >= 1 + hill.wobble + hill.lobes) continue;
            if (hill.wobble > 0) distance *= 1 + hill.wobble * (float) SaltedSimplexNoise.noise(x / WOBBLE_SCALE, z / WOBBLE_SCALE, WOBBLE_SALT);
            if (hill.lobes > 0) {
                // spurs and re-entrants, so no named hill is a round bowl turned over
                double a = Math.atan2(across, along), ph = hill.x * 0.013 + hill.z * 0.007;
                distance *= 1 - hill.lobes * (float) (0.6 * Math.sin(3 * a + ph) + 0.4 * Math.sin(5 * a + ph * 2.3));
            }
            if (hill.scarp > 0) {
                float facing = (dx * hill.scarpCos + dz * hill.scarpSin) / (float) Math.max(1e-3, Math.sqrt(dx * dx + dz * dz));
                if (facing > 0) distance *= 1 + hill.scarp * facing;
            }
            if (distance >= 1) continue;

            float u = Math.max(0, (distance - hill.plateau) / (1 - hill.plateau));
            float s = 1 - u;
            float profile = (float) Math.pow(s * s * (3 - 2 * s), hill.sharpness);
            if (!hill.island) {
                if (Float.isNaN(river)) river = MiddleEarthHeightMap.riverDepth(x, z);
                profile *= MiddleEarthHeightMap.riverFade(river);
                if (profile <= 0) continue;
            }
            float raised = hill.height;
            if (hill.level > 0) raised += hill.level * (hill.centreBase.get() - base);
            if (hill.rough > 0) {
                // crags and gullies on the flanks, none on the crown or out at the foot
                float flank = 4 * profile * (1 - profile);
                float crag = 1 - 2 * Math.abs((float) SaltedSimplexNoise.noise(x / CRAG_SCALE, z / CRAG_SCALE, CRAG_SALT));
                profile += hill.rough * flank * crag;
            }
            if (hill.merge) merged = Math.max(merged, profile * raised);
            else height += profile * raised;
        }
        return height + merged;
    }
}
