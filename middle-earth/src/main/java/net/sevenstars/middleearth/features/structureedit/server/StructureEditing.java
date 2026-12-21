package net.sevenstars.middleearth.features.structureedit.server;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.command.CommandManager;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;

public class StructureEditing {
    // In blocks
    public static final int REACH = 8;
    // Per side, in blocks. The structure block screen clamps to 48, so more needs the tool or command
    public static final int MAXIMUM_SIZE = 128;

    public static void log(String what) {
        MiddleEarth.LOGGER.logInfoMsg("StructEdit :: " + what);
    }

    public static boolean isNoClip(PlayerEntity player) {
        return player.hasAttached(BuilderSync.NO_CLIP) && player.isCreativeLevelTwoOp();
    }

    public static boolean toggleNoClip(PlayerEntity player) {
        if(player.removeAttached(BuilderSync.NO_CLIP) != null)
            return false;
        player.setAttached(BuilderSync.NO_CLIP, true);
        return true;
    }

    // Checked again on arrival: a screen can be faked and the block may be far away
    public static boolean mayEdit(PlayerEntity player, BlockPos pos) {
        boolean allowed = player.isCreativeLevelTwoOp() && isWithinReach(player, pos);
        if(!allowed)
            log("%s may not edit %s: creative %s, operator %s, within %d blocks and loaded %s".formatted(player.getName().getString(), pos.toShortString(),
                    player.isCreative(), CommandManager.GAMEMASTERS_CHECK.allows(player.getPermissions()), REACH, isWithinReach(player, pos)));
        return allowed;
    }

    // For positions a packet names besides the one checked: loaded, and within a build's size of it
    public static boolean isNear(World world, BlockPos checked, BlockPos pos) {
        return Math.abs(pos.getX() - checked.getX()) <= MAXIMUM_SIZE && Math.abs(pos.getY() - checked.getY()) <= MAXIMUM_SIZE && Math.abs(pos.getZ() - checked.getZ()) <= MAXIMUM_SIZE
                && world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }

    public static boolean isWithinReach(PlayerEntity player, BlockPos pos) {
        return player.getBlockPos().isWithinDistance(pos, REACH) && player.getEntityWorld().isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }
}
