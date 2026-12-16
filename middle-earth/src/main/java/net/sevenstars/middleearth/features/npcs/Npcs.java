package net.sevenstars.middleearth.features.npcs;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.npcs.classes.NpcRegistry;

public class Npcs implements Feature {
    @Override
    public void register() {
        Feature.load(NpcComponents.class, NpcTrackedData.class, NpcEntityTypes.class, NpcItems.class);
        NpcEntityTypes.ALL.forEach(type -> FabricDefaultAttributeRegistry.register(type, NpcEntity.setAttributes()));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> NpcRegistry.validate(server.getRegistryManager()));
    }
}
