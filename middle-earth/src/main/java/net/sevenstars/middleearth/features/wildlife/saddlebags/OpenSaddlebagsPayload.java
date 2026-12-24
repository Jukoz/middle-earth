package net.sevenstars.middleearth.features.wildlife.saddlebags;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.sevenstars.middleearth.MiddleEarth;

/** Sent by the bags button on a mount's screen: open the saddlebags of the mount with this entity id. */
public record OpenSaddlebagsPayload(int mountId) implements CustomPayload {
    public static final Id<OpenSaddlebagsPayload> ID = new Id<>(MiddleEarth.id("open_saddlebags"));
    public static final PacketCodec<RegistryByteBuf, OpenSaddlebagsPayload> CODEC =
            PacketCodec.tuple(PacketCodecs.VAR_INT, OpenSaddlebagsPayload::mountId, OpenSaddlebagsPayload::new);

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }
}
