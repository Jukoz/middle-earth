package net.sevenstars.middleearth.network.packets.client2server;

import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.api.network.contexts.ServerPacketContext;
import net.sevenstars.api.network.packets.ClientToServerPacket;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.item.items.StarlightPhialItem;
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

    private void confirm(ServerPlayerEntity player) {
        if(PlayerDataService.playerPassedOnboarding(player) && !FactionUtil.canReset(player)) {
            MiddleEarth.LOGGER.logWarn("PacketConfirmOnboarding::<%s> already has a faction and resets are off".formatted(player.getName().getString()));
            return;
        }

        World world = player.getEntityWorld();
        Faction faction;
        try {
            faction = FactionLookup.getFactionById(world, factionId);
        } catch (FactionIdentifierException e) {
            MiddleEarth.LOGGER.logWarn("PacketConfirmOnboarding::Unknown faction <%s>".formatted(factionId));
            return;
        }
        SpawnData spawn = faction.getSpawnData().findSpawn(spawnId);
        if(spawn == null) {
            MiddleEarth.LOGGER.logWarn("PacketConfirmOnboarding::Unknown spawn <%s> for faction <%s>".formatted(spawnId, factionId));
            return;
        }
        Race race = raceId.map(id -> RaceLookup.getRace(world, id)).orElse(null);
        if(raceId.isPresent() && race == null) {
            MiddleEarth.LOGGER.logWarn("PacketConfirmOnboarding::Unknown race <%s>".formatted(raceId.get()));
            return;
        }

        boolean sameFaction = FactionUtil.isInFaction(player, faction);
        // Another race or faction uses up the reset an operator allowed
        if(!sameFaction || (race != null && race != PlayerDataService.getPlayerRace(player, world)))
            FactionUtil.revokeReset(player);

        // Before joining, so the faction's join commands run in Middle-earth
        DimensionRegistryME.teleportToSpawn(player, spawn.getBlockPos(), false);

        if(race != null)
            RaceUtil.updateRace(player, race);

        if(sameFaction) {
            PlayerDataService.setNewFactionInformation(player, world, factionId, spawnId);
            // Joining would have sent this title itself
            FactionUtil.sendOnFactionJoinMessage(player);
            return;
        }

        try {
            FactionUtil.updateFaction(player, faction, spawnId);
            if(!player.isCreative() && player.getMainHandStack().getItem() instanceof StarlightPhialItem)
                player.getStackInHand(Hand.MAIN_HAND).decrement(1);
        } catch (Exception e) {
            MiddleEarth.LOGGER.logError("PacketConfirmOnboarding::Couldn't join faction <%s>".formatted(factionId), e);
        }
    }
}
