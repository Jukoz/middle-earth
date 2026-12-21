package net.sevenstars.middleearth.features.deepcreatures.client;

import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.sevenstars.middleearth.features.deepcreatures.DeepCreatures;

public class DeepCreaturesClient implements ClientFeature {
    @Override
    public void registerClient() {
        EntityModelLayerRegistry.registerModelLayer(FrearRenderer.LAYER, FrearRenderer.Model::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(FrearBabyRenderer.LAYER, FrearBabyRenderer.Model::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(IsopodRenderer.LAYER, IsopodRenderer.Model::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(SilentOneRenderer.LAYER, SilentOneRenderer.Model::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(LungKrakenRenderer.LAYER, LungKrakenRenderer.Model::getTexturedModelData);

        EntityRendererRegistry.register(DeepCreatures.FREAR, FrearRenderer::new);
        EntityRendererRegistry.register(DeepCreatures.FREAR_BABY, FrearBabyRenderer::new);
        EntityRendererRegistry.register(DeepCreatures.ISOPOD, IsopodRenderer::new);
        EntityRendererRegistry.register(DeepCreatures.SILENT_ONE, SilentOneRenderer::new);
        EntityRendererRegistry.register(DeepCreatures.LUNG_KRAKEN, LungKrakenRenderer::new);
        EntityRendererRegistry.register(DeepCreatures.BLIND_CAVE_FISH, BlindCaveFishRenderer::new);
        // race sizes as ME's race pools draw them
        EntityRendererRegistry.register(DeepCreatures.FUNGUS_DWARF, c -> new FungusDeadRenderer(c, "dwarf", 0.78F, 1.08F));
        EntityRendererRegistry.register(DeepCreatures.FUNGUS_ORC, c -> new FungusDeadRenderer(c, "orc", 0.9F, 1.0F));
        EntityRendererRegistry.register(DeepCreatures.FUNGUS_GOBLIN, c -> new FungusDeadRenderer(c, "goblin", 0.82F, 0.95F));
        EntityRendererRegistry.register(DeepCreatures.FUNGUS_TROLL, FungusTrollRenderer::new);
    }
}
