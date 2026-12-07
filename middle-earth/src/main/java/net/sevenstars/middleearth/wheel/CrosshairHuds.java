package net.sevenstars.middleearth.wheel;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.network.packets.server2client.PacketCrosshairHud;
import net.sevenstars.middleearth.registries.DynamicRegistriesME;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * The server side of crosshair huds. A player's client asks about what it looks at when that changes and a few times a
 * second after; the fitting hud's source builds the view for that player and it is sent back (an empty view clears it).
 */
public final class CrosshairHuds {
    @FunctionalInterface
    public interface Source {
        @Nullable HudView view(WheelContext context, JsonObject args);
    }

    private static final Map<Identifier, Source> SOURCES = new HashMap<>();
    private static final int REQUEST_TICKS = 4;
    private static final Map<UUID, Integer> LAST_REQUEST = new HashMap<>();

    private CrosshairHuds() {
    }

    public static void registerSource(Identifier id, Source source) {
        SOURCES.put(id, source);
    }

    public static void register() {
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> LAST_REQUEST.remove(handler.getPlayer().getUuid()));
    }

    /** Answers one request per player every REQUEST_TICKS; the rest are dropped. Server thread only. */
    public static void request(ServerPlayerEntity player, WheelTarget target) {
        int now = player.getEntityWorld().getServer().getTicks();
        Integer last = LAST_REQUEST.get(player.getUuid());
        if (last != null && now - last < REQUEST_TICKS && now >= last) {
            return;
        }
        LAST_REQUEST.put(player.getUuid(), now);
        HudView view = view(player, target);
        ServerPlayNetworking.send(player, new PacketCrosshairHud(target, view == null || view.isEmpty() ? null : view));
    }

    private static @Nullable HudView view(ServerPlayerEntity player, WheelTarget target) {
        if (target.kind() == WheelTarget.Kind.HELD) {
            return null;
        }
        WheelContext context = WheelContext.of(player, target);
        CrosshairHud hud = context == null ? null : find(context);
        if (hud == null) {
            return null;
        }
        Source source = SOURCES.get(hud.source().type());
        if (source == null) {
            MiddleEarth.LOGGER.logError("Unknown crosshair hud source " + hud.source().type());
            return null;
        }
        try {
            return source.view(context, hud.source().args());
        } catch (RuntimeException e) {
            MiddleEarth.LOGGER.logError("Crosshair hud source " + hud.source().type() + " failed", e);
            return null;
        }
    }

    private static @Nullable CrosshairHud find(WheelContext context) {
        Registry<CrosshairHud> registry = context.world().getRegistryManager()
            .getOptional(DynamicRegistriesME.CROSSHAIR_HUD).orElse(null);
        if (registry == null) {
            return null;
        }
        CrosshairHud best = null;
        for (CrosshairHud hud : registry) {
            if ((best == null || hud.priority() > best.priority()) && hud.fits(context)) {
                best = hud;
            }
        }
        return best;
    }
}
