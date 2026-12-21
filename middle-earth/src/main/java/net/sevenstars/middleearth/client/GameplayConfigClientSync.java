package net.sevenstars.middleearth.client;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.GameplayConfigME;
import net.sevenstars.middleearth.config.GameplayConfigSync;
import net.sevenstars.middleearth.features.cooking.brew.BrewBlocks;
import net.sevenstars.middleearth.features.cooking.brew.KegBlock;

/** Takes the server's gameplay config on join, and goes back to the local file on leaving a remote server. */
public final class GameplayConfigClientSync {
    private static boolean warned;

    private GameplayConfigClientSync() {
    }

    public static void register() {
        ClientPlayNetworking.registerGlobalReceiver(GameplayConfigSync.Payload.ID, (payload, context) -> {
            if (!GameplayConfigME.fromArray(payload.values())) return;
            // keg sizes are fixed when blocks register, so a different server value can't take effect here
            if (!warned && (capacity(BrewBlocks.KEG) != GameplayConfigME.KEG_SERVINGS || capacity(BrewBlocks.BIG_KEG) != GameplayConfigME.BIG_KEG_SERVINGS)) {
                MiddleEarth.LOGGER.logWarn("Server keg sizes (" + GameplayConfigME.KEG_SERVINGS + "/" + GameplayConfigME.BIG_KEG_SERVINGS
                        + ") differ from this client's; copy kegServings and bigKegServings from the server's config-gameplay and restart.");
                warned = true;
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            warned = false;
            // in single player the server's own values are already the local ones
            if (!client.isIntegratedServerRunning()) GameplayConfigME.reloadLocal();
        });
    }

    private static int capacity(net.minecraft.block.Block block) {
        return block instanceof KegBlock keg ? keg.capacity : -1;
    }
}
