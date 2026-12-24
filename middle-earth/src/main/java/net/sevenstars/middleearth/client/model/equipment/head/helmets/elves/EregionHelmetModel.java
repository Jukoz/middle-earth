package net.sevenstars.middleearth.client.model.equipment.head.helmets.elves;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModelPartNames;
import net.sevenstars.middleearth.client.model.equipment.head.helmets.HelmetAddonModel;

/**
 * The Eregion helm: a silver star at the front of the crown whose lowest point runs down as the nasal, gold
 * leaves swept up and back from the brow and down the cheeks, a crest rising over the crown, and a veil of gold
 * scale hung from the nose just in front of the face. Every leaf is a single angled face.
 */
public class EregionHelmetModel extends HelmetAddonModel {

    public EregionHelmetModel(ModelPart root) {
        super(root);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        ModelPartData head = root.addChild(EntityModelPartNames.HEAD, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild(EntityModelPartNames.HAT, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("veil", ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, -2.75F, -4.72F, 8.0F, 7.0F, 0.0F, new Dilation(0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("right_brow_leaf_0", ModelPartBuilder.create().uv(8, 15).cuboid(-1.5F, -7.0F, 0.0F, 3.0F, 7.0F, 0.0F, new Dilation(0.0F)),
                ModelTransform.of(-0.7F, -5.9F, -5.6F, -0.1F, 0.0F, -0.35F));
        head.addChild("right_brow_leaf_1", ModelPartBuilder.create().uv(14, 15).cuboid(-1.5F, -7.0F, 0.0F, 3.0F, 7.0F, 0.0F, new Dilation(0.0F)),
                ModelTransform.of(-1.6F, -5.9F, -6.3F, -0.3F, 0.0F, -0.9F));
        head.addChild("left_brow_leaf_0", ModelPartBuilder.create().uv(8, 15).mirrored().cuboid(-1.5F, -7.0F, 0.0F, 3.0F, 7.0F, 0.0F, new Dilation(0.0F)).mirrored(false),
                ModelTransform.of(0.7F, -5.9F, -5.6F, -0.1F, 0.0F, 0.35F));
        head.addChild("left_brow_leaf_1", ModelPartBuilder.create().uv(14, 15).mirrored().cuboid(-1.5F, -7.0F, 0.0F, 3.0F, 7.0F, 0.0F, new Dilation(0.0F)).mirrored(false),
                ModelTransform.of(1.6F, -5.9F, -6.3F, -0.3F, 0.0F, 0.9F));
        head.addChild("right_leaf_0", ModelPartBuilder.create().uv(0, 15).cuboid(0.0F, -7.0F, -1.5F, 0.0F, 7.0F, 3.0F, new Dilation(0.0F)),
                ModelTransform.of(-4.7F, -3.6F, -4.0F, -0.55F, 0.0F, -0.3F));
        head.addChild("right_leaf_1", ModelPartBuilder.create().uv(0, 15).cuboid(0.0F, -7.0F, -1.5F, 0.0F, 7.0F, 3.0F, new Dilation(0.0F)),
                ModelTransform.of(-4.7F, -5.4F, -1.6F, -0.85F, 0.0F, -0.35F));
        head.addChild("right_leaf_2", ModelPartBuilder.create().uv(0, 15).cuboid(0.0F, -7.0F, -1.5F, 0.0F, 7.0F, 3.0F, new Dilation(0.0F)),
                ModelTransform.of(-4.4F, -7.0F, 1.0F, -1.15F, 0.0F, -0.4F));
        head.addChild("left_leaf_0", ModelPartBuilder.create().uv(0, 15).mirrored().cuboid(0.0F, -7.0F, -1.5F, 0.0F, 7.0F, 3.0F, new Dilation(0.0F)).mirrored(false),
                ModelTransform.of(4.7F, -3.6F, -4.0F, -0.55F, 0.0F, 0.3F));
        head.addChild("left_leaf_1", ModelPartBuilder.create().uv(0, 15).mirrored().cuboid(0.0F, -7.0F, -1.5F, 0.0F, 7.0F, 3.0F, new Dilation(0.0F)).mirrored(false),
                ModelTransform.of(4.7F, -5.4F, -1.6F, -0.85F, 0.0F, 0.35F));
        head.addChild("left_leaf_2", ModelPartBuilder.create().uv(0, 15).mirrored().cuboid(0.0F, -7.0F, -1.5F, 0.0F, 7.0F, 3.0F, new Dilation(0.0F)).mirrored(false),
                ModelTransform.of(4.4F, -7.0F, 1.0F, -1.15F, 0.0F, 0.4F));
        head.addChild("crest", ModelPartBuilder.create().uv(20, 10).cuboid(0.0F, -9.0F, -2.0F, 0.0F, 9.0F, 4.0F, new Dilation(0.0F)),
                ModelTransform.of(0.0F, -8.2F, -2.5F, -0.6F, 0.0F, 0.0F));
        head.addChild("star", ModelPartBuilder.create().uv(30, 0).cuboid(-3.5F, -12.0F, -6.0F, 7.0F, 7.0F, 1.0F, new Dilation(0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("nasal", ModelPartBuilder.create().uv(48, 0).cuboid(-0.5F, -5.0F, -6.0F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData body = root.addChild(EntityModelPartNames.BODY, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightarm = root.addChild(EntityModelPartNames.RIGHT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftarm = root.addChild(EntityModelPartNames.LEFT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightleg = root.addChild(EntityModelPartNames.RIGHT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftleg = root.addChild(EntityModelPartNames.LEFT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));

        return TexturedModelData.of(modelData, 64, 64);
    }
}
