package net.sevenstars.middleearth.features.npcs;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.registry.RegistryKeys;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.npcs.classes.NpcRegistry;
import net.sevenstars.middleearth.features.npcs.settlement.Residents;
import net.sevenstars.middleearth.features.npcs.settlement.TagCommands;
import net.sevenstars.middleearth.features.npcs.settlement.TagWand;
import net.sevenstars.middleearth.features.npcs.wild.WildFolk;

public class Npcs implements Feature {
    @Override
    public void register() {
        Feature.load(NpcBlocks.class, NpcBlockEntities.class, NpcComponents.class, NpcTrackedData.class, NpcEntityTypes.class, NpcItems.class);
        NpcEntityTypes.ALL.forEach(type -> FabricDefaultAttributeRegistry.register(type, NpcEntity.setAttributes()));
        Residents.register();
        CommandRegistrationCallback.EVENT.register(TagCommands::register);
        TagWand.register();
        NpcDebugSync.register();
        WildFolk.register();
        // The schedule's tracks must exist before the server reads the timeline
        Feature.load(NpcSchedule.class);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            NpcRegistry.validate(server.getRegistryManager());
            NpcSchedule.checkTimeline(server.getRegistryManager().getOrThrow(RegistryKeys.TIMELINE));
        });
    }
}
