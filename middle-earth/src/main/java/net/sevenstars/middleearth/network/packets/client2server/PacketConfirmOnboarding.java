package net.sevenstars.middleearth.network.packets.client2server;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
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

import java.util.List;
import java.util.Optional;

public class PacketConfirmOnboarding extends ClientToServerPacket<PacketConfirmOnboarding>
{
    public static final Id<PacketConfirmOnboarding> ID = new Id<>(Identifier.of(MiddleEarth.MOD_ID, "packet_confirm_onboarding"));

    public static final PacketCodec<RegistryByteBuf, PacketConfirmOnboarding> CODEC = PacketCodec.tuple(
            Identifier.PACKET_CODEC, p -> p.factionId,
            Identifier.PACKET_CODEC, p -> p.spawnId,
            PacketCodecs.optional(Identifier.PACKET_CODEC), p -> p.raceId,
            PacketConfirmOnboarding::new
    );

    private final Identifier factionId;
    private final Identifier spawnId;
    // Empty when none of the faction's npcs have a race
    private final Optional<Identifier> raceId;

    public PacketConfirmOnboarding(Identifier factionId, Identifier spawnId, Optional<Identifier> raceId){
        this.factionId = factionId;
        this.spawnId = spawnId;
        this.raceId = raceId;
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
        player.getEntityWorld().getServer().execute(() -> confirm(player));
    }

    private void refuse(ServerPlayerEntity player, String key, String reason) {
        MiddleEarth.LOGGER.logWarn("PacketConfirmOnboarding::" + reason);
        player.sendMessage(Text.translatable("event.%s.onboarding.refused.%s".formatted(MiddleEarth.MOD_ID, key)));
        // Their screen is still up and unlocks when it's sent again
        if(DimensionRegistryME.isInLimbo(player.getEntityWorld()))
            PacketForceOnboardingScreen.send(player);
    }

    private void confirm(ServerPlayerEntity player) {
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
        if(raceId.isPresent() && race == null) {
            refuse(player, "unavailable", "Unknown race <%s>".formatted(raceId.get()));
            return;
        }

        List<Race> races = faction.getRaces(world);
        boolean allowed = race == null ? races.isEmpty() : races.contains(race);
        if(!allowed) {
            refuse(player, "unavailable", "Race <%s> isn't in faction <%s>".formatted(raceId.orElse(null), factionId));
            return;
        }

        boolean sameFaction = FactionUtil.isInFaction(player, faction);
        boolean unchanged = sameFaction && spawn.equals(PlayerDataService.getPlayerSpawnData(player, world))
                && (race == null || race.equals(PlayerDataService.getPlayerRace(player, world)));
        FactionUtil.revokeReset(player);

        // Before joining, so the faction's join commands run in Middle-earth
        FactionUtil.teleportToSpawn(player, spawn.getBlockPos());
        // Same as Continue, no healing and the phial is kept
        if(unchanged) return;

        if(race != null)
            RaceUtil.updateRace(player, race);
        if(sameFaction)
            PlayerDataService.setNewFactionInformation(player, world, factionId, spawnId);
        else
            FactionUtil.switchFaction(player, faction, spawnId);
        StarlightPhialItem.consumeHeld(player);
    }
}
