package net.sevenstars.middleearth.network.packets.client2server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.network.packets.server2client.PacketForceOnboardingScreen;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.FactionLookup;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceLookup;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

import java.util.List;
import java.util.Optional;

public record PacketConfirmOnboarding(
        Identifier factionId,
        Identifier spawnId,
        // Empty when none of the faction's npcs have a race
        Optional<Identifier> raceId
) implements CustomPayload {
    public static final Id<PacketConfirmOnboarding> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_confirm_onboarding"));

    public static final PacketCodec<RegistryByteBuf, PacketConfirmOnboarding> CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, PacketConfirmOnboarding::factionId,
            Identifier.PACKET_CODEC, PacketConfirmOnboarding::spawnId,
            PacketCodecs.optional(Identifier.PACKET_CODEC), PacketConfirmOnboarding::raceId,
            PacketConfirmOnboarding::new
    );

    @Override
    public Id<PacketConfirmOnboarding> getId() {
        return ID;
    }

    public void process(ServerPlayNetworking.Context context) {
        ServerPlayerEntity player = context.player();
        if(!FactionUtil.canChooseFaction(player)) {
            refuse(player, "not_allowed", "<%s> may not choose a faction now".formatted(player.getName().getString()));
            return;
        }

        World world = player.getEntityWorld();
        Faction faction;
        try {
            faction = FactionLookup.getFactionById(world, factionId);
        } catch (FactionIdentifierException e) {
            refuse(player, "unavailable", "Unknown faction <%s>".formatted(factionId));
            return;
        }
        if(!faction.isJoinable()) {
            refuse(player, "unavailable", "Faction <%s> can't be joined".formatted(factionId));
            return;
        }
        SpawnData spawn = faction.getSpawnData().findSpawn(spawnId);
        if(spawn == null) {
            refuse(player, "unavailable", "Unknown spawn <%s> for faction <%s>".formatted(spawnId, factionId));
            return;
        }
        Race race = raceId.map(id -> RaceLookup.getRace(world, id)).orElse(null);
        List<Race> races = faction.getRaces(world);
        boolean allowed = raceId.isEmpty() ? races.isEmpty() : races.contains(race);
        if(!allowed) {
            refuse(player, "unavailable", "Race <%s> isn't in faction <%s>".formatted(raceId.orElse(null), factionId));
            return;
        }

        FactionUtil.chooseFaction(player, faction, spawn, race);
    }

    private static void refuse(ServerPlayerEntity player, String key, String reason) {
        MiddleEarth.LOGGER.logWarn("PacketConfirmOnboarding::" + reason);
        player.sendMessage(Text.translatable("event.%s.onboarding.refused.%s".formatted(MiddleEarth.MOD_ID, key)));
        // Their screen is still up and unlocks when it's sent again
        if(DimensionRegistryME.isInLimbo(player.getEntityWorld()))
            PacketForceOnboardingScreen.send(player);
    }
}
