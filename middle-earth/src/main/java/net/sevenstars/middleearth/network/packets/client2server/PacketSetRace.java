package net.sevenstars.middleearth.network.packets.client2server;

import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.resources.datas.races.RaceLookup;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Identifier;

public class PacketSetRace extends ClientToServerPacket<PacketSetRace>
{
    public static final Id<PacketSetRace> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_set_race"));

    public static final PacketCodec<RegistryByteBuf, PacketSetRace> CODEC = PacketCodec.tuple(
            PacketCodecs.STRING, p -> p.race,
            PacketSetRace::new
    );

    private final String race;


    public PacketSetRace(String race){
        this.race = race;
    }

    @Override
    public Id<PacketSetRace> getId() {
        return ID;
    }

    @Override
    public PacketCodec<RegistryByteBuf, PacketSetRace> streamCodec() {
        return CODEC;
    }

    @Override
    public void process(ServerPacketContext context) {
        MinecraftServer server = context.player().getEntityWorld().getServer();
        server.execute(() -> {
            try{
                RaceUtil.updateRace(context.player(), RaceLookup.getRace(context.player().getEntityWorld(), MiddleEarth.ofId(race)), true);
                // Onboarding goes on to the customisation screen
                net.sevenstars.middleearth.entity.appearance.PlayerAppearance.allowCustomising(context.player());
            } catch (Exception e){
                MiddleEarth.LOGGER.logError("PacketSetRace::Tried setting race for player.", e);
            }
        });
    }
}