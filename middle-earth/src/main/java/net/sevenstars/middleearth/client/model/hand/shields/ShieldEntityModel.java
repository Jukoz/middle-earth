package net.sevenstars.middleearth.client.model.hand.shields;

import net.minecraft.client.model.*;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.util.Unit;

public class ShieldEntityModel extends Model<Unit> {
    private final ModelPart plate;
    private final ModelPart handle;

    public ShieldEntityModel(ModelPart root) {
        super(root, RenderLayers::entitySolid);
        this.plate = root.getChild("plate");
        this.handle = root.getChild("handle");
    }

    public static TexturedModelData getHeaterTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData modelPartData = modelData.getRoot();

        modelPartData.addChild("plate", ModelPartBuilder.create().uv(0, 0).cuboid(-6.0F, -7.0F, -2.0F, 12.0F, 10.0F, 1.0F, new Dilation(0.0F))
                .uv(1, 11).cuboid(-5.0F, 3.0F, -2.0F, 10.0F, 2.0F, 1.0F, new Dilation(0.0F))
                .uv(2, 14).cuboid(-4.0F, 5.0F, -2.0F, 8.0F, 2.0F, 1.0F, new Dilation(0.0F))
                .uv(3, 17).mirrored().cuboid(-3.0F, 7.0F, -2.0F, 6.0F, 1.0F, 1.0F, new Dilation(0.0F)).mirrored(false)
                .uv(5, 19).mirrored().cuboid(-2.0F, 8.0F, -2.0F, 4.0F, 1.0F, 1.0F, new Dilation(0.0F)).mirrored(false)
                .uv(7, 21).mirrored().cuboid(-1.0F, 9.0F, -2.0F, 2.0F, 1.0F, 1.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.NONE);

        modelPartData.addChild("handle", ModelPartBuilder.create().uv(26, 0).mirrored().cuboid(-1.0F, -3.0F, -1.0F, 2.0F, 6.0F, 6.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.NONE);
        return TexturedModelData.of(modelData, 64, 64);
    }

    public static TexturedModelData getKiteTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData modelPartData = modelData.getRoot();

        modelPartData.addChild("handle", ModelPartBuilder.create().uv(38, 0).cuboid(-1.0F, -3.0F, -1.0F, 2.0F, 6.0F, 6.0F, new Dilation(0.0F)), ModelTransform.NONE);

        modelPartData.addChild("plate", ModelPartBuilder.create().uv(14, 0).cuboid(-2.0F, -8.0F, -2.0F, 4.0F, 19.0F, 1.0F, new Dilation(0.0F))
                .uv(24, 1).cuboid(2.0F, -7.0F, -2.0F, 2.0F, 13.0F, 1.0F, new Dilation(0.0F))
                .uv(8, 1).cuboid(-4.0F, -7.0F, -2.0F, 2.0F, 13.0F, 1.0F, new Dilation(0.0F))
                .uv(30, 2).cuboid(4.0F, -6.0F, -2.0F, 1.0F, 9.0F, 1.0F, new Dilation(0.0F))
                .uv(4, 2).cuboid(-5.0F, -6.0F, -2.0F, 1.0F, 9.0F, 1.0F, new Dilation(0.0F))
                .uv(34, 4).cuboid(5.0F, -4.0F, -2.0F, 1.0F, 4.0F, 1.0F, new Dilation(0.0F))
                .uv(0, 4).cuboid(-6.0F, -4.0F, -2.0F, 1.0F, 4.0F, 1.0F, new Dilation(0.0F))
                .uv(24, 15).cuboid(2.0F, 6.0F, -2.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F))
                .uv(10, 15).cuboid(-3.0F, 6.0F, -2.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F))
                .uv(15, 20).cuboid(-1.0F, 11.0F, -2.0F, 2.0F, 2.0F, 1.0F, new Dilation(0.0F)), ModelTransform.NONE);

        return TexturedModelData.of(modelData, 64, 64);
    }

    public static TexturedModelData getRoundTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData modelPartData = modelData.getRoot();

        modelPartData.addChild("handle", ModelPartBuilder.create().uv(17, 17).cuboid(-1.0F, -3.0F, -1.0F, 2.0F, 6.0F, 6.0F, new Dilation(0.0F)), ModelTransform.NONE);

        modelPartData.addChild("plate", ModelPartBuilder.create().uv(0, 6).cuboid(-8.0F, -2.0F, -2.0F, 1.0F, 4.0F, 1.0F, new Dilation(0.0F))
                .uv(46, 6).cuboid(7.0F, -2.0F, -2.0F, 1.0F, 4.0F, 1.0F, new Dilation(0.0F))
                .uv(4, 4).cuboid(-7.0F, -4.0F, -2.0F, 1.0F, 8.0F, 1.0F, new Dilation(0.0F))
                .uv(42, 4).cuboid(6.0F, -4.0F, -2.0F, 1.0F, 8.0F, 1.0F, new Dilation(0.0F))
                .uv(8, 2).cuboid(-6.0F, -6.0F, -2.0F, 2.0F, 12.0F, 1.0F, new Dilation(0.0F))
                .uv(36, 2).cuboid(4.0F, -6.0F, -2.0F, 2.0F, 12.0F, 1.0F, new Dilation(0.0F))
                .uv(14, 1).cuboid(-4.0F, -7.0F, -2.0F, 2.0F, 14.0F, 1.0F, new Dilation(0.0F))
                .uv(30, 1).cuboid(2.0F, -7.0F, -2.0F, 2.0F, 14.0F, 1.0F, new Dilation(0.0F))
                .uv(20, 0).cuboid(-2.0F, -8.0F, -2.0F, 4.0F, 16.0F, 1.0F, new Dilation(0.0F)), ModelTransform.NONE);

        return TexturedModelData.of(modelData, 64, 64);
    }

    public ModelPart getHandle() {
        return handle;
    }

    public ModelPart getPlate() {
        return plate;
    }
}
