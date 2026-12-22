package net.sevenstars.middleearth.features.structureedit.net;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.pool.StructurePool;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockBox;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.structureedit.server.PieceProjections;
import net.sevenstars.middleearth.features.structureedit.server.SessionStore;
import net.sevenstars.middleearth.features.structureedit.server.StructureEditSession;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import com.mojang.serialization.Codec;

// What the builder's client needs from the server, as attachments on the player that are sent to that player only
public class BuilderSync {
    public enum Ground {
        NONE, SOME_POOLS, ALL_POOLS
    }

    public record ShownPiece(Identifier template, BlockBox box, Ground ground) {
        public static final PacketCodec<RegistryByteBuf, ShownPiece> CODEC = PacketCodec.tuple(
                Identifier.PACKET_CODEC, ShownPiece::template,
                BlockBox.PACKET_CODEC, ShownPiece::box,
                PacketCodecs.indexed(index -> Ground.values()[index], Ground::ordinal), ShownPiece::ground,
                ShownPiece::new
        );
    }

    // Created here so loading the class at mod init registers them on both sides
    public static final AttachmentType<Boolean> NO_CLIP = AttachmentRegistry.create(MiddleEarth.id("builder_no_clip"),
            builder -> builder.persistent(Codec.BOOL).copyOnDeath().syncWith(PacketCodecs.BOOLEAN, AttachmentSyncPredicate.targetOnly()));
    // The pieces of the builder's loaded structure in the dimension they are in
    public static final AttachmentType<List<ShownPiece>> PIECES = AttachmentRegistry.create(MiddleEarth.id("builder_pieces"),
            builder -> builder.syncWith(ShownPiece.CODEC.collect(PacketCodecs.toList()), AttachmentSyncPredicate.targetOnly()));

    // On every dimension while the edit tool holds the world still. Not there for a plain /tick freeze
    public static final AttachmentType<Boolean> PAUSED = AttachmentRegistry.create(MiddleEarth.id("structure_edit_paused"),
            builder -> builder.syncWith(PacketCodecs.BOOLEAN, AttachmentSyncPredicate.all()));

    public static void setPaused(MinecraftServer server, boolean paused) {
        for(ServerWorld world : server.getWorlds())
            world.setAttached(PAUSED, paused ? true : null);
    }

    // After the default phase, which copies the old player's attachments over
    private static final Identifier AFTER_COPY = MiddleEarth.id("structure_edit_after_copy");

    public static void register() {
        ServerPlayerEvents.JOIN.register(player -> {
            SessionStore.joined(player);
            refresh(player);
        });
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> refresh(player));
        ServerPlayerEvents.AFTER_RESPAWN.addPhaseOrdering(Event.DEFAULT_PHASE, AFTER_COPY);
        ServerPlayerEvents.AFTER_RESPAWN.register(AFTER_COPY, (old, respawned, alive) -> refresh(respawned));
    }

    public static void refresh(MinecraftServer server, UUID builder) {
        ServerPlayerEntity player = server.getPlayerManager().getPlayer(builder);
        if(player != null)
            refresh(player);
    }

    public static void refreshAll(MinecraftServer server) {
        for(ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            if(SessionStore.of(server).get(player.getUuid()) != null)
                refresh(player);
        }
    }

    public static void refresh(ServerPlayerEntity player) {
        StructureEditSession session = StructureEditSession.ofIn(player.getEntityWorld(), player.getUuid());
        if(session == null) {
            player.removeAttached(PIECES);
            return;
        }
        Map<Identifier, Set<StructurePool.Projection>> projections = PieceProjections.of(player.getEntityWorld().getRegistryManager().getOrThrow(RegistryKeys.TEMPLATE_POOL));
        player.setAttached(PIECES, session.getPieces().stream().map(piece -> {
            Set<StructurePool.Projection> of = projections.getOrDefault(piece.template(), Set.of());
            Ground ground = !of.contains(StructurePool.Projection.TERRAIN_MATCHING) ? Ground.NONE : of.size() > 1 ? Ground.SOME_POOLS : Ground.ALL_POOLS;
            return new ShownPiece(piece.template(), piece.box(), ground);
        }).toList());
    }
}
