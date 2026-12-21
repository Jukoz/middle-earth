package net.sevenstars.middleearth.features.cooking;

import net.sevenstars.middleearth.common.feature.ClientFeature;
import net.fabricmc.fabric.api.client.rendering.v1.BlockRenderLayerMap;
import net.minecraft.block.Block;
import net.minecraft.client.render.BlockRenderLayer;
import net.minecraft.client.render.block.entity.BlockEntityRendererFactories;
import net.sevenstars.middleearth.features.cooking.block.plate.PlateEntityRenderer;

public class CookingClient implements ClientFeature {
    @Override
    public void registerClient() {
        BlockEntityRendererFactories.register(CookingBlockEntities.PLATE, PlateEntityRenderer::new);
        BlockEntityRendererFactories.register(net.sevenstars.middleearth.features.cooking.bowl.Bowls.SET_BOWL_ENTITY, net.sevenstars.middleearth.features.cooking.bowl.SetBowlRenderer::new);
        BlockEntityRendererFactories.register(CookingBlockEntities.ROASTING_SPIT, net.sevenstars.middleearth.features.cooking.spit.RoastingSpitRenderer::new);
        BlockRenderLayerMap.putBlock(CookingBlocks.ROASTING_SPIT, BlockRenderLayer.CUTOUT);
        BlockEntityRendererFactories.register(CookingBlockEntities.COOKING_POT, net.sevenstars.middleearth.features.cooking.pot.CookingPotRenderer::new);
        BlockRenderLayerMap.putBlock(CookingBlocks.CROCKPOT, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(CookingBlocks.GINGER_CROP, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(CookingBlocks.WILD_GINGER, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(CookingBlocks.CERAMIC_PLATE, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(CookingBlocks.ROTTEN_PLATE, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(CookingBlocks.SILVER_PLATE, BlockRenderLayer.CUTOUT);
        for (Block crop : new Block[]{net.sevenstars.middleearth.features.farming.stake.StakedCrops.RED_GRAPE_VINE,
                net.sevenstars.middleearth.features.farming.stake.StakedCrops.WHITE_GRAPE_VINE,
                net.sevenstars.middleearth.features.farming.stake.StakedCrops.STAKED_TOMATOES,
                net.sevenstars.middleearth.features.farming.stake.StakedCrops.STAKED_CUCUMBERS,
                net.sevenstars.middleearth.features.farming.stake.StakedCrops.HOP_VINE,
                net.sevenstars.middleearth.features.farming.stake.StakedCrops.STAKED_BEANS,
                net.sevenstars.middleearth.features.farming.stake.StakedCrops.WILD_HOPS,
                net.sevenstars.middleearth.features.farming.stake.StakedCrops.WILD_BEANS}) {
            BlockRenderLayerMap.putBlock(crop, BlockRenderLayer.CUTOUT);
        }
        net.sevenstars.middleearth.features.cooking.brew.client.BrewClient.register();
        BlockEntityRendererFactories.register(net.sevenstars.middleearth.features.cooking.herb.HerbBlocks.DRYING_RACK_ENTITY,
                net.sevenstars.middleearth.features.cooking.herb.DryingRackRenderer::new);
        BlockRenderLayerMap.putBlock(net.sevenstars.middleearth.features.cooking.herb.HerbBlocks.DRYING_RACK, BlockRenderLayer.CUTOUT);
        net.sevenstars.middleearth.features.cooking.herb.HerbBlocks.CROPS.values().forEach(b -> BlockRenderLayerMap.putBlock(b, BlockRenderLayer.CUTOUT));
        net.sevenstars.middleearth.features.cooking.herb.HerbBlocks.WILD.values().forEach(b -> BlockRenderLayerMap.putBlock(b, BlockRenderLayer.CUTOUT));
        BlockRenderLayerMap.putBlock(net.sevenstars.middleearth.features.cooking.barley.BarleyBlocks.BARLEY_CROP, BlockRenderLayer.CUTOUT);
        BlockRenderLayerMap.putBlock(net.sevenstars.middleearth.features.cooking.barley.BarleyBlocks.WILD_BARLEY, BlockRenderLayer.CUTOUT);
        for (net.minecraft.block.Block b : new net.minecraft.block.Block[]{net.sevenstars.middleearth.features.cooking.berry.BerryBlocks.RASPBERRY_BUSH, net.sevenstars.middleearth.features.cooking.berry.BerryBlocks.BLACKBERRY_BUSH,
                net.sevenstars.middleearth.features.cooking.berry.BerryBlocks.BLUEBERRY_BUSH, net.sevenstars.middleearth.features.cooking.plantation.PlantationBlocks.TEA_BUSH, net.sevenstars.middleearth.features.cooking.plantation.PlantationBlocks.COFFEE_BUSH, net.sevenstars.middleearth.features.cooking.berry.BerryBlocks.FIELD_MUSHROOM,
                net.sevenstars.middleearth.features.cooking.lembas.LembasBlocks.LEMBAS_GRAIN_CROP, net.sevenstars.middleearth.features.cooking.lembas.LembasBlocks.WILD_LEMBAS_GRAIN,
                net.sevenstars.middleearth.features.cooking.caraway.CarawayBlocks.CARAWAY_CROP, net.sevenstars.middleearth.features.cooking.caraway.CarawayBlocks.WILD_CARAWAY}) {
            BlockRenderLayerMap.putBlock(b, BlockRenderLayer.CUTOUT);
        }
        // a seasoned dish names its herb
        net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            net.minecraft.item.Item herb = stack.get(net.sevenstars.middleearth.features.cooking.herb.Seasoning.SEASONED);
            if (herb != null) lines.add(Math.min(1, lines.size()), net.minecraft.text.Text.translatable("tooltip.middle-earth.seasoned_with",
                    herb.getName()).formatted(net.minecraft.util.Formatting.DARK_GREEN));
        });
    }
}
