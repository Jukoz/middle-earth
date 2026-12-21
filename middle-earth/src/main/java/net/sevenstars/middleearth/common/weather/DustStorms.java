package net.sevenstars.middleearth.common.weather;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.WeatherConfigME;
import net.sevenstars.middleearth.features.generation.biomes.surface.MapBasedCustomBiome;
import net.sevenstars.middleearth.features.generation.map.MiddleEarthMapRuntime;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Harad's sandstorms and haboobs as walls of dust, a pure function of world time like WeatherFronts, plus storms
 * called by /weather sandstorm|haboob, which the server syncs. Each desert cell may raise one sandstorm and one haboob
 * a day. A storm is a straight wall across the prevailing wind where it rises; its front advances downwind and the dust trails
 * behind it, fading in and out over its life. Only biomes marked dust_storms in the climate data raise them.
 */
public final class DustStorms {
    public enum Kind { SANDSTORM, HABOOB }

    public static final int CELL = 2048;
    public static final long SLOT = 24000;
    private static final long MAX_LIFE = 15000;
    private static final int REACH = 3;
    private static final double WOBBLE = 60, END_FADE = 300, FRONT_RISE = 40;

    /** a wall of dust: the centre of its front at birth, unit direction of travel, and its size */
    public record Storm(Kind kind, double x, double z, double dirX, double dirZ, long born, long life,
                        double length, double depth, float height, float phase) {
        /** where the centre of the front is at this tick */
        public double frontX(long tick) {
            return x + dirX * WeatherConfigME.DUST_STORM_SPEED * (tick - born);
        }

        public double frontZ(long tick) {
            return z + dirZ * WeatherConfigME.DUST_STORM_SPEED * (tick - born);
        }

        /** the two ends of the front's line at this tick, {ax, az, bx, bz}; the body trails `depth` behind it, against dir */
        public double[] ends(long tick) {
            double fx = frontX(tick), fz = frontZ(tick), h = length / 2;
            return new double[]{fx - dirZ * h, fz + dirX * h, fx + dirZ * h, fz - dirX * h};
        }

        /** 0..1 how built up the storm is at this tick, as at() fades it */
        public float strength(long tick) {
            double age = (tick - born) / (double) life;
            return alive(tick) ? (float) (smooth(0, 0.12, age) * (1 - smooth(0.85, 1, age))) : 0;
        }

        public boolean alive(long tick) {
            return tick >= born && tick < born + life;
        }

        /** 0..1 dust at a column: densest just behind the wall, thinning toward the trailing edge */
        public float at(double px, double pz, long tick) {
            if (!alive(tick)) return 0;
            double rx = px - frontX(tick), rz = pz - frontZ(tick);
            double across = -rx * dirZ + rz * dirX;
            double half = length / 2;
            if (Math.abs(across) > half) return 0;
            // the wall bulges and lags along its length
            double along = rx * dirX + rz * dirZ - WOBBLE * Math.sin(across / 300 + phase);
            if (along > FRONT_RISE || along < -depth) return 0;
            double body = along > 0 ? 1 - along / FRONT_RISE : along > -0.6 * depth ? 1 : (depth + along) / (0.4 * depth);
            double ends = smooth(0, END_FADE, half - Math.abs(across));
            double age = (tick - born) / (double) life;
            double fade = smooth(0, 0.12, age) * (1 - smooth(0.85, 1, age));
            return (float) (body * ends * fade);
        }
    }

    private static volatile List<Storm> forced = List.of();
    private static final Map<Long, Boolean> DESERT_CELLS = new ConcurrentHashMap<>();

    private DustStorms() {
    }

    /** {sandstorm 0..1, haboob 0..1} at a column; the map is only read when a wall is overhead */
    public static float[] sample(double x, double z, long tick) {
        float[] out = new float[2];
        for (Storm s : near(x, z, tick)) {
            int k = s.kind.ordinal();
            out[k] = Math.max(out[k], s.at(x, z, tick));
        }
        if ((out[0] > 0 || out[1] > 0) && !desert((int) Math.floor(x), (int) Math.floor(z))) out[0] = out[1] = 0;
        return out;
    }

    /** every storm alive at this tick that may reach (x, z) */
    public static List<Storm> near(double x, double z, long tick) {
        int i = (int) Math.floor(x / CELL), j = (int) Math.floor(z / CELL);
        long k = Math.floorDiv(tick, SLOT);
        List<Storm> c = NEAR.get(new Key(i, j, k));
        if (c == null) {
            c = born(i - REACH, j - REACH, i + REACH, j + REACH, k);
            if (NEAR.size() > 1024) NEAR.clear();
            NEAR.put(new Key(i, j, k), c);
        }
        List<Storm> f = forced;
        if (c.isEmpty() && f.isEmpty()) return List.of();
        List<Storm> out = new ArrayList<>(c.size() + f.size());
        for (Storm s : c) if (s.alive(tick)) out.add(s);
        for (Storm s : f) if (s.alive(tick)) out.add(s);
        return out;
    }

    // storms born in this slot and the one before, cached per query cell: they change only once a slot
    private record Key(int i, int j, long k) {
    }

    private static final Map<Key, List<Storm>> NEAR = new ConcurrentHashMap<>();

    private static List<Storm> born(int i0, int j0, int i1, int j1, long k1) {
        List<Storm> out = new ArrayList<>();
        for (int i = i0; i <= i1; i++)
            for (int j = j0; j <= j1; j++)
                for (long k = k1 - 1; k <= k1; k++)
                    for (Kind kind : Kind.values()) {
                        Storm s = natural(i, j, k, kind);
                        if (s != null) out.add(s);
                    }
        return List.copyOf(out);
    }

    /** every storm alive at this tick born in the cells i0..i1, j0..j1 (cell = floor(block / CELL)), and every forced one:
     * for drawing walls from afar. Call it once a frame or less, not per column */
    public static List<Storm> cells(int i0, int j0, int i1, int j1, long tick) {
        List<Storm> out = new ArrayList<>();
        for (Storm s : born(i0, j0, i1, j1, Math.floorDiv(tick, SLOT))) if (s.alive(tick)) out.add(s);
        for (Storm s : forced) if (s.alive(tick)) out.add(s);
        return out;
    }

    private static Storm natural(int i, int j, long k, Kind kind) {
        long h = hash(i, j, k, kind.ordinal());
        if (unit(h, 0) >= (kind == Kind.HABOOB ? WeatherConfigME.HABOOB_CHANCE : WeatherConfigME.SANDSTORM_CHANCE)) return null;
        double x = (i + unit(h, 1)) * CELL, z = (j + unit(h, 2)) * CELL;
        if (!desertCell(i, j, x, z)) return null;
        long born = k * SLOT + (long) (unit(h, 3) * SLOT);
        return make(kind, x, z, born, (long) (9000 + unit(h, 4) * (MAX_LIFE - 9000)), h);
    }

    private static Storm make(Kind kind, double x, double z, long born, long life, long h) {
        double[] p = Wind.prevailing(x, z, born);
        double len = Math.max(1e-4, Math.hypot(p[0], p[1]));
        boolean haboob = kind == Kind.HABOOB;
        return new Storm(kind, x, z, p[0] / len, p[1] / len, born, life,
                (haboob ? 2500 : 2000) + unit(h, 5) * 3000,
                400 + unit(h, 6) * 600,
                (float) ((haboob ? 250 : 150) + unit(h, 7) * (haboob ? 150 : 100)),
                (float) (unit(h, 8) * Math.PI * 2));
    }

    /** a storm called by /weather: its front starts `lead` blocks upwind of (x, z) */
    public static Storm call(Kind kind, double x, double z, long tick, double lead) {
        long h = hash((int) Math.floor(x), (int) Math.floor(z), tick, kind.ordinal() + 7);
        Storm s = make(kind, x, z, tick, 1, h);
        long life = (long) ((lead + s.depth) / WeatherConfigME.DUST_STORM_SPEED) + 3000;
        return new Storm(kind, x - s.dirX * lead, z - s.dirZ * lead, s.dirX, s.dirZ, tick, life, s.length, s.depth, s.height, s.phase);
    }

    public static List<Storm> forced() {
        return forced;
    }

    public static void setForced(List<Storm> l) {
        forced = List.copyOf(l);
    }

    public static List<Storm> withForced(Storm s, long tick) {
        List<Storm> l = new ArrayList<>();
        for (Storm f : forced) if (f.alive(tick)) l.add(f);
        l.add(s);
        while (l.size() > WeatherConfigME.MAX_CALLED_STORMS) l.remove(0);
        return l;
    }

    /** drops the cached natural storms after the config changes */
    public static void clearCache() {
        NEAR.clear();
        DESERT_CELLS.clear();
    }

    /** does this column's biome raise dust storms (dust_storms in the climate data) */
    public static boolean desert(int x, int z) {
        MapBasedCustomBiome b = MiddleEarthMapRuntime.getInstance().getBiome(x, z);
        return b != null && b.getBiomeKey() != null && ClimateData.of(b.getBiomeKey()).dustStorms();
    }

    private static boolean desertCell(int i, int j, double x, double z) {
        long key = ((long) i << 32) ^ (j & 0xffffffffL);
        Boolean d = DESERT_CELLS.get(key);
        if (d == null) {
            d = desert((int) x, (int) z);
            if (DESERT_CELLS.size() > 4096) DESERT_CELLS.clear();
            DESERT_CELLS.put(key, d);
        }
        return d;
    }

    private static long hash(long i, long j, long k, int salt) {
        long h = i * 0x9E3779B97F4A7C15L ^ j * 0xC2B2AE3D27D4EB4FL ^ k * 0x165667B19E3779F9L ^ (salt + 0x5DD5L) * 0xD6E8FEB86659FD93L;
        h ^= h >>> 31;
        h *= 0x7FB5D329728EA185L;
        return h ^ (h >>> 27);
    }

    private static double unit(long h, int n) {
        long v = h + n * 0x9E3779B97F4A7C15L;
        v = (v ^ (v >>> 30)) * 0xBF58476D1CE4E5B9L;
        v = (v ^ (v >>> 27)) * 0x94D049BB133111EBL;
        v ^= v >>> 31;
        return (v >>> 11) * 0x1.0p-53;
    }

    private static double smooth(double a, double b, double v) {
        double t = Math.max(0, Math.min(1, (v - a) / (b - a)));
        return t * t * (3 - 2 * t);
    }

    /** the storms /weather called, sent to every client */
    public record Payload(List<Storm> storms) implements CustomPayload {
        public static final Id<Payload> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "dust_storms"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.of(Payload::write, Payload::read);

        private void write(RegistryByteBuf buf) {
            buf.writeVarInt(storms.size());
            for (Storm s : storms) {
                buf.writeVarInt(s.kind.ordinal());
                buf.writeDouble(s.x);
                buf.writeDouble(s.z);
                buf.writeDouble(s.dirX);
                buf.writeDouble(s.dirZ);
                buf.writeLong(s.born);
                buf.writeLong(s.life);
                buf.writeDouble(s.length);
                buf.writeDouble(s.depth);
                buf.writeFloat(s.height);
                buf.writeFloat(s.phase);
            }
        }

        private static Payload read(RegistryByteBuf buf) {
            int n = buf.readVarInt();
            List<Storm> l = new ArrayList<>();
            for (int i = 0; i < n; i++) l.add(new Storm(Kind.values()[buf.readVarInt()], buf.readDouble(), buf.readDouble(),
                    buf.readDouble(), buf.readDouble(), buf.readLong(), buf.readLong(), buf.readDouble(), buf.readDouble(),
                    buf.readFloat(), buf.readFloat()));
            return new Payload(List.copyOf(l));
        }

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}
