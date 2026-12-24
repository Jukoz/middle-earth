package net.sevenstars.middleearth.features.smithing;

import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.client.gui.screen.ingame.HandledScreens;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.minecraft.client.render.item.property.bool.BooleanProperties;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.smithing.rack.SmithingRacks;
import net.sevenstars.middleearth.features.smithing.rack.WeaponRackRenderer;
import net.sevenstars.middleearth.features.smithing.block.bellows.BellowsBlockEntityRenderer;
import net.sevenstars.middleearth.features.smithing.block.shapingAnvil.ShapingAnvilEntityRenderer;
import net.sevenstars.middleearth.features.smithing.client.AnvilBonkParticle;
import net.sevenstars.middleearth.features.smithing.client.HeatParticles;
import net.sevenstars.middleearth.features.smithing.gui.shapinganvil.ShapingAnvilScreen;
import net.sevenstars.middleearth.features.smithing.gui.shapinganvil.ShapingAnvilScreenHandler;
import net.sevenstars.middleearth.features.smithing.item.HotComponentProperty;
import net.sevenstars.middleearth.particles.ParticleTypeRegistryME;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.render.item.model.ItemModelTypes;
import net.minecraft.client.render.item.model.special.SpecialModelTypes;
import net.sevenstars.middleearth.features.smithing.client.CrucibleTongsRenderer;
import net.sevenstars.middleearth.features.smithing.client.PourClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleOutline;
import net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleRenderer;
import net.sevenstars.middleearth.features.smithing.block.castingbench.CastingBenchRenderer;
import net.sevenstars.middleearth.features.smithing.block.forge.ForgeRenderer;
import net.sevenstars.middleearth.features.smithing.client.HeatItemModel;
import net.sevenstars.middleearth.features.smithing.client.ShapingTargetItemModel;
import net.sevenstars.middleearth.features.smithing.gui.fuelbox.FuelboxScreen;

public class SmithingClient implements ClientFeature {
    @Override
    public void registerClient() {
        BooleanProperties.ID_MAPPER.put(MiddleEarth.id("hot_component"), HotComponentProperty.CODEC);
        ItemModelTypes.ID_MAPPER.put(MiddleEarth.id("shaping_target"),
                ShapingTargetItemModel.Unbaked.CODEC);
        ItemModelTypes.ID_MAPPER.put(MiddleEarth.id("heat"),
                HeatItemModel.Unbaked.CODEC);
        SpecialModelTypes.ID_MAPPER.put(MiddleEarth.id("crucible_tongs"), CrucibleTongsRenderer.Unbaked.CODEC);
        HandledScreens.register(SmithingScreenHandlers.FUELBOX, FuelboxScreen::new);
        HandledScreens.register(SmithingScreenHandlers.TREATED_ANVIL_SCREEN_HANDLER, ShapingAnvilScreen::new);
        ShapingAnvilScreenHandler.clientInputChanged = ShapingAnvilScreen::clearOpenOutputs;
        BlockEntityRendererFactories.register(SmithingBlockEntities.STONE_ANVIL, ShapingAnvilEntityRenderer::new);
        BlockEntityRendererFactories.register(SmithingBlockEntities.TREATED_ANVIL, ShapingAnvilEntityRenderer::new);
        BlockEntityRendererFactories.register(SmithingBlockEntities.FORGE, ForgeRenderer::new);
        BlockEntityRendererFactories.register(SmithingBlockEntities.COAL_FORGE, ForgeRenderer::new);
        BlockEntityRendererFactories.register(SmithingBlockEntities.LARGE_FORGE, ForgeRenderer::new);
        BlockRenderLayerMap.putBlock(SmithingBlocks.COAL_FORGE, BlockRenderLayer.TRANSLUCENT);
        BlockRenderLayerMap.putBlocks(BlockRenderLayer.CUTOUT, SmithingRacks.WEAPON_RACK, SmithingRacks.WEAPON_RACK_DOUBLE);
        BlockEntityRendererFactories.register(SmithingRacks.WEAPON_RACK_ENTITY, WeaponRackRenderer::new);
        // the inlay is a cut-out layer over the stone
        net.sevenstars.middleearth.features.smithing.ithildin.IthildinInlay.INLAID.values()
            .forEach(block -> BlockRenderLayerMap.putBlock(block, BlockRenderLayer.CUTOUT));
        BlockRenderLayerMap.putBlocks(BlockRenderLayer.CUTOUT, SmithingBlocks.DWARVEN_FORGE, SmithingBlocks.ELVEN_FORGE, SmithingBlocks.ORCISH_FORGE);
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (stack.isOf(SmithingItems.COAL_FORGE)) {
                lines.add(Text.translatable("tooltip.middle-earth.coal_forge.join").formatted(Formatting.GRAY));
            }
        });
        BlockEntityRendererFactories.register(SmithingBlockEntities.BELLOWS, BellowsBlockEntityRenderer::new);
        BlockEntityRendererFactories.register(SmithingBlockEntities.FOUNDRY, CrucibleRenderer::new);
        BlockEntityRendererFactories.register(SmithingBlockEntities.CASTING_BENCH, CastingBenchRenderer::new);
        BlockEntityRendererFactories.register(SmithingBlockEntities.CRUCIBLE, net.sevenstars.middleearth.features.smithing.block.crucible.CrucibleVesselRenderer::new);
        CrucibleOutline.register();
        BlockRenderLayerMap.putBlocks(BlockRenderLayer.CUTOUT, SmithingBlocks.FOUNDRY, SmithingBlocks.DWARVEN_FOUNDRY, SmithingBlocks.ELVEN_FOUNDRY,
                SmithingBlocks.ORCISH_FOUNDRY);
        ParticleFactoryRegistry.getInstance().register(ParticleTypeRegistryME.ANVIL_SPARK_PARTICLE, AnvilBonkParticle.Factory::new);
        ParticleFactoryRegistry.getInstance().register(ParticleTypeRegistryME.HEAT_SPARK, sprites -> new HeatParticles.Factory(sprites, true));
        ParticleFactoryRegistry.getInstance().register(ParticleTypeRegistryME.HEAT_SMOKE, sprites -> new HeatParticles.Factory(sprites, false));
        HeatParticles.register();
        PourClient.register();
        BlockRenderLayerMap.putBlock(SmithingBlocks.BELLOWS, BlockRenderLayer.CUTOUT);
    }
}
