package net.sevenstars.middleearth.features.world.player;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.world.save.WorldState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/** Changes for a player that may be offline: applied now if online, otherwise when they next join. */
public final class PendingChanges {
    private static final Map<Identifier, BiConsumer<ServerPlayerEntity, NbtCompound>> HANDLERS = new HashMap<>();

    private PendingChanges() {}

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> drain(handler.getPlayer()));
    }

    public static void handler(Identifier type, BiConsumer<ServerPlayerEntity, NbtCompound> apply) {
        HANDLERS.put(type, apply);
    }

    public static void send(MinecraftServer server, UUID player, Identifier type, NbtCompound data) {
        ServerPlayerEntity online = server.getPlayerManager().getPlayer(player);
        if (online != null)
            apply(online, type, data);
        else
            WorldState.get(server).queue(player, new WorldState.PendingChange(type, data));
    }

    public static void drain(ServerPlayerEntity player) {
        for (WorldState.PendingChange change : WorldState.get(player.getEntityWorld().getServer()).take(player.getUuid()))
            apply(player, change.type(), change.data());
    }

    private static void apply(ServerPlayerEntity player, Identifier type, NbtCompound data) {
        BiConsumer<ServerPlayerEntity, NbtCompound> handler = HANDLERS.get(type);
        if (handler == null)
            MiddleEarth.LOGGER.logWarn("Dropped a pending change of unknown type " + type + " for " + player.getName().getString());
        else
            handler.accept(player, data);
    }
}
