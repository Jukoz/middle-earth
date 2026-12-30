package net.sevenstars.middleearth.permissions;

import me.lucko.fabric.api.permissions.v0.Permissions;
import net.minecraft.command.permission.PermissionLevel;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.function.Predicate;

// Every node falls back to OP level 2 when no permission mod sets it
public class PermissionsME {
    private static final PermissionLevel DEFAULT_LEVEL = PermissionLevel.GAMEMASTERS;

    public static boolean checkMapTeleport(ServerPlayerEntity player) {
        return Permissions.check(player, node("map-teleport"), DEFAULT_LEVEL);
    }

    public static Predicate<ServerCommandSource> command(String command, String... action) {
        return Permissions.require(commandNode(command, action), DEFAULT_LEVEL);
    }

    // Needed on top of the plain node to name another player
    // Not ".others", LuckPerms grants everything below a granted node
    public static Predicate<ServerCommandSource> commandForOthers(String command, String... action) {
        return command(command, action)
                .and(Permissions.require(commandNode(command, action) + "-others", DEFAULT_LEVEL));
    }

    private static String commandNode(String command, String... action) {
        String node = node("command." + command);
        return action.length == 0 ? node : node + "." + String.join(".", action);
    }

    private static String node(String path) {
        return MiddleEarth.MOD_ID + "." + path;
    }
}
