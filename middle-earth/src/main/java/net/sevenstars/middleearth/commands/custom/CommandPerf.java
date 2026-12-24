package net.sevenstars.middleearth.commands.custom;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.sevenstars.middleearth.commands.CommandRegistryME;
import net.sevenstars.middleearth.perf.cpu.CoreBudget;

/** /middle_earth perf threads: the core budget's permits and health, and the heap, for game masters. */
public final class CommandPerf {
    private CommandPerf() {
    }

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher, CommandRegistryAccess access,
                                CommandManager.RegistrationEnvironment environment) {
        dispatcher.register(CommandManager.literal(CommandRegistryME.BASE_COMMAND)
                .then(CommandManager.literal("perf")
                        .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                        .then(CommandManager.literal("threads").executes(context -> {
                            for (String line : CoreBudget.describe()) {
                                context.getSource().sendFeedback(() -> Text.literal(line), false);
                            }
                            String memory = net.sevenstars.middleearth.perf.memory.MemoryGovernor.describe();
                            context.getSource().sendFeedback(() -> Text.literal(memory), false);
                            return 1;
                        }))));
    }
}
