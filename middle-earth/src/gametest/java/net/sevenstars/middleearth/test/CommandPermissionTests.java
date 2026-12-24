package net.sevenstars.middleearth.test;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.CommandNode;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.command.permission.LeveledPermissionPredicate;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.test.TestContext;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.commands.custom.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Who may use which /middle_earth sub-command. Every Middle-earth command shares the one root literal, and Brigadier
 * keeps only the first registration's permission check on a shared node, so each check sits on the sub-command
 * instead. These tests build the command tree in the game's order and in reverse, and check the result is the same
 * either way: an ordinary player reaches the config commands and nothing else, a game master reaches the level-2
 * commands, and only an admin reaches pre-generation.
 */
public class CommandPermissionTests {
    private interface Registrar {
        void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access, CommandManager.RegistrationEnvironment environment);
    }

    // the same order as CommandRegistryME
    private static final List<Registrar> COMMANDS = List.of(
            CommandFaction::register, CommandSpawn::register, CommandRace::register, CommandOnboarding::register,
            CommandCustomEquipment::register, CommandInformation::register, CommandDimensionTeleport::register,
            CommandLocateBiome::register, CommandConfig::register, CommandStructureEdit::register,
            CommandStructureFit::register, CommandLakes::register, CommandColdSaves::register, CommandPregen::register, CommandPerf::register);

    private static final List<String> LEVEL_2 = List.of("faction", "spawn", "race", "onboarding", "equipment", "info",
            "tp", "locate", "structure_fit", "lakes", "coldsaves", "perf");

    @GameTest
    public void permissionsHoldInGameOrder(TestContext context) {
        check(context, COMMANDS);
        context.complete();
    }

    @GameTest
    public void permissionsHoldInReverseOrder(TestContext context) {
        List<Registrar> reversed = new ArrayList<>(COMMANDS);
        Collections.reverse(reversed);
        check(context, reversed);
        context.complete();
    }

    private static void check(TestContext context, List<Registrar> order) {
        MinecraftServer server = context.getWorld().getServer();
        CommandDispatcher<ServerCommandSource> dispatcher = new CommandDispatcher<>();
        CommandRegistryAccess access = CommandRegistryAccess.of(server.getRegistryManager(), server.getSaveProperties().getEnabledFeatures());
        for (Registrar command : order) command.register(dispatcher, access, CommandManager.RegistrationEnvironment.DEDICATED);

        ServerCommandSource player = server.getCommandSource().withPermissions(LeveledPermissionPredicate.ALL);
        ServerCommandSource gameMaster = server.getCommandSource().withPermissions(LeveledPermissionPredicate.GAMEMASTERS);
        ServerCommandSource admin = server.getCommandSource().withPermissions(LeveledPermissionPredicate.ADMINS);

        CommandNode<ServerCommandSource> root = dispatcher.getRoot().getChild(CommandRegistryME.BASE_COMMAND);
        context.assertTrue(root != null, "the /middle_earth root exists");
        context.assertTrue(root.canUse(player), "an ordinary player can use the /middle_earth root");

        for (String sub : List.of("reload", "reset")) {
            context.assertTrue(usable(root, player, "config", sub), "an ordinary player can use config " + sub);
        }
        for (String sub : LEVEL_2) {
            context.assertTrue(root.getChild(sub) != null, sub + " is registered");
            context.assertFalse(usable(root, player, sub), "an ordinary player can't use " + sub);
            context.assertTrue(usable(root, gameMaster, sub), "a game master can use " + sub);
        }
        context.assertFalse(usable(root, player, "pregen"), "an ordinary player can't use pregen");
        context.assertFalse(usable(root, gameMaster, "pregen"), "a game master can't use pregen");
        context.assertTrue(usable(root, admin, "pregen"), "an admin can use pregen");
    }

    private static boolean usable(CommandNode<ServerCommandSource> root, ServerCommandSource source, String... path) {
        CommandNode<ServerCommandSource> node = root;
        if (!node.canUse(source)) return false;
        for (String name : path) {
            node = node.getChild(name);
            if (node == null || !node.canUse(source)) return false;
        }
        return true;
    }
}
