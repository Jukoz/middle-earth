package net.sevenstars.middleearth.resources.datas.factions;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.commands.CommandUtils;
import net.sevenstars.middleearth.config.ServerConfigME;
import net.sevenstars.middleearth.exceptions.IdenticalFactionException;
import net.sevenstars.middleearth.exceptions.NoFactionException;
import net.sevenstars.middleearth.exceptions.SpawnIdentifierException;
import net.sevenstars.middleearth.resources.datas.factions.data.SpawnData;
import net.sevenstars.middleearth.resources.datas.races.RaceUtil;
import net.sevenstars.middleearth.resources.persistent_datas.PlayerDataService;
import net.sevenstars.middleearth.utils.ColorsME;
import net.sevenstars.middleearth.world.dimension.DimensionRegistryME;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.world.ServerWorld;

public class FactionUtil {
    // Players an operator opened the faction screen for, each may choose once more while resets are off
    private static final Set<UUID> allowedResets = new HashSet<>();

    public static void allowReset(ServerPlayerEntity player) {
        allowedResets.add(player.getUuid());
    }

    public static void revokeReset(ServerPlayerEntity player) {
        allowedResets.remove(player.getUuid());
    }

    public static boolean canReset(ServerPlayerEntity player) {
        return ServerConfigME.ENABLE_FACTION_RESET || allowedResets.contains(player.getUuid());
    }

    public static void updateFaction(ServerPlayerEntity player, Faction faction, @Nullable Identifier spawnId) throws IdenticalFactionException, SpawnIdentifierException {
        assertUpdateFactionValues(player, faction, spawnId);

        Faction previousFaction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());

        // [REPLACE] If previous faction is not null and next faction is not null
        if(previousFaction != null){
            sendOnLeaveCommand(player, previousFaction);
            // Send leaving message to affected player
            MutableText targetText = Text.translatable("event.%s.leave.faction.success".formatted(MiddleEarth.MOD_ID), previousFaction.getFullName());
            player.sendMessage(targetText.withColor(ColorsME.WARNING.color));
        }

        // [JOIN] Add new affiliation data
        if(spawnId == null)
            spawnId = getDefaultSpawnId(player, faction);
        PlayerDataService.setNewFactionInformation(player, player.getEntityWorld(), faction.getId(), spawnId);
        sendOnJoinCommand(player, faction);

        // Send join message to affected player
        MutableText targetText = Text.translatable("event.%s.join.faction.success".formatted(MiddleEarth.MOD_ID), faction.getFullName());
        player.sendMessage(targetText.withColor(ColorsME.SUCCESS.color));

        sendOnFactionJoinMessage(player);
    }

    // False when their stored spawn is gone, they can then join the same faction again
    public static boolean isInFaction(ServerPlayerEntity player, Faction faction) {
        Faction current = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        return current != null && current.getId().equals(faction.getId())
                && (FactionLookup.getSpawns(player.getEntityWorld(), faction).isEmpty() || PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld()) != null);
    }

    private static void assertUpdateFactionValues(ServerPlayerEntity player, Faction faction, Identifier spawnId) throws IdenticalFactionException, SpawnIdentifierException {
        // Same faction is refused whatever the spawn
        if(isInFaction(player, faction))
            throw new IdenticalFactionException();

        // Without a spawn id, a faction that has no spawns can still be joined
        if(spawnId != null && FactionLookup.getSpawns(player.getEntityWorld(), faction).stream().noneMatch(spawn -> spawn.getIdentifier().equals(spawnId)))
            throw new SpawnIdentifierException();
    }

    private static Identifier getDefaultSpawnId(ServerPlayerEntity player, Faction faction) {
        List<SpawnData> spawns = FactionLookup.getSpawns(player.getEntityWorld(), faction);
        // Brigands and wild goblins have no spawn at all, the player keeps the one they had
        SpawnData spawn = spawns.isEmpty() ? PlayerDataService.getPlayerSpawnData(player, player.getEntityWorld()) : spawns.getFirst();
        return spawn == null ? null : spawn.getIdentifier();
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

    public static void sendOnFactionJoinMessage(PlayerEntity player) {
        Faction faction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        if(faction == null){
            MiddleEarth.LOGGER.logError("Couldn't find faction");
            return;
        }


        MutableText targetText = Text.translatable("event.%s.join.faction.success".formatted(MiddleEarth.MOD_ID), faction.getFullName());
        ((ServerPlayerEntity) player).networkHandler.sendPacket(
            new TitleS2CPacket(Text.of(""))
        );
        ((ServerPlayerEntity) player).networkHandler.sendPacket(
                new SubtitleS2CPacket(targetText.withColor(ColorsME.SUCCESS.color))
        );

    }

    public static void clearFaction(ServerPlayerEntity player) throws NoFactionException {
        Faction faction = PlayerDataService.getPlayerFaction(player, player.getEntityWorld());
        if(faction == null)
            throw new NoFactionException();
        PlayerDataService.clearPlayerData(player);
        RaceUtil.reset(player);
        sendOnLeaveCommand(player, faction);
        MutableText targetText = Text.translatable("event.%s.leave.faction.success".formatted(MiddleEarth.MOD_ID), faction.getFullName());
        player.sendMessage(targetText.withColor(ColorsME.WARNING.color));
    }

    // Returns where the player landed, or null for an unknown spawn
    @Nullable
    public static BlockPos forceTeleportToSpawnMiddleEarthId(ServerPlayerEntity target, Identifier spawnId){
        SpawnData spawn = FactionLookup.findSpawn(target.getEntityWorld(), spawnId);
        if(spawn == null)
            return null;
        ServerWorld middleEarth = target.getEntityWorld().getServer().getWorld(DimensionRegistryME.ME_WORLD_KEY);
        BlockPos landing = DimensionRegistryME.findFreeSpawnPos(middleEarth, spawn.getBlockPos());
        DimensionRegistryME.teleportPlayerToMe(target, landing.toBottomCenterPos(), false, false);
        return landing;
    }
}
