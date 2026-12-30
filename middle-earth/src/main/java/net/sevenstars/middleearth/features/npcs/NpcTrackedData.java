package net.sevenstars.middleearth.features.npcs;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricTrackedDataRegistry;
import net.minecraft.entity.data.TrackedDataHandler;
import net.minecraft.network.codec.PacketCodecs;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.Optional;

public class NpcTrackedData {
    public static final TrackedDataHandler<Optional<NpcIdentity>> NPC_IDENTITY = TrackedDataHandler.create(PacketCodecs.optional(NpcIdentity.PACKET_CODEC));

    static {
        FabricTrackedDataRegistry.register(MiddleEarth.id("npc_identity"), NPC_IDENTITY);
    }
}
