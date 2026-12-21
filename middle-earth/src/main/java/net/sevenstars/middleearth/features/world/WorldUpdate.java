package net.sevenstars.middleearth.features.world;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.sevenstars.middleearth.features.npcs.pathing.PathQueue;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.world.economy.ItemValues;
import net.sevenstars.middleearth.features.world.event.WorldEventSources;
import net.sevenstars.middleearth.features.world.fellowship.FellowshipCommands;
import net.sevenstars.middleearth.features.world.fellowship.Fellowships;
import net.sevenstars.middleearth.features.world.performance.CommandWorldPerformance;
import net.sevenstars.middleearth.features.world.performance.Performance;
import net.sevenstars.middleearth.features.world.performance.WorldProfiler;
import net.sevenstars.middleearth.features.world.player.PendingChanges;
import net.sevenstars.middleearth.features.world.player.WorldPlayerData;
import net.sevenstars.middleearth.features.world.registry.Regions;
import net.sevenstars.middleearth.features.world.registry.WorldDataValidator;
import net.sevenstars.middleearth.features.world.registry.WorldRegistries;
import net.sevenstars.middleearth.features.world.names.NameFilter;
import net.sevenstars.middleearth.features.world.save.WorldSaves;
import net.sevenstars.middleearth.features.world.settlement.CommandPrices;
import net.sevenstars.middleearth.features.world.settlement.CommandSettlement;
import net.sevenstars.middleearth.features.world.settlement.SettlementDays;
import net.sevenstars.middleearth.features.world.settlement.SettlementTicks;
import net.sevenstars.middleearth.features.world.settlement.Settlements;
import net.sevenstars.middleearth.features.world.structure.RegionalStone;

/** The World Update feature: registers its data, saves, player data, events, performance tools, settlements and prices, and fellowships. */
public class WorldUpdate implements Feature {
    @Override
    public void register() {
        WorldRegistries.register();
        WorldPlayerData.register();
        WorldSaves.register();
        PendingChanges.register();
        WorldEventSources.register();
        Performance.register();
        WorldProfiler.register();
        PathQueue.register();
        CommandRegistrationCallback.EVENT.register(CommandWorldPerformance::register);
        Settlements.register();
        RegionalStone.register();
        SettlementTicks.register();
        SettlementDays.register();
        NameFilter.register();
        CommandRegistrationCallback.EVENT.register(CommandSettlement::register);
        ItemValues.register();
        CommandRegistrationCallback.EVENT.register(CommandPrices::register);
        Fellowships.register();
        CommandRegistrationCallback.EVENT.register(FellowshipCommands::register);

        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            WorldDataValidator.validateAndLog(server.getRegistryManager());
            Regions.rebuild(server);
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> Regions.clear());
    }
}
