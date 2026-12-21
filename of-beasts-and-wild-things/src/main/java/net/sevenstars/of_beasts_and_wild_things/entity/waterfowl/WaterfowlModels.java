package net.sevenstars.of_beasts_and_wild_things.entity.waterfowl;

import net.minecraft.client.model.*;

/** Generated from the asset repo's duck and goose bbmodels; both share one rig, so the goose animations drive the duck too. */
public final class WaterfowlModels {
    private WaterfowlModels() {}

    public static TexturedModelData duck() {
        ModelData data = new ModelData();
        ModelPartData parts = data.getRoot();
        ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(0.0F, 26.0F, 0.0F));
        ModelPartData body = root.addChild("body", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-2.5F, -1.5F, -5.0F, 5.0F, 5.0F, 7.0F, new Dilation(0.0F)), ModelTransform.origin(-0.5F, -6.5F, 0.0F));
        ModelPartData leftwing = body.addChild("leftwing", ModelPartBuilder.create(), ModelTransform.origin(4.0F, -0.75F, -4.5F));
        ModelPartData leftinnerinwg = leftwing.addChild("leftinnerinwg", ModelPartBuilder.create()
                .uv(16, 12).cuboid(-1.5F, -0.75F, -0.5F, 1.0F, 5.0F, 7.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightwing = body.addChild("rightwing", ModelPartBuilder.create(), ModelTransform.origin(-3.0F, -0.75F, -4.5F));
        ModelPartData rightinnerwing = rightwing.addChild("rightinnerwing", ModelPartBuilder.create()
                .uv(0, 12).cuboid(-0.5F, -0.75F, -0.5F, 1.0F, 5.0F, 7.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData headandneck = body.addChild("headandneck", ModelPartBuilder.create(), ModelTransform.origin(0.5F, -2.5F, -2.0F));
        ModelPartData neck = headandneck.addChild("neck", ModelPartBuilder.create()
                .uv(21, 4).cuboid(-1.5F, 1.25F, -3.0F, 3.0F, 1.0F, 2.0F, new Dilation(0.0F)), ModelTransform.origin(-0.5F, -1.25F, 1.0F));
        ModelPartData head = headandneck.addChild("head", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-1.0F, -1.0F, -7.5F, 2.0F, 1.0F, 1.0F, new Dilation(0.0F))
                .uv(9, 12).cuboid(-1.5F, -3.0F, -6.5F, 3.0F, 3.0F, 3.0F, new Dilation(0.0F))
                .uv(23, 0).cuboid(-1.5F, -2.0F, -3.5F, 3.0F, 2.0F, 1.0F, new Dilation(0.0F)), ModelTransform.origin(-0.5F, 0.0F, 2.5F));
        ModelPartData backtail = body.addChild("backtail", ModelPartBuilder.create()
                .uv(0, 24).cuboid(-2.5F, -0.25F, 0.75F, 5.0F, 4.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -1.25F, 1.25F));
        ModelPartData leftleg = root.addChild("leftleg", ModelPartBuilder.create()
                .uv(3, 3).cuboid(0.0F, 0.0F, -0.5F, 1.0F, 1.0F, 1.0F, new Dilation(0.0F))
                .uv(14, 3).cuboid(-0.5F, 1.0F, -2.5F, 3.0F, 0.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(1.0F, -3.0F, -0.5F));
        ModelPartData rightleg = root.addChild("rightleg", ModelPartBuilder.create()
                .uv(0, 2).cuboid(-1.0F, 0.0F, -0.5F, 1.0F, 1.0F, 1.0F, new Dilation(0.0F))
                .uv(14, 0).cuboid(-2.5F, 1.0F, -2.5F, 3.0F, 0.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(-2.0F, -3.0F, -0.5F));
        return TexturedModelData.of(data, 32, 32);
    }

    public static TexturedModelData goose() {
        ModelData data = new ModelData();
        ModelPartData parts = data.getRoot();
        ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(0.0F, 26.0F, 0.0F));
        ModelPartData body = root.addChild("body", ModelPartBuilder.create()
                .uv(1, 1).cuboid(-2.5F, -3.5F, -5.0F, 5.0F, 5.0F, 6.0F, new Dilation(0.0F)), ModelTransform.origin(-0.5F, -6.5F, 0.0F));
        ModelPartData leftwing = body.addChild("leftwing", ModelPartBuilder.create(), ModelTransform.origin(4.0F, -2.75F, -4.5F));
        ModelPartData leftinnerinwg = leftwing.addChild("leftinnerinwg", ModelPartBuilder.create()
                .uv(16, 12).cuboid(-1.5F, -0.75F, -0.5F, 1.0F, 5.0F, 7.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightwing = body.addChild("rightwing", ModelPartBuilder.create(), ModelTransform.origin(-3.0F, -2.75F, -4.5F));
        ModelPartData rightinnerwing = rightwing.addChild("rightinnerwing", ModelPartBuilder.create()
                .uv(0, 12).cuboid(-0.5F, -0.75F, -0.5F, 1.0F, 5.0F, 7.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData headandneck = body.addChild("headandneck", ModelPartBuilder.create(), ModelTransform.origin(0.5F, -2.5F, -2.0F));
        ModelPartData neck = headandneck.addChild("neck", ModelPartBuilder.create()
                .uv(1, 24).cuboid(-1.0F, -4.75F, -4.0F, 2.0F, 6.0F, 2.0F, new Dilation(0.0F))
                .uv(11, 24).cuboid(-1.0F, -0.75F, -5.0F, 2.0F, 4.0F, 1.0F, new Dilation(0.0F)), ModelTransform.origin(-0.5F, -1.25F, 1.0F));
        ModelPartData head = headandneck.addChild("head", ModelPartBuilder.create()
                .uv(18, 24).cuboid(-1.0F, -1.0F, -7.5F, 2.0F, 1.0F, 2.0F, new Dilation(0.0F))
                .uv(-1, 12).cuboid(-1.0F, -2.0F, -6.5F, 2.0F, 1.0F, 1.0F, new Dilation(0.0F))
                .uv(11, 13).cuboid(-1.0F, -2.0F, -5.5F, 2.0F, 2.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(-0.5F, -6.0F, 1.5F));
        ModelPartData backtail = body.addChild("backtail", ModelPartBuilder.create()
                .uv(25, 11).cuboid(-2.5F, -2.25F, -0.25F, 5.0F, 4.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -1.25F, 1.25F));
        ModelPartData leftleg = root.addChild("leftleg", ModelPartBuilder.create()
                .uv(0, 0).cuboid(0.0F, -2.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F))
                .uv(21, 6).cuboid(-1.0F, 1.0F, -2.5F, 3.0F, 0.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(1.0F, -3.0F, -0.5F));
        ModelPartData rightleg = root.addChild("rightleg", ModelPartBuilder.create()
                .uv(3, 3).cuboid(-1.0F, -2.0F, -0.5F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F))
                .uv(21, 9).cuboid(-2.0F, 1.0F, -2.5F, 3.0F, 0.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(-2.0F, -3.0F, -0.5F));
        return TexturedModelData.of(data, 64, 64);
    }
}
