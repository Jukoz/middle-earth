package net.sevenstars.middleearth.features.structureedit;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientWorldEvents;
import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.entity.StructureBlockBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.features.structureedit.client.BuildersToolRenderer;
import net.sevenstars.middleearth.features.structureedit.client.BuildersToolSelection;
import net.sevenstars.middleearth.features.structureedit.client.gui.BuildSectionScreen;
import net.sevenstars.middleearth.features.structureedit.item.BuildersToolItem;
import net.sevenstars.middleearth.features.structureedit.net.BuilderSync;

public class StructureEditClient implements ClientFeature {
    // The handler in BuildersToolItem ends the event
    private static final Identifier BEFORE_CLICK = MiddleEarth.id("structure_edit_before_click");

    @Override
    public void registerClient() {
        BuildersToolRenderer.register();
        BuildersToolSelection.register();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // The disconnect event can come too late to run anything on this thread
            if(client.world == null || client.player == null) {
                forget();
                return;
            }
            if(!client.player.hasAttached(BuilderSync.PAUSED))
                return;
            // Particles don't tick in a paused world, so they would hang in the air
            client.particleManager.clearParticles();
            // Displays set themselves up on their first tick, and would stay unseen
            for(Entity entity : client.world.getEntities()) {
                if(entity instanceof DisplayEntity && entity.age == 0)
                    client.world.tickEntity(entity);
            }
        });
        ClientWorldEvents.AFTER_CLIENT_WORLD_CHANGE.register((client, world) -> forget());
        // A section's structure block opens the tool's section screen instead of its own, which limits the box to 48
        UseBlockCallback.EVENT.addPhaseOrdering(BEFORE_CLICK, Event.DEFAULT_PHASE);
        UseBlockCallback.EVENT.register(BEFORE_CLICK, (player, world, hand, hit) -> {
            if(world.isClient() && BuildersToolItem.isInHand(player, hand) && player.isCreativeLevelTwoOp()
                    && world.getBlockEntity(hit.getBlockPos()) instanceof StructureBlockBlockEntity block) {
                BuildSections.Section section = BuildSections.of(block);
                if(section != null)
                    MinecraftClient.getInstance().setScreen(new BuildSectionScreen(section));
            }
            return ActionResult.PASS;
        });
    }

    private static void forget() {
        BuildersToolRenderer.forget();
        BuildersToolSelection.unselect();
    }
}
