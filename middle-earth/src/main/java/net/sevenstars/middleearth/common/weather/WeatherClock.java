package net.sevenstars.middleearth.common.weather;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.WeatherConfigME;

/**
 * The server's weather clock: each change of the global (/weather) weather is a schedule of phases from its
 * start tick, the same on both sides. Coming in, the wind rises first, then the cloud builds, then rain or snow starts
 * and grows to full; going out, the rain stops first, then the cloud clears, then the wind drops. The server sends only
 * the start and target of each change; the client draws the sky from it, and settling snow reads the same values, so
 * nothing lands before its sky has turned.
 */
public record WeatherClock(long start, int build, float cloud0, float storm0, float rain0, float thunder0, float wind0,
                           float toRain, float toThunder) {
    /** snow settles only above this much falling snow; past it, faster the heavier it falls */
    public static final float SETTLE = 0.6f;

    private static volatile WeatherClock server, client;

    /** cloudK, stormK: how far the cloud and storm channels have moved from their old values to the new, 0..1, for
     * the sky to sweep the change in from upwind */
    public record Phase(float cloud, float storm, float rain, float thunder, float wind, float cloudK, float stormK) {
        /** 0..1 chance a snow tick lays snow: none until the fall is properly under way, most in a blizzard */
        public float settle() {
            if (rain < SETTLE) return 0;
            float k = (rain - SETTLE) / (1 - SETTLE);
            return k * (0.45f + 0.55f * thunder);
        }
    }

    /** a settled clock: the weather has stood at this target for a long time */
    public static WeatherClock settled(float rain, float thunder) {
        return new WeatherClock(Long.MIN_VALUE / 4, 1, rain, thunder, rain, thunder, Math.max(rain, thunder), rain, thunder);
    }

    /** cloud build time in ticks: a blizzard's wall comes in in about 25 seconds, a storm in 30, steady rain in 35;
     * a change asked for with /weather comes in twice as fast */
    public static int buildTicks(boolean thunder, boolean snow, boolean commanded) {
        int t = thunder ? (snow ? 20 * 25 : 20 * 30) : 20 * 35;
        return commanded ? t / 2 : t;
    }

    public Phase at(long tick) {
        double e = (tick - start) / (double) build, r = WeatherConfigME.RAIN_FADE_TICKS / (double) build;
        float cloudK = progress(cloud0, toRain, e, 0.1, 1.0, 0.2, 1.3), stormK = progress(storm0, toThunder, e, 0.15, 1.0, 0.2, 1.3);
        float cloud = cloud0 + (toRain - cloud0) * cloudK;
        float storm = storm0 + (toThunder - storm0) * stormK;
        float rain = channel(rain0, toRain, e, 0.7, 1.0 + r, 0, 0.35);
        float thunder = channel(thunder0, toThunder, e, 0.8, 1.0 + r, 0, 0.3);
        float wind = channel(wind0, Math.max(toRain, toThunder), e, 0, 0.35, 0.4, 1.3);
        return new Phase(cloud, storm, rain, thunder, wind, cloudK, stormK);
    }

    /** one value moving from `from` to `to` over its phase window (as fractions of the build time), rising or falling */
    private static float channel(float from, float to, double e, double upA, double upB, double downA, double downB) {
        return from + (to - from) * progress(from, to, e, upA, upB, downA, downB);
    }

    private static float progress(float from, float to, double e, double upA, double upB, double downA, double downB) {
        return (float) (to >= from ? smooth(upA, upB, e) : smooth(downA, downB, e));
    }

    private static double smooth(double a, double b, double x) {
        double k = Math.max(0, Math.min(1, (x - a) / (b - a)));
        return k * k * (3 - 2 * k);
    }

    /** a new change starting now, from wherever the current one has got to */
    public WeatherClock next(long tick, float rain, float thunder, int buildTicks) {
        Phase p = at(tick);
        return new WeatherClock(tick, buildTicks, p.cloud, p.storm, p.rain, p.thunder, p.wind, rain, thunder);
    }

    /** whether any rain or snow is falling at all, by the server's clock */
    public static boolean wet(net.minecraft.world.World world) {
        if (!world.isRaining()) return false;
        WeatherClock c = server;
        return c == null || c.at(world.getTime()).rain() > 0.05f;
    }

    public static WeatherClock server() {
        return server;
    }

    public static void setServer(WeatherClock c) {
        server = c;
    }

    /** the client's copy, or null before the server has sent one */
    public static WeatherClock client() {
        return client;
    }

    public static void setClient(WeatherClock c) {
        client = c;
    }

    public record Payload(WeatherClock clock) implements CustomPayload {
        public static final Id<Payload> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "weather_clock"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.of(Payload::write, Payload::read);

        private void write(RegistryByteBuf buf) {
            WeatherClock c = clock;
            buf.writeLong(c.start);
            buf.writeVarInt(c.build);
            buf.writeFloat(c.cloud0);
            buf.writeFloat(c.storm0);
            buf.writeFloat(c.rain0);
            buf.writeFloat(c.thunder0);
            buf.writeFloat(c.wind0);
            buf.writeFloat(c.toRain);
            buf.writeFloat(c.toThunder);
        }

        private static Payload read(RegistryByteBuf buf) {
            return new Payload(new WeatherClock(buf.readLong(), buf.readVarInt(), buf.readFloat(), buf.readFloat(), buf.readFloat(),
                    buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()));
        }

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}
