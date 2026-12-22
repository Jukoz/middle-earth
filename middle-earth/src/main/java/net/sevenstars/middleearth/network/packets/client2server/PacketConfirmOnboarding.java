package net.sevenstars.middleearth.network.packets.client2server;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;

public class PacketConfirmOnboarding extends ClientToServerPacket<PacketConfirmOnboarding> {
    public static final Id<PacketConfirmOnboarding> ID = new Id<>(MiddleEarth.id("packet_confirm_onboarding"));
    public static final PacketCodec<RegistryByteBuf, PacketConfirmOnboarding> CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, p -> p.raceId,
            Identifier.PACKET_CODEC, p -> p.factionId,
            Identifier.PACKET_CODEC, p -> p.spawnId,
            PacketConfirmOnboarding::new
    );

    private final Identifier raceId;
    private final Identifier factionId;
    private final Identifier spawnId;

    public PacketConfirmOnboarding(Identifier raceId, Identifier factionId, Identifier spawnId) {
        this.raceId = raceId;
        this.factionId = factionId;
        this.spawnId = spawnId;
    }

    @Override
    public Id<PacketConfirmOnboarding> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketConfirmOnboarding> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        ServerPlayerEntity player = context.player();
        player.getEntityWorld().getServer().execute(() -> {
            try {
                FactionUtil.confirmOnboarding(player, raceId, factionId, spawnId);
            } catch (Exception e) {
                MiddleEarth.LOGGER.logError("PacketConfirmOnboarding::Couldn't onboard the player.", e);
            }
        });
    }
}
