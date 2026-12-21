package net.sevenstars.middleearth.client.clouds;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.sevenstars.middleearth.common.weather.Climate;
import net.sevenstars.middleearth.common.weather.WeatherOverrides;
import net.sevenstars.middleearth.common.weather.WeatherSetup;
import net.sevenstars.middleearth.features.generation.dimension.DimensionRegistryME;

/** The client's half of the climate: /weather overrides from the server, its biomes, its clock */
public final class WeatherClientSetup implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClimateClientSync.register();
        ClientPlayNetworking.registerGlobalReceiver(net.sevenstars.middleearth.common.weather.SkyData.Payload.ID,
                (payload, context) -> SkyProfiles.setServer(payload.table()));
        ClientPlayNetworking.registerGlobalReceiver(net.sevenstars.middleearth.common.weather.BiomeFogData.Payload.ID,
                (payload, context) -> FogProfiles.setServer(payload.table()));
        ClientPlayNetworking.registerGlobalReceiver(WeatherOverrides.Payload.ID, (payload, context) -> WeatherOverrides.set(payload.overrides()));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            WeatherSetup.collectBiomes(handler.getRegistryManager());
            FogProfiles.bindFallback(handler.getRegistryManager());
            Climate.warm();
        });
        ClientPlayNetworking.registerGlobalReceiver(net.sevenstars.middleearth.common.weather.WeatherClock.Payload.ID,
                (payload, context) -> net.sevenstars.middleearth.common.weather.WeatherClock.setClient(payload.clock()));
        ClientPlayNetworking.registerGlobalReceiver(net.sevenstars.middleearth.common.weather.DustStorms.Payload.ID,
                (payload, context) -> net.sevenstars.middleearth.common.weather.DustStorms.setForced(payload.storms()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            WeatherOverrides.set(WeatherOverrides.NONE);
            net.sevenstars.middleearth.common.weather.DustStorms.setForced(java.util.List.of());
            net.sevenstars.middleearth.common.weather.WeatherClock.setClient(null);
            SkyProfiles.setServer(null);
            FogProfiles.setServer(null);
        });
        ClientTickEvents.END_WORLD_TICK.register(w -> {
            CalendarDebugEntry.register();
            // in single player the server keeps the clock; a remote client keeps its own
            if (DimensionRegistryME.isInMiddleEarth(w) && net.minecraft.client.MinecraftClient.getInstance().getServer() == null) {
                Climate.setClock(w.getTime(), w.getTimeOfDay());
            }
            if (DimensionRegistryME.isInMiddleEarth(w)) {
                AshFall.tick(w);
                Blizzard.tick(w);
                WeatherCues.tick(w);
            }
        });
    }
}
