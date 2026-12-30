package net.sevenstars.middleearth.features.npcs;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.block.DispenserBlock;
import net.minecraft.item.Items;
import net.minecraft.registry.RegistryKeys;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.npcs.classes.NpcRegistry;
import net.sevenstars.middleearth.features.npcs.settlement.OffLimits;
import net.sevenstars.middleearth.features.npcs.settlement.Residents;
import net.sevenstars.middleearth.features.npcs.wild.WildFolk;

public class Npcs implements Feature {
    @Override
    public void register() {
        Feature.load(NpcBlocks.class, OffLimits.class, NpcComponents.class, NpcTrackedData.class, NpcEntityTypes.class, NpcItems.class);
        NpcEntityTypes.ALL.forEach(type -> FabricDefaultAttributeRegistry.register(type, NpcEntity.setAttributes()));
        // Vanilla gives its own eggs theirs before the mod's items exist
        DispenserBlock.registerBehavior(NpcItems.NPC_SPAWN_EGG, DispenserBlock.BEHAVIORS.get(Items.PIG_SPAWN_EGG));
        Residents.register();
        LostMount.register();
        WildFolk.register();
        // The schedule's tracks must exist before the server reads the timeline
        Feature.load(NpcSchedule.class);
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            NpcRegistry.validate(server.getRegistryManager());
            NpcSchedule.checkTimeline(server.getRegistryManager().getOrThrow(RegistryKeys.TIMELINE));
        });
    }
}
