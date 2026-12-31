package net.sevenstars.middleearth.resources.datas.factions;

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandUtils;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.exceptions.IdenticalFactionException;
import net.sevenstars.middleearth.exceptions.NoFactionException;
import net.sevenstars.middleearth.exceptions.SpawnIdentifierException;
import net.sevenstars.middleearth.features.titles.TitleDivider;
import net.sevenstars.middleearth.features.titles.TitleMessage;
import net.sevenstars.middleearth.features.titles.TitleTheme;
import net.sevenstars.middleearth.features.titles.network.TitleMessagePacket;
import net.sevenstars.middleearth.item.items.StarlightPhialItem;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.races.Race;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class FactionUtil {
    // Players an operator opened the faction screen for, each may choose once more while resets are off
    private static final Set<UUID> allowedResets = new HashSet<>();

    public static void allowReset(ServerPlayerEntity player) {
        allowedResets.add(player.getUuid());
    }

    public static void revokeReset(ServerPlayerEntity player) {
        allowedResets.remove(player.getUuid());
    }

    public static boolean canChooseFaction(ServerPlayerEntity player) {
        if(player.isDead()) return false;
        return !PlayerDataService.playerPassedOnboarding(player) || allowedResets.contains(player.getUuid())
                || ServerConfigME.ENABLE_FACTION_RESET && StarlightPhialItem.canTravelFrom(player, World.OVERWORLD);
    }

    public static void joinFaction(ServerPlayerEntity player, Faction faction, @Nullable Identifier spawnId) throws SpawnIdentifierException {
        // Without a spawn id, a faction that has no spawns can still be joined
        SpawnData factionSpawn = spawnId == null ? getFirstSpawn(player, faction) : findSpawn(player, faction, spawnId);
        if(spawnId != null && factionSpawn == null)
            throw new SpawnIdentifierException();
        // Brigands and wild goblins have no spawn at all, the player keeps the one they had
        SpawnData spawn = factionSpawn != null ? factionSpawn : PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld());

        revokeReset(player);
        // So the join commands don't run in limbo
        if(spawn != null && DimensionRegistryME.isInLimbo(player.getEntityWorld()))
            teleportToSpawn(player, spawn.getBlockPos());
        else if(factionSpawn != null)
            followFactionSpawn(player, factionSpawn);
        switchFaction(player, faction, spawn == null ? null : spawn.getIdentifier());
    }

    // From the faction screen, which has checked that they may choose this
    public static void chooseFaction(ServerPlayerEntity player, Faction faction, SpawnData spawn, @Nullable Race race) {
        World world = player.getEntityWorld();
        boolean sameFaction = isInFaction(player, faction);
        boolean unchanged = sameFaction && spawn.equals(PlayerDataService.getPlayerSpawnData(player, world))
                && (race == null || race.equals(PlayerDataService.getPlayerRace(player, world)));

        // Before joining, so the faction's join commands run in Middle-earth
        teleportToSpawn(player, spawn.getBlockPos());
        revokeReset(player);
        // Same as Continue, no healing and the phial is kept
        if(unchanged) return;

        if(race != null)
            RaceUtil.updateRace(player, race);
        if(sameFaction)
            PlayerDataService.setNewFactionInformation(player, faction.getId(), spawn.getIdentifier());
        else
            switchFaction(player, faction, spawn.getIdentifier());
        StarlightPhialItem.consumeHeld(player);
    }

    // Stores the faction, with the join and leave commands and the title
    private static void switchFaction(ServerPlayerEntity player, Faction faction, @Nullable Identifier spawnId) {
        Faction previous = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        PlayerDataService.setNewFactionInformation(player, faction.getId(), spawnId);
        // After the change, or it overwrites what a leave command sets
        if(previous != null)
            previous.getLeaveCommands().ifPresent(commands -> CommandUtils.sendAllCommands(player, commands));
        // A leave command can move them on to another faction. Not caught from /faction join, which queues them
        Faction current = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        if(current == null || !current.getId().equals(faction.getId())) return;
        faction.getJoinCommands().ifPresent(commands -> CommandUtils.sendAllCommands(player, commands));
        sendTitle(player, faction, "event.%s.join.faction.title");
    }

    // For the faction they are already in
    public static void changeSpawn(ServerPlayerEntity player, @Nullable Identifier spawnId) throws IdenticalFactionException, SpawnIdentifierException {
        SpawnData current = PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld());
        if(spawnId == null || current != null && spawnId.equals(current.getIdentifier()))
            throw new IdenticalFactionException();
        if(!setSpawn(player, spawnId))
            throw new SpawnIdentifierException();
    }

    private static void sendTitle(ServerPlayerEntity player, Faction faction, String subtitleKey) {
        ServerPlayNetworking.send(player, new TitleMessagePacket(new TitleMessage(faction.getFullName(),
                Text.translatable(subtitleKey.formatted(MiddleEarth.MOD_ID)),
                TitleDivider.LOOP, TitleTheme.of(faction.getDisposition()))));
    }

    // False when their stored spawn is gone, they can then join the same faction again
    public static boolean isInFaction(ServerPlayerEntity player, Faction faction) {
        Faction current = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        return current != null && current.getId().equals(faction.getId())
                && (FactionLookup.getSpawns(player.getEntityWorld(), faction).isEmpty() || PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld()) != null);
    }

    @Nullable
    private static SpawnData getFirstSpawn(ServerPlayerEntity player, Faction faction) {
        List<SpawnData> spawns = FactionLookup.getSpawns(player.getEntityWorld(), faction);
        return spawns.isEmpty() ? null : spawns.getFirst();
    }

    @Nullable
    private static SpawnData findSpawn(ServerPlayerEntity player, Faction faction, Identifier spawnId) {
        return FactionLookup.getSpawns(player.getEntityWorld(), faction).stream()
                .filter(spawn -> spawn.getIdentifier().equals(spawnId))
                .findFirst().orElse(null);
    }

    public static boolean setSpawn(ServerPlayerEntity player, Identifier spawnId) {
        Faction faction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        if(faction == null) return false;
        SpawnData spawn = findSpawn(player, faction, spawnId);
        if(spawn == null) return false;
        assignSpawn(player, faction, spawn);
        return true;
    }

    public static boolean resetSpawn(ServerPlayerEntity player) {
        Faction faction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        if(faction == null) return false;
        SpawnData spawn = getFirstSpawn(player, faction);
        if(spawn == null) return false;
        assignSpawn(player, faction, spawn);
        return true;
    }

    private static void assignSpawn(ServerPlayerEntity player, Faction faction, SpawnData spawn) {
        PlayerDataService.setNewFactionInformation(player, faction.getId(), spawn.getIdentifier());
        followFactionSpawn(player, spawn);
    }

    public static void clearFaction(ServerPlayerEntity player) throws NoFactionException {
        Faction faction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        if(faction == null)
            throw new NoFactionException();
        PlayerDataService.clearPlayerData(player);
        RaceUtil.reset(player);
        if(ServerConfigME.ENABLE_SPAWN_OVERRIDE && DimensionRegistryME.hasForcedRespawnIn(player, DimensionRegistryME.ME_WORLD_KEY))
            player.setSpawnPoint(null, false);
        faction.getLeaveCommands().ifPresent(commands -> CommandUtils.sendAllCommands(player, commands));
        sendTitle(player, faction, "event.%s.leave.faction.title");
    }

    // Returns where the player landed, or null if they have no faction spawn
    @Nullable
    public static BlockPos teleportToFactionSpawn(ServerPlayerEntity player) {
        SpawnData spawn = PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld());
        return spawn == null ? null : teleportToSpawn(player, spawn.getBlockPos());
    }

    // Returns where the player landed
    public static BlockPos teleportToSpawn(ServerPlayerEntity player, BlockPos spawnPos) {
        BlockPos landing = storeRespawnLanding(player, spawnPos);
        DimensionRegistryME.teleportPlayerToMe(player, landing.toBottomCenterPos());
        return landing;
    }

    // For a new faction or spawn, a bed is only replaced while they are in Middle-earth
    private static void followFactionSpawn(ServerPlayerEntity player, SpawnData spawn) {
        if(!ServerConfigME.ENABLE_SPAWN_OVERRIDE) return;
        if(DimensionRegistryME.isInMiddleEarth(player.getEntityWorld()) || DimensionRegistryME.hasForcedRespawnIn(player, DimensionRegistryME.ME_WORLD_KEY))
            DimensionRegistryME.setRespawnPoint(player, findLanding(player, spawn.getBlockPos()));
    }

    // Returns the landing even when the config keeps it from being stored
    public static BlockPos storeRespawnLanding(ServerPlayerEntity player, BlockPos spawnPos) {
        BlockPos landing = findLanding(player, spawnPos);
        if(ServerConfigME.ENABLE_SPAWN_OVERRIDE)
            DimensionRegistryME.setRespawnPoint(player, landing);
        return landing;
    }

    private static BlockPos findLanding(ServerPlayerEntity player, BlockPos spawnPos) {
        return DimensionRegistryME.findFreeSpawnPos(player.getEntityWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY), spawnPos);
    }

    // Returns where the player landed, or null for an unknown spawn
    @Nullable
    public static BlockPos forceTeleportToSpawnMiddleEarthId(ServerPlayerEntity target, Identifier spawnId){
        SpawnData spawn = FactionLookup.findSpawn(target.getEntityWorld(), spawnId);
        if(spawn == null)
            return null;
        BlockPos landing = findLanding(target, spawn.getBlockPos());
        DimensionRegistryME.teleportPlayerToMe(target, landing.toBottomCenterPos());
        return landing;
    }
}
