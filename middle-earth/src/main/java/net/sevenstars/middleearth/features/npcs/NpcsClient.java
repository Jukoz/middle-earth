package net.sevenstars.middleearth.features.npcs;

import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.common.feature.Feature;
import net.sevenstars.middleearth.features.npcs.renderer.NpcBobberRenderer;
import net.sevenstars.middleearth.features.npcs.renderer.NpcEntityRenderer;
import net.sevenstars.middleearth.features.npcs.renderer.NpcPartModels;

public class NpcsClient implements ClientFeature {
    @Override
    public void registerClient() {
        // The part model layers register as the class loads, which must be before models bake
        Feature.load(NpcPartModels.class);
        NpcEntityTypes.ALL.forEach(type -> EntityRendererRegistry.register(type, NpcEntityRenderer::new));
        EntityRendererRegistry.register(NpcEntityTypes.BOBBER, NpcBobberRenderer::new);
    }
}
