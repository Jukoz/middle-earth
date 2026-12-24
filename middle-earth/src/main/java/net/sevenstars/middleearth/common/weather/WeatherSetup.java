package net.sevenstars.middleearth.common.weather;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.SynchronousResourceReloader;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;

/**
 * Wires the climate in: the synced /weather overrides, the Middle-earth biomes whose temperature the climate
 * replaces, and the test levers added under vanilla's /weather:
 * snow, sleet, freezing_rain, drizzle, blizzard (rain with that kind forced), front cold|warm|storm (a front sent over
 * you), temperature [set °C | reset], wind <scale>, fronts <rate>, auto (clear every lever).
 */
public final class WeatherSetup implements ModInitializer {
    /** the biome objects that are Middle-earth's, on both sides; the climate leaves every other biome alone */
    public static final Set<Biome> ME_BIOMES = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));
    // biomes marked ash_land in the climate data: no rain or snow falls there, ash does
    public static final Set<Biome> ASH_BIOMES = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    // biomes marked never_freezes: their water stays open, however cold the air
    public static final Set<Biome> OPEN_SEA = Collections.synchronizedSet(Collections.newSetFromMap(new IdentityHashMap<>()));

    private static MinecraftServer server;

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(WeatherOverrides.Payload.ID, WeatherOverrides.Payload.CODEC);
        PayloadTypeRegistry.playS2C().register(WeatherClock.Payload.ID, WeatherClock.Payload.CODEC);
        PayloadTypeRegistry.playS2C().register(ClimateData.Payload.ID, ClimateData.Payload.CODEC);
        PayloadTypeRegistry.playS2C().register(SkyData.Payload.ID, SkyData.Payload.CODEC);
        PayloadTypeRegistry.playS2C().register(BiomeFogData.Payload.ID, BiomeFogData.Payload.CODEC);
        ResourceLoader.get(ResourceType.SERVER_DATA).registerReloader(MiddleEarth.id("climate"),
                (SynchronousResourceReloader) ClimateData::load);
        ResourceLoader.get(ResourceType.SERVER_DATA).registerReloader(MiddleEarth.id("sky"),
                (SynchronousResourceReloader) SkyData::load);
        ResourceLoader.get(ResourceType.SERVER_DATA).registerReloader(MiddleEarth.id("fog"),
                (SynchronousResourceReloader) BiomeFogData::load);
        ServerLifecycleEvents.SERVER_STARTING.register(s -> {
            ClimateData.bindTags(s.getRegistryManager());
            SkyData.bindTags(s.getRegistryManager());
            BiomeFogData.bindTags(s.getRegistryManager());
        });
        ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, resources, success) -> {
            ClimateData.bindTags(s.getRegistryManager());
            collectBiomes(s.getRegistryManager());
            ClimateData.syncAll(s);
            SkyData.bindTags(s.getRegistryManager());
            SkyData.syncAll(s);
            BiomeFogData.bindTags(s.getRegistryManager());
            BiomeFogData.syncAll(s);
        });
        ServerLifecycleEvents.SERVER_STARTED.register(s -> {
            server = s;
            collectBiomes(s.getRegistryManager());
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            server = null;
            WeatherOverrides.set(WeatherOverrides.NONE);
            WeatherClock.setServer(null);
        });
        ServerTickEvents.END_WORLD_TICK.register(w -> {
            if (net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME.isInMiddleEarth(w)) Climate.setClock(w.getTime(), w.getTimeOfDay());
        });
        ServerTickEvents.END_SERVER_TICK.register(WeatherSetup::tickClock);
        DesertWeather.register();
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> {
            sender.sendPacket(new WeatherOverrides.Payload(WeatherOverrides.current()));
            ClimateData.send(handler.player);
            SkyData.send(handler.player);
            BiomeFogData.send(handler.player);
            if (WeatherClock.server() != null) sender.sendPacket(new WeatherClock.Payload(WeatherClock.server()));
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(levers()));
    }

    /** set by /weather: the next change of the global weather comes in at the command's faster pace */
    public static volatile boolean commanded;

    /** starts a new phase schedule whenever the global weather's target changes, and tells every player */
    private static void tickClock(MinecraftServer s) {
        ServerWorld w = s.getOverworld();
        if (w == null) return;
        // a /weather command sets the weather within this tick: the flag never outlives it
        boolean byCommand = commanded;
        commanded = false;
        long tick = w.getTime();
        var props = w.getLevelProperties();
        float rain = props.isRaining() ? 1 : 0, thunder = props.isRaining() && props.isThundering() ? 1 : 0;
        WeatherClock c = WeatherClock.server();
        if (c == null) {
            WeatherClock.setServer(WeatherClock.settled(rain, thunder));
            return;
        }
        if (c.toRain() == rain && c.toThunder() == thunder) return;
        Climate.Precip p = WeatherOverrides.current().precip();
        boolean snow = p == Climate.Precip.SNOW || p == Climate.Precip.SLEET || p == Climate.Precip.FREEZING_RAIN;
        WeatherClock n = c.next(tick, rain, thunder, WeatherClock.buildTicks(thunder > 0, snow, byCommand));
        WeatherClock.setServer(n);
        for (ServerPlayerEntity pl : s.getPlayerManager().getPlayerList()) ServerPlayNetworking.send(pl, new WeatherClock.Payload(n));
    }

    /** sorts this side's biome objects into the sets above from the current climate data */
    public static void collectBiomes(DynamicRegistryManager registries) {
        registries.getOptional(RegistryKeys.BIOME).ifPresent(reg -> reg.getEntrySet().forEach(e -> {
            Biome b = e.getValue();
            if (e.getKey().getValue().getNamespace().equals(MiddleEarth.MOD_ID)) ME_BIOMES.add(b);
            ClimateData.Entry c = ClimateData.of(e.getKey());
            if (c.ashLand()) ASH_BIOMES.add(b);
            else ASH_BIOMES.remove(b);
            if (c.neverFreezes()) OPEN_SEA.add(b);
            else OPEN_SEA.remove(b);
        }));
    }

    public static MinecraftServer server() {
        return server;
    }

    private static void apply(WeatherOverrides o) {
        WeatherOverrides.set(o);
        if (server != null) for (ServerPlayerEntity p : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(p, new WeatherOverrides.Payload(o));
        }
    }

    private static LiteralArgumentBuilder<ServerCommandSource> levers() {
        var root = CommandManager.literal("weather").requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK));
        for (Climate.Precip p : new Climate.Precip[]{Climate.Precip.SNOW, Climate.Precip.SLEET, Climate.Precip.FREEZING_RAIN, Climate.Precip.DRIZZLE}) {
            String name = p.name().toLowerCase(Locale.ROOT);
            root.then(CommandManager.literal(name).executes(c -> {
                c.getSource().getWorld().setWeather(0, 12000, true, false);
                apply(WeatherOverrides.current().withPrecip(p));
                c.getSource().sendFeedback(() -> Text.literal("Weather: " + name.replace('_', ' ') + " for 10 minutes"), true);
                return 1;
            }));
        }
        root.then(CommandManager.literal("blizzard").executes(c -> {
            c.getSource().getWorld().setWeather(0, 12000, true, true);
            apply(WeatherOverrides.current().withPrecip(Climate.Precip.SNOW).withWind(3));
            c.getSource().sendFeedback(() -> Text.literal("Weather: blizzard for 10 minutes"), true);
            return 1;
        }));
        var front = CommandManager.literal("front");
        for (WeatherFronts.Kind k : WeatherFronts.Kind.values()) {
            String name = k.name().toLowerCase(Locale.ROOT);
            front.then(CommandManager.literal(name).executes(c -> {
                var pos = c.getSource().getPosition();
                ServerWorld w = c.getSource().getWorld();
                apply(WeatherOverrides.current().withPlaced(new WeatherOverrides.Placed(pos.x, pos.z, k, w.getTime())));
                c.getSource().sendFeedback(() -> Text.literal("A " + name + " front is coming in on the wind: it reaches you in about 6 minutes"), true);
                return 1;
            }));
        }
        root.then(front);
        root.then(CommandManager.literal("temperature")
                .executes(c -> report(c.getSource()))
                .then(CommandManager.literal("set").then(CommandManager.argument("celsius", FloatArgumentType.floatArg(-60, 60)).executes(c -> {
                    ServerCommandSource src = c.getSource();
                    float now = here(src) - WeatherOverrides.current().offset();
                    apply(WeatherOverrides.current().withOffset(FloatArgumentType.getFloat(c, "celsius") - now));
                    return report(src);
                })))
                .then(CommandManager.literal("reset").executes(c -> {
                    apply(WeatherOverrides.current().withOffset(0));
                    return report(c.getSource());
                })));
        root.then(CommandManager.literal("wind").then(CommandManager.argument("scale", FloatArgumentType.floatArg(0, 5)).executes(c -> {
            float s = FloatArgumentType.getFloat(c, "scale");
            apply(WeatherOverrides.current().withWind(s));
            c.getSource().sendFeedback(() -> Text.literal("Wind x" + s), true);
            return 1;
        })));
        root.then(CommandManager.literal("fronts").then(CommandManager.argument("rate", FloatArgumentType.floatArg(0, 1.8f)).executes(c -> {
            float r = FloatArgumentType.getFloat(c, "rate");
            apply(WeatherOverrides.current().withFrontRate(r));
            c.getSource().sendFeedback(() -> Text.literal("Fronts form at x" + r + " the usual rate"), true);
            return 1;
        })));
        root.then(CommandManager.literal("auto").executes(c -> {
            apply(WeatherOverrides.NONE);
            DesertWeather.clearCalled(c.getSource().getServer());
            c.getSource().getWorld().resetWeather();
            c.getSource().sendFeedback(() -> Text.literal("Weather: natural (every lever cleared)"), true);
            return 1;
        }));
        return root;
    }

    private static float here(ServerCommandSource src) {
        return Climate.at(src.getWorld(), BlockPos.ofFloored(src.getPosition()));
    }

    private static int report(ServerCommandSource src) {
        ServerWorld w = src.getWorld();
        var pos = src.getPosition();
        long tick = w.getTime(), tod = w.getTimeOfDay();
        BlockPos bp = BlockPos.ofFloored(pos);
        float feel = Climate.at(w, bp);
        float air = Climate.air(pos.x, pos.y, pos.z, tick, tod);
        float mean = Climate.mean(pos.x, pos.y, pos.z);
        float day = Climate.diurnal(pos.x, pos.y, pos.z, tod);
        float fronts = Climate.frontAnomaly(pos.x, pos.z, tick);
        float fire = Climate.fireWarmth(w, bp);
        Climate.Wind wind = Climate.wind(pos.x, pos.z, tick);
        float rain = w.getRainGradient(1);
        WeatherFronts.Local l = WeatherFronts.at(pos.x, pos.z, tick);
        float wet = Math.max(rain, l.rain());
        Climate.Precip pr = Climate.precipitation(feel, wet, Climate.warmAloft(pos.x, pos.z, tick));
        // wind in m/s at ~20 m a block across, and the compass point it blows from (north is -z)
        double ms = wind.speed() * 20 * 20 / 20.0;
        double from = Math.toDegrees(Math.atan2(-wind.x(), wind.z())) ;
        String[] pts = {"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
        String dir = pts[(int) Math.floorMod(Math.round(from / 45.0), 8)];
        src.sendFeedback(() -> Text.literal(String.format(Locale.ROOT,
                "%s | %.1f°C here (air %.1f: climate %.1f, season %+.1f, day/night %+.1f, fronts %+.1f, lever %+.1f; fire %+.1f%s) | wind %.0f m/s from %s | %s",
                ShireCalendar.date(Math.floorDiv(tod, 24000L)).text(), feel, air, mean, Climate.seasonal(pos.x, pos.z, tod), day, fronts, WeatherOverrides.current().offset(), fire,
                w.isSkyVisible(bp.up()) ? "" : ", sheltered", ms, dir, pr.name().toLowerCase(Locale.ROOT).replace('_', ' '))), false);
        return 1;
    }
}
