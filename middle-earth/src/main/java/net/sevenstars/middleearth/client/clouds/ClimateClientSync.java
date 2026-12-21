package net.sevenstars.middleearth.client.clouds;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.sevenstars.middleearth.common.weather.ClimateData;
import net.sevenstars.middleearth.common.weather.WeatherSetup;

/** Takes the server's weather config and climate data on join, and drops them again on leaving a remote server. */
public final class ClimateClientSync {
    private ClimateClientSync() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(ClimateData.Payload.ID, (payload, context) -> {
            ClimateData.receive(payload);
            var handler = context.client().getNetworkHandler();
            if (handler != null) WeatherSetup.collectBiomes(handler.getRegistryManager());
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            // in single player the server's own values are already the local ones
            if (!client.isIntegratedServerRunning()) ClimateData.resetClient();
        });
    }
}
