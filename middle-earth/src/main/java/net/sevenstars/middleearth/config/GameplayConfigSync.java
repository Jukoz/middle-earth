package net.sevenstars.middleearth.config;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

/** Sends the server's gameplay config to each player on join and to everyone after a reload or reset. */
public final class GameplayConfigSync {
    private static MinecraftServer server;

    private GameplayConfigSync() {
    }

    public static void register() {
        PayloadTypeRegistry.playS2C().register(Payload.ID, Payload.CODEC);
        ServerLifecycleEvents.SERVER_STARTED.register(s -> server = s);
        ServerLifecycleEvents.SERVER_STOPPED.register(s -> server = null);
        ServerPlayConnectionEvents.JOIN.register((handler, sender, s) -> send(handler.player));
    }

    public static void send(ServerPlayerEntity player) {
        if (ServerPlayNetworking.canSend(player, Payload.ID)) ServerPlayNetworking.send(player, new Payload(GameplayConfigME.toArray()));
    }

    public static void syncAll() {
        MinecraftServer s = server;
        if (s == null) return;
        s.execute(() -> s.getPlayerManager().getPlayerList().forEach(GameplayConfigSync::send));
    }

    public record Payload(int[] values) implements CustomPayload {
        public static final Id<Payload> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "gameplay_config"));
        public static final PacketCodec<RegistryByteBuf, Payload> CODEC = PacketCodec.of(Payload::write, Payload::read);

        private void write(RegistryByteBuf buf) {
            buf.writeVarInt(values.length);
            for (int v : values) buf.writeInt(v);
        }

        private static Payload read(RegistryByteBuf buf) {
            int[] v = new int[buf.readVarInt()];
            for (int i = 0; i < v.length; i++) v[i] = buf.readInt();
            return new Payload(v);
        }

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }
}
