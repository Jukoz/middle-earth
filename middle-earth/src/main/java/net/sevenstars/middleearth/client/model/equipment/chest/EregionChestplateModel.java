package net.sevenstars.middleearth.client.model.equipment.chest;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModelPartNames;

/**
 * The Eregion cuirass's add-on: a short mantle of gold scale over each shoulder, and a skirt of single-face
 * tassets hung from the belt, one before and behind each thigh, one on each side and one at the middle front
 * and back. Each tasset leans out from the leg so it clears it when walking.
 */
public class EregionChestplateModel extends ChestplateAddonModel {

    public EregionChestplateModel(ModelPart root) {
        super(root);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        ModelPartData head = root.addChild(EntityModelPartNames.HEAD, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild(EntityModelPartNames.HAT, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData body = root.addChild(EntityModelPartNames.BODY, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        body.addChild("front_mid_tasset", ModelPartBuilder.create().uv(8, 46).cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 8.0F, 0.0F, new Dilation(0.0F)),
                ModelTransform.of(0.0F, 10.5F, -2.95F, -0.15F, 0.0F, 0.0F));
        body.addChild("back_mid_tasset", ModelPartBuilder.create().uv(8, 46).cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 8.0F, 0.0F, new Dilation(0.0F)),
                ModelTransform.of(0.0F, 10.5F, 2.95F, -0.15F, 3.1416F, 0.0F));
        ModelPartData rightarm = root.addChild(EntityModelPartNames.RIGHT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        rightarm.addChild("right_mantle", ModelPartBuilder.create().uv(0, 36).cuboid(-4.0F, -3.6F, -3.0F, 6.0F, 4.0F, 6.0F, new Dilation(0.15F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftarm = root.addChild(EntityModelPartNames.LEFT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        leftarm.addChild("left_mantle", ModelPartBuilder.create().uv(0, 36).mirrored().cuboid(-2.0F, -3.6F, -3.0F, 6.0F, 4.0F, 6.0F, new Dilation(0.15F)).mirrored(false),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightleg = root.addChild(EntityModelPartNames.RIGHT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        rightleg.addChild("right_front_tasset", ModelPartBuilder.create().uv(0, 46).cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 8.0F, 0.0F, new Dilation(0.0F)),
                ModelTransform.of(-1.0F, -1.5F, -2.88F, -0.15F, 0.0F, 0.2F));
        rightleg.addChild("right_back_tasset", ModelPartBuilder.create().uv(0, 46).cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 8.0F, 0.0F, new Dilation(0.0F)),
                ModelTransform.of(-1.0F, -1.5F, 2.88F, -0.15F, 3.1416F, 0.2F));
        rightleg.addChild("right_side_tasset", ModelPartBuilder.create().uv(16, 46).cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 7.0F, 0.0F, new Dilation(0.0F)),
                ModelTransform.of(-2.95F, 0.5F, 0.0F, -0.15F, 1.5708F, 0.0F));
        ModelPartData leftleg = root.addChild(EntityModelPartNames.LEFT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        leftleg.addChild("left_front_tasset", ModelPartBuilder.create().uv(0, 46).mirrored().cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 8.0F, 0.0F, new Dilation(0.0F)).mirrored(false),
                ModelTransform.of(1.0F, -1.5F, -2.88F, -0.15F, 0.0F, -0.2F));
        leftleg.addChild("left_back_tasset", ModelPartBuilder.create().uv(0, 46).mirrored().cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 8.0F, 0.0F, new Dilation(0.0F)).mirrored(false),
                ModelTransform.of(1.0F, -1.5F, 2.88F, -0.15F, 3.1416F, -0.2F));
        leftleg.addChild("left_side_tasset", ModelPartBuilder.create().uv(16, 46).mirrored().cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 7.0F, 0.0F, new Dilation(0.0F)).mirrored(false),
                ModelTransform.of(2.95F, 0.5F, 0.0F, -0.15F, -1.5708F, 0.0F));

        return TexturedModelData.of(modelData, 64, 64);
    }
}
