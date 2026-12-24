package net.sevenstars.middleearth.client.model.equipment.chest.backAttachments;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModelPartNames;

/**
 * The Eregion cloak: one flat sheet behind the back, pinned over the left mantle by a short fold and rising to
 * the underside of the right one before it falls. The sheet swings back as the wearer moves; the fold stays on
 * the shoulder.
 */
public class EregionCloakModel extends CloakCapeModel {

    public EregionCloakModel(ModelPart root) {
        super(root);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        ModelPartData head = root.addChild(EntityModelPartNames.HEAD, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild(EntityModelPartNames.HAT, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData body = root.addChild(EntityModelPartNames.BODY, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData cape = body.addChild("cape", ModelPartBuilder.create(), ModelTransform.origin(0.0F, -2.0F, 3.25F));
        cape.addChild("drape", ModelPartBuilder.create().uv(0, 0).cuboid(-4.5F, 0.0F, 0.0F, 11.0F, 23.0F, 0.0F, new Dilation(0.0F)),
                ModelTransform.of(0.0F, 0.0F, 0.0F, 0.1F, -0.1F, 0.0F));
        body.addChild("shoulder_fold", ModelPartBuilder.create().uv(30, 0).cuboid(4.5F, -1.95F, 0.4F, 3.0F, 0.0F, 3.5F, new Dilation(0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightarm = root.addChild(EntityModelPartNames.RIGHT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftarm = root.addChild(EntityModelPartNames.LEFT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightleg = root.addChild(EntityModelPartNames.RIGHT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftleg = root.addChild(EntityModelPartNames.LEFT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));

        return TexturedModelData.of(modelData, 64, 64);
    }
}
