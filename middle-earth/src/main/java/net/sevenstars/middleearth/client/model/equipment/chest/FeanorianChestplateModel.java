package net.sevenstars.middleearth.client.model.equipment.chest;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModelPartNames;

/**
 * The Fëanorean cuirass's arm harness: a single plate over each shoulder, tucked under the cloak's shoulder
 * drapes, and a vambrace on each forearm. The left arm mirrors the right on the same texels.
 */
public class FeanorianChestplateModel extends ChestplateAddonModel {

    public FeanorianChestplateModel(ModelPart root) {
        super(root);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        ModelPartData head = root.addChild(EntityModelPartNames.HEAD, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild(EntityModelPartNames.HAT, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData body = root.addChild(EntityModelPartNames.BODY, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightarm = root.addChild(EntityModelPartNames.RIGHT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        rightarm.addChild("right_pauldron", ModelPartBuilder.create().uv(32, 27).cuboid(-4.0F, -3.4F, -3.0F, 5.0F, 4.0F, 6.0F, new Dilation(0.3F, 0.1F, 0.15F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        rightarm.addChild("right_vambrace", ModelPartBuilder.create().uv(0, 53).cuboid(-3.0F, 4.0F, -2.0F, 4.0F, 5.0F, 4.0F, new Dilation(1.1F, 0.0F, 1.1F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftarm = root.addChild(EntityModelPartNames.LEFT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        leftarm.addChild("left_pauldron", ModelPartBuilder.create().uv(32, 27).mirrored().cuboid(-1.0F, -3.4F, -3.0F, 5.0F, 4.0F, 6.0F, new Dilation(0.3F, 0.1F, 0.15F)).mirrored(false),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        leftarm.addChild("left_vambrace", ModelPartBuilder.create().uv(0, 53).mirrored().cuboid(-1.0F, 4.0F, -2.0F, 4.0F, 5.0F, 4.0F, new Dilation(1.1F, 0.0F, 1.1F)).mirrored(false),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightleg = root.addChild(EntityModelPartNames.RIGHT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftleg = root.addChild(EntityModelPartNames.LEFT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));

        return TexturedModelData.of(modelData, 64, 64);
    }
}
