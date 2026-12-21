package net.sevenstars.middleearth.common.weather;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Test levers set by /weather on the server and sent to every client, so both sides' climate agree: a forced kind of
 * precipitation, a forced or nudged temperature, wind strength, how often fronts form, and fronts placed by hand.
 */
public record WeatherOverrides(@Nullable Climate.Precip precip, @Nullable Float forcedTemperature, float offset,
                               float windScale, float frontRate, List<Placed> placed) {
    public static final WeatherOverrides NONE = new WeatherOverrides(null, null, 0, 1, 1, List.of());
    private static volatile WeatherOverrides current = NONE;

    /** a front set down by /weather front: born at `born`, centred `lead` blocks upwind of where it was called */
    public record Placed(double x, double z, WeatherFronts.Kind kind, long born) {
    }

    public static WeatherOverrides current() {
        return current;
    }

    public static void set(WeatherOverrides o) {
        current = o;
    }

    public WeatherOverrides withPrecip(@Nullable Climate.Precip p) {
        return new WeatherOverrides(p, forcedTemperature, offset, windScale, frontRate, placed);
    }

    public WeatherOverrides withTemperature(@Nullable Float t) {
        return new WeatherOverrides(precip, t, offset, windScale, frontRate, placed);
    }

    public WeatherOverrides withOffset(float o) {
        return new WeatherOverrides(precip, forcedTemperature, o, windScale, frontRate, placed);
    }

    public WeatherOverrides withWind(float w) {
        return new WeatherOverrides(precip, forcedTemperature, offset, w, frontRate, placed);
    }

    public WeatherOverrides withFrontRate(float r) {
        return new WeatherOverrides(precip, forcedTemperature, offset, windScale, r, placed);
    }

    public WeatherOverrides withPlaced(Placed p) {
        List<Placed> l = new ArrayList<>(placed);
        l.add(p);
        while (l.size() > 4) l.remove(0);
        return new WeatherOverrides(precip, forcedTemperature, offset, windScale, frontRate, List.copyOf(l));
    }

    public record Payload(WeatherOverrides overrides) implements CustomPayload {
        public static final Id<Payload> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "weather_overrides"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.of(Payload::write, Payload::read);

        private void write(RegistryByteBuf buf) {
            WeatherOverrides o = overrides;
            buf.writeVarInt(o.precip == null ? -1 : o.precip.ordinal());
            buf.writeBoolean(o.forcedTemperature != null);
            if (o.forcedTemperature != null) buf.writeFloat(o.forcedTemperature);
            buf.writeFloat(o.offset);
            buf.writeFloat(o.windScale);
            buf.writeFloat(o.frontRate);
            buf.writeVarInt(o.placed.size());
            for (Placed p : o.placed) {
                buf.writeDouble(p.x);
                buf.writeDouble(p.z);
                buf.writeVarInt(p.kind.ordinal());
                buf.writeLong(p.born);
            }
        }

        private static Payload read(RegistryByteBuf buf) {
            int pi = buf.readVarInt();
            Float t = buf.readBoolean() ? buf.readFloat() : null;
            float off = buf.readFloat(), wind = buf.readFloat(), rate = buf.readFloat();
            int n = buf.readVarInt();
            List<Placed> l = new ArrayList<>();
            for (int i = 0; i < n; i++) l.add(new Placed(buf.readDouble(), buf.readDouble(), WeatherFronts.Kind.values()[buf.readVarInt()], buf.readLong()));
            return new Payload(new WeatherOverrides(pi < 0 ? null : Climate.Precip.values()[pi], t, off, wind, rate, List.copyOf(l)));
        }

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}
