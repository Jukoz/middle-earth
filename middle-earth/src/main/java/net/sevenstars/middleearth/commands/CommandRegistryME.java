package net.sevenstars.middleearth.commands;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.sevenstars.middleearth.commands.custom.*;
import net.sevenstars.middleearth.dev.NpcDebug;
import net.sevenstars.middleearth.dev.NpcFailureRecorder;

public class CommandRegistryME {
    public static String BASE_COMMAND = "middle_earth";
    public static void register() {
        // PlayerFactionPayload Commands
        CommandRegistrationCallback.EVENT.register(CommandFaction::register);
        CommandRegistrationCallback.EVENT.register(CommandSpawn::register);
        CommandRegistrationCallback.EVENT.register(CommandRace::register);

        // Onboarding Commands
        CommandRegistrationCallback.EVENT.register(CommandOnboarding::register);

        //Misc commands
        CommandRegistrationCallback.EVENT.register(CommandCustomEquipment::register);
        CommandRegistrationCallback.EVENT.register(CommandInformation::register);
        CommandRegistrationCallback.EVENT.register(CommandDimensionTeleport::register);
        CommandRegistrationCallback.EVENT.register(CommandLocateBiome::register);
        CommandRegistrationCallback.EVENT.register(CommandConfig::register);
        CommandRegistrationCallback.EVENT.register(CommandStructureEdit::register);
        CommandRegistrationCallback.EVENT.register(CommandStructureFit::register);
        CommandRegistrationCallback.EVENT.register(CommandLakes::register);
        CommandRegistrationCallback.EVENT.register(net.sevenstars.middleearth.commands.custom.CommandColdSaves::register);
        CommandRegistrationCallback.EVENT.register(net.sevenstars.middleearth.commands.custom.CommandPregen::register);
        CommandRegistrationCallback.EVENT.register(net.sevenstars.middleearth.commands.custom.CommandPerf::register);

        if(NpcDebug.ENABLED)
            NpcFailureRecorder.register();
    }
}
