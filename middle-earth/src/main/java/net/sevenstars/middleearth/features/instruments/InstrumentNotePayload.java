package net.sevenstars.middleearth.features.instruments;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * One note played on the note screen. The player already hears it; the server checks they still hold that
 * instrument and plays it at their position for everyone else in range.
 */
public record InstrumentNotePayload(int kind, int note) implements CustomPayload {
    public static final Id<InstrumentNotePayload> ID = new Id<>(MiddleEarth.id("instrument_note"));
    public static final PacketCodec<RegistryByteBuf, InstrumentNotePayload> CODEC = PacketCodec.tuple(
        PacketCodecs.VAR_INT, InstrumentNotePayload::kind,
        PacketCodecs.VAR_INT, InstrumentNotePayload::note,
        InstrumentNotePayload::new);

    /** Most notes a player may sound per second; a token bucket allows short fast runs up to this many. */
    private static final float NOTES_PER_SECOND = 16f;
    private static final Map<UUID, Bucket> BUCKETS = new HashMap<>();

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public static void register() {
        PayloadTypeRegistry.playC2S().register(ID, CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ID, (payload, context) -> receive(context.player(), payload));
        net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register(
            (handler, server) -> BUCKETS.remove(handler.player.getUuid()));
    }

    private static void receive(ServerPlayerEntity player, InstrumentNotePayload payload) {
        if (payload.kind() < 0 || payload.kind() >= InstrumentKind.values().length) return;
        InstrumentKind kind = InstrumentKind.values()[payload.kind()];
        if (payload.note() < 0 || payload.note() >= kind.noteCount()) return;
        if (!holds(player, kind) || !takeToken(player)) return;
        player.getEntityWorld().playSound(player, player.getX(), player.getEyeY() - 0.2, player.getZ(),
            kind.sound(payload.note()), SoundCategory.RECORDS, 1.0f, 1.0f);
    }

    private static boolean holds(ServerPlayerEntity player, InstrumentKind kind) {
        for (Hand hand : Hand.values()) {
            if (player.getStackInHand(hand).getItem() instanceof InstrumentItem item && item.kind() == kind) return true;
        }
        return false;
    }

    // receivers run on the server thread, so the buckets need no locking
    private static boolean takeToken(ServerPlayerEntity player) {
        Bucket bucket = BUCKETS.computeIfAbsent(player.getUuid(), id -> new Bucket());
        long now = System.nanoTime();
        bucket.tokens = Math.min(NOTES_PER_SECOND, bucket.tokens + (now - bucket.lastNanos) / 1e9f * NOTES_PER_SECOND);
        bucket.lastNanos = now;
        if (bucket.tokens < 1f) return false;
        bucket.tokens -= 1f;
        return true;
    }

    private static final class Bucket {
        float tokens = NOTES_PER_SECOND;
        long lastNanos = System.nanoTime();
    }
}
