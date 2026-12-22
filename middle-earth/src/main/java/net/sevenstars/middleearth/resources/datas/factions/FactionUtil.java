package net.sevenstars.middleearth.resources.datas.factions;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.dimension.DimensionTypes;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandUtils;
import net.sevenstars.middleearth.exceptions.FactionIdentifierException;
import net.sevenstars.middleearth.exceptions.IdenticalFactionException;
import net.sevenstars.middleearth.exceptions.NoFactionException;
import net.sevenstars.middleearth.exceptions.SpawnIdentifierException;
import net.sevenstars.middleearth.features.titles.TitleDivider;
import net.sevenstars.middleearth.features.titles.TitleMessage;
import net.sevenstars.middleearth.features.titles.TitleTheme;
import net.sevenstars.middleearth.features.titles.network.TitleMessagePacket;
import net.sevenstars.middleearth.item.items.StarlightPhialItem;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnDataHandler;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceLookup;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

public class FactionUtil {


    public static boolean updateFaction(ServerPlayerEntity player, Faction faction, @Nullable Identifier spawnId) throws IdenticalFactionException, SpawnIdentifierException {
        if(!assertUpdateFactionValues(player, faction, spawnId))
            return false;

        Faction previousFaction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        if(faction.equals(previousFaction)) {
            changeSpawn(player, spawnId);
            return true;
        }

        // [REPLACE] Skipped if they had no faction
        sendOnLeaveCommand(player, previousFaction);

        // [JOIN] Add new affiliation data
        if(spawnId == null)
            spawnId = faction.getSpawnData().getDefaultSpawn();
        PlayerDataService.setNewFactionInformation(player, player.getEntityWorld(), faction.getId(), spawnId);
        sendOnJoinCommand(player, faction);

        sendTitle(player, faction, "event.%s.join.faction.title");
        return true;
    }

    // Same faction picked again, so only the spawn can change
    private static void changeSpawn(ServerPlayerEntity player, @Nullable Identifier spawnId) throws IdenticalFactionException {
        SpawnData current = PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld());
        if(spawnId == null || current != null && spawnId.equals(current.getIdentifier()))
            throw new IdenticalFactionException();
        PlayerDataService.setSpawn(player, player.getEntityWorld(), spawnId);
    }

    // Everything is looked up first, so a bad id leaves the player as they were
    public static void confirmOnboarding(ServerPlayerEntity player, Identifier raceId, Identifier factionId, Identifier spawnId) throws FactionIdentifierException, SpawnIdentifierException {
        World world = player.getEntityWorld();
        Faction faction = FactionLookup.getFactionById(world, factionId);
        Race race = RaceLookup.getRace(world, raceId);
        if(race == null)
            throw new IllegalArgumentException("Unknown race " + raceId);
        if(faction.getSpawnData() == null || faction.getSpawnData().findSpawn(spawnId) == null)
            throw new SpawnIdentifierException();

        RaceUtil.updateRace(player, race, true);
        try {
            updateFaction(player, faction, spawnId);
        } catch (IdenticalFactionException ignored) {
            // Kept their faction and spawn, they still go there
        }
        if(!player.isCreative() && player.getMainHandStack().getItem() instanceof StarlightPhialItem)
            player.getMainHandStack().decrement(1);
        if(DimensionRegistryME.isInOverworld(world))
            PlayerDataService.setOrigin(player, world, DimensionTypes.OVERWORLD.getValue(), player.getBlockPos());
        teleportToFactionSpawn(player);
    }

    private static void sendTitle(ServerPlayerEntity player, Faction faction, String subtitleKey) {
        ServerPlayNetworking.send(player, new TitleMessagePacket(new TitleMessage(faction.getFullName(),
                Text.translatable(subtitleKey.formatted(MiddleEarth.MOD_ID)),
                TitleDivider.STAR, TitleTheme.of(faction.getDisposition()))));
    }

    private static boolean assertUpdateFactionValues(ServerPlayerEntity player, Faction faction, Identifier spawnId) throws SpawnIdentifierException {
        // Verify player
        if(player == null) return false;

        // Verify faction
        // Fetch player datas
        Faction previousFaction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());

        if(previousFaction == null)
            return true;

        // Verify spawnId
        if(getSpawnId(faction, spawnId) == null)
            return false;

        return true;
    }

    private static Identifier getSpawnId(Faction faction, Identifier spawnId) throws SpawnIdentifierException {
        SpawnDataHandler spawnDataHandler = faction.getSpawnData();
        if(spawnDataHandler != null){
            if(spawnId == null)
                spawnId = spawnDataHandler.getDefaultSpawn();

            boolean spawnExistInFaction = spawnDataHandler.getAllSpawnIdentifiers().contains(spawnId);

            if(spawnId == null || !spawnExistInFaction){
                throw new SpawnIdentifierException();
            }
        }
        return spawnId;
    }

    private static void sendOnJoinCommand(ServerPlayerEntity player, Faction faction) {
        if(player == null || faction == null) return;

        Optional<List<String>> joinCommand = faction.getJoinCommands();
        if(joinCommand.isEmpty()) return;

        List<String> commands = joinCommand.orElse(null);

        if(commands.isEmpty()) return;
        CommandUtils.sendAllCommands(player, commands);
    }

    private static void sendOnLeaveCommand(ServerPlayerEntity player, Faction previousFaction) {
        if(player == null || previousFaction == null) return;

        Optional<List<String>> leaveCommand = previousFaction.getLeaveCommands();
        if(leaveCommand.isEmpty()) return;

        List<String> commands = leaveCommand.orElse(null);

        if(commands.isEmpty()) return;
        CommandUtils.sendAllCommands(player, commands);
    }

    public static void clearFaction(ServerPlayerEntity player) throws NoFactionException {
        Faction faction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        if(faction == null)
            throw new NoFactionException();
        PlayerDataService.clearPlayerData(player);
        sendOnLeaveCommand(player, faction);
        sendTitle(player, faction, "event.%s.leave.faction.title");
    }

    // Null if they have no faction spawn
    @Nullable
    public static SpawnData teleportToFactionSpawn(ServerPlayerEntity player) {
        SpawnData spawnData = PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld());
        if(spawnData != null)
            DimensionRegistryME.teleportPlayerToMe(player, spawnData.getBlockPos().toCenterPos(), true);
        return spawnData;
    }

    /**
     * Simply used to explore spawn points.
     * @param target player to teleport
     * @param spawnId spawn identifier the player need to teleport to
     * @return if the process was a success or not
     */
    public static boolean forceTeleportToSpawnMiddleEarthId(ServerPlayerEntity target, Identifier spawnId){
        BlockPos spawnBlockPos = null;
        spawnBlockPos = getSpawnBlockPos(target.getEntityWorld(), spawnId);
        if(spawnBlockPos == null)
            return false;
        DimensionRegistryME.teleportPlayerToMe(target, new Vec3d(spawnBlockPos.getX(), spawnBlockPos.getY(), spawnBlockPos.getZ()), false);
        return true;
    }

    public static BlockPos getSpawnBlockPos(World world, Identifier spawnId) {
        BlockPos spawnBlockPos = null;
        for(Faction faction: FactionLookup.getAllFactions(world)){
            SpawnDataHandler spawnDataHandler = faction.getSpawnData();
            if(spawnDataHandler != null)
                spawnBlockPos = spawnDataHandler.getSpawnBlockPos(spawnId);
            if(spawnBlockPos != null) {
                return spawnBlockPos;
            }

            if(faction.getSubFactions() != null){
                for(Identifier subfactionId : faction.getSubFactions()){
                    try {
                        Faction subFaction = null;
                        subFaction = FactionLookup.getFactionById(world, subfactionId);
                        SpawnDataHandler subFacspawnDataHandler = subFaction.getSpawnData();
                        if(subFacspawnDataHandler != null)
                            spawnBlockPos = subFacspawnDataHandler.getSpawnBlockPos(spawnId);
                        if(spawnBlockPos != null) {
                            return spawnBlockPos;
                        }
                    } catch (FactionIdentifierException e) {
                        return null;
                    }
                }
            }
        }
        return  null;
    }
}
