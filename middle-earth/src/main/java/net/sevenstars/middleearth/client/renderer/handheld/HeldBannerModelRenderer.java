package net.sevenstars.middleearth.client.renderer.handheld;

import com.mojang.serialization.MapCodec;
import net.minecraft.client.render.TexturedRenderLayers;
import net.minecraft.client.render.item.model.special.SpecialModelRenderer;
import net.minecraft.client.render.model.ModelBaker;
import net.minecraft.client.texture.SpriteHolder;
import net.sevenstars.middleearth.MiddleEarthClient;
import net.sevenstars.middleearth.client.model.hand.HeldBannerEntityModel;

public class HeldBannerModelRenderer extends PatternedModelRenderer {
    public HeldBannerModelRenderer(SpriteHolder spriteHolder, HeldBannerEntityModel model) {
        super(spriteHolder, model, model.getPole(), model.getBanner(),
                new Sprites(ModelBaker.BANNER_BASE, ModelBaker.BANNER_BASE, TexturedRenderLayers.BANNER_BASE, TexturedRenderLayers::getBannerPatternTextureId));
    }

    public record Unbaked() implements SpecialModelRenderer.Unbaked {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public MapCodec<Unbaked> getCodec() {
            return CODEC;
        }

        @Override
        public SpecialModelRenderer<?> bake(SpecialModelRenderer.BakeContext context) {
            return new HeldBannerModelRenderer(context.spriteHolder(), new HeldBannerEntityModel(context.entityModelSet().getModelPart(MiddleEarthClient.HELD_BANNER_LAYER)));
        }
    }
}
