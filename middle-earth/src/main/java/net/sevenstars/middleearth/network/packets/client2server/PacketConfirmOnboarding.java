package net.sevenstars.middleearth.network.packets.client2server;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.exceptions.SpawnIdentifierException;
import net.sevenstars.middleearth.item.items.StarlightPhialItem;
import net.sevenstars.middleearth.network.packets.server2client.PacketForceOnboardingScreen;
import net.sevenstars.middleearth.resources.datas.factions.Faction;
import net.sevenstars.middleearth.resources.datas.factions.FactionLookup;
import net.sevenstars.middleearth.resources.datas.factions.FactionUtil;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceLookup;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;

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
        if(PlayerDataService.playerPassedOnboarding(player) && !FactionUtil.canReset(player)) {
            refuse(player, "<%s> already has a faction and resets are off".formatted(player.getName().getString()));
            return;
        }

        World world = player.getEntityWorld();
        Faction faction;
        try {
            faction = FactionLookup.getFactionById(world, factionId);
        } catch (FactionIdentifierException e) {
            refuse(player, "Unknown faction <%s>".formatted(factionId));
            return;
        }
        SpawnData spawn = faction.getSpawnData().findSpawn(spawnId);
        if(spawn == null) {
            refuse(player, "Unknown spawn <%s> for faction <%s>".formatted(spawnId, factionId));
            return;
        }
        Race race = raceId.map(id -> RaceLookup.getRace(world, id)).orElse(null);
        if(raceId.isPresent() && race == null) {
            refuse(player, "Unknown race <%s>".formatted(raceId.get()));
            return;
        }

        boolean sameFaction = FactionUtil.isInFaction(player, faction);
        // Another race uses up the reset an operator allowed, like joining does
        if(race != null && race != PlayerDataService.getPlayerRace(player))
            FactionUtil.revokeReset(player);

        // Before joining, so the faction's join commands run in Middle-earth
        DimensionRegistryME.teleportToSpawn(player, spawn.getBlockPos());

        if(race != null)
            RaceUtil.updateRace(player, race);

        if(sameFaction) {
            PlayerDataService.setNewFactionInformation(player, factionId, spawnId);
            return;
        }

        try {
            FactionUtil.joinFaction(player, faction, spawnId);
            StarlightPhialItem.consumeHeld(player);
        } catch (SpawnIdentifierException e) {
            MiddleEarth.LOGGER.logError("PacketConfirmOnboarding::Couldn't join faction <%s>".formatted(factionId), e);
        }
    }

    private void refuse(ServerPlayerEntity player, String reason) {
        MiddleEarth.LOGGER.logWarn("PacketConfirmOnboarding::" + reason);
        // Their screen is still up and unlocks when it's sent again
        if(DimensionRegistryME.isInLimbo(player.getEntityWorld()))
            PacketForceOnboardingScreen.send(player);
    }
}
