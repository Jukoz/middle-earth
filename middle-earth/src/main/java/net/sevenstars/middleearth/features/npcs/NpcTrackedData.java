package net.sevenstars.middleearth.features.npcs;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricTrackedDataRegistry;
import net.minecraft.entity.data.TrackedDataHandler;
import net.minecraft.network.codec.PacketCodecs;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.Optional;

public class NpcTrackedData {
    public static final TrackedDataHandler<Optional<NpcIdentity>> NPC_IDENTITY = register("npc_identity", TrackedDataHandler.create(PacketCodecs.optional(NpcIdentity.PACKET_CODEC)));
    public static final TrackedDataHandler<Optional<NpcTextureData>> NPC_TEXTURE_DATA = register("npc_texture_data", TrackedDataHandler.create(PacketCodecs.optional(NpcTextureData.PACKET_CODEC)));

    private static <T> TrackedDataHandler<T> register(String name, TrackedDataHandler<T> handler) {
        FabricTrackedDataRegistry.register(MiddleEarth.id(name), handler);
        return handler;
    }
}
