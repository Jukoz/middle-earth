package net.sevenstars.middleearth.features.wildlife;

import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.rendering.v1.ColorProviderRegistry;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.client.render.BlockRenderLayer;
import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.sevenstars.middleearth.features.wildlife.animals.*;
import net.sevenstars.middleearth.features.wildlife.saddlebags.SaddlebagsClient;

public class WildlifeClient implements ClientFeature {
    @Override
    public void registerClient() {
        EastPlants.CUTOUT.forEach(block -> BlockRenderLayerMap.putBlock(block, BlockRenderLayer.CUTOUT));
        // grey textures coloured on the ground they stand on: feather grass stems take the grass colour (its silver
        // plumes are untinted), wormwood a silver-sage drawn a little toward it
        ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> grass(view, pos), EastPlants.FEATHER_GRASS);
        ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> ColorHelper.lerp(0.35F, SILVER_SAGE, grass(view, pos)), EastPlants.WORMWOOD);
        // two-layer flowers: stems and leaves take the grass colour, the flower layer keeps its own
        ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> grass(view, pos), EastPlants.FIREWEED,
            EastPlants.GLADDEN, EastPlants.MEADOWSWEET, EastPlants.PURPLE_LOOSESTRIFE, EastPlants.STEPPE_PEONY,
            EastPlants.RED_STEPPE_TULIP, EastPlants.YELLOW_STEPPE_TULIP, EastPlants.PASQUE_FLOWER,
            EastPlants.DOG_ROSE_BUSH, EastPlants.SAMPHIRE);
        // sea buckthorn's narrow leaves are silvery, like wormwood but a little greener
        ColorProviderRegistry.BLOCK.register((state, view, pos, tint) -> ColorHelper.lerp(0.5F, SILVER_SAGE, grass(view, pos)), EastPlants.SEA_BUCKTHORN_BUSH);

        EntityModelLayerRegistry.registerModelLayer(BrownBearRenderer.LAYER, BrownBearRenderer.Model::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(WildBoarRenderer.LAYER, WildBoarRenderer.Model::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(HeronRenderer.LAYER, HeronRenderer.Model::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(RavenRenderer.LAYER, RavenRenderer.Model::getTexturedModelData);
        EntityRendererRegistry.register(EastAnimals.BROWN_BEAR, BrownBearRenderer::new);
        EntityRendererRegistry.register(EastAnimals.WILD_BOAR, WildBoarRenderer::new);
        EntityRendererRegistry.register(EastAnimals.RAVEN, RavenRenderer::new);
        EntityRendererRegistry.register(EastAnimals.THRUSH, RavenRenderer::thrush);
        EntityRendererRegistry.register(EastAnimals.HERON, HeronRenderer::new);

        EntityModelLayerRegistry.registerModelLayer(ShirePonyRenderer.LAYER, ShirePonyRenderer.Model::getTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(ShirePonyRenderer.BABY_LAYER, ShirePonyRenderer.Model::getBabyTexturedModelData);
        EntityModelLayerRegistry.registerModelLayer(ShirePonyRenderer.SADDLE_LAYER, () -> ShirePonyRenderer.Model.getSaddleTexturedModelData(false));
        EntityModelLayerRegistry.registerModelLayer(ShirePonyRenderer.BABY_SADDLE_LAYER, () -> ShirePonyRenderer.Model.getSaddleTexturedModelData(true));
        EntityRendererRegistry.register(ShirePonies.SHIRE_PONY, ShirePonyRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(StoutsnoutRenderer.LAYER, StoutsnoutRenderer.Model::getTexturedModelData);
        EntityRendererRegistry.register(Stoutsnouts.STOUTSNOUT_BOAR, StoutsnoutRenderer::new);
        SaddlebagsClient.register();
    }

    private static final int SILVER_SAGE = 0xFFB3C1A2;

    private static int grass(net.minecraft.world.BlockRenderView view, net.minecraft.util.math.BlockPos pos) {
        return view != null && pos != null ? BiomeColors.getGrassColor(view, pos) | 0xFF000000 : 0xFFA3A85E;
    }
}
