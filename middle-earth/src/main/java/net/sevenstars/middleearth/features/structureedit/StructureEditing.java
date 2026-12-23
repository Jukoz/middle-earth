package net.sevenstars.middleearth.features.structureedit;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;

public class StructureEditing {
    // Per side, in blocks. The structure block screen clamps to 48, so more needs the tool or command
    public static final int MAXIMUM_SIZE = 128;

    public static void log(String what) {
        MiddleEarth.LOGGER.logInfoMsg("StructEdit :: " + what);
    }

    // A service that will not do what was asked throws this. A command shows it by itself, a packet passes it to tell
    public static CommandSyntaxException refuse(Text why) {
        return new SimpleCommandExceptionType(why).create();
    }

    public static MutableText text(String key, Object... args) {
        return Text.stringifiedTranslatable("ui.%s.%s".formatted(MiddleEarth.MOD_ID, key), args);
    }

    // On the action bar
    public static void tell(PlayerEntity player, Text text) {
        player.sendMessage(text, true);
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

    // For positions a packet names besides the one checked: loaded, and within a build's size of it
    public static boolean isNear(World world, BlockPos checked, BlockPos pos) {
        return pos.getChebyshevDistance(checked) <= MAXIMUM_SIZE && world.isChunkLoaded(pos.getX() >> 4, pos.getZ() >> 4);
    }
}
