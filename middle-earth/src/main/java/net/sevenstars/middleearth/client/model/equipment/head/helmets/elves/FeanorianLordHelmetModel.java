package net.sevenstars.middleearth.client.model.equipment.head.helmets.elves;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModelPartNames;
import net.sevenstars.middleearth.client.model.equipment.head.helmets.HelmetAddonModel;

/**
 * The Fëanorean lord's helm: the same stepped cone with a shorter nasal below the jewelled brow band, and a
 * crest of plumes that rises over the crown and fans out to either side.
 */
public class FeanorianLordHelmetModel extends HelmetAddonModel {

    public FeanorianLordHelmetModel(ModelPart root) {
        super(root);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = new ModelData();
        ModelPartData root = modelData.getRoot();

        ModelPartData head = root.addChild(EntityModelPartNames.HEAD, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild(EntityModelPartNames.HAT, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("dome_0", ModelPartBuilder.create().uv(0, 0).cuboid(-4.0F, -9.75F, -4.0F, 8.0F, 1.0F, 8.0F, new Dilation(0.4F, 0.0F, 0.4F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("dome_1", ModelPartBuilder.create().uv(32, 0).cuboid(-4.0F, -10.75F, -4.0F, 8.0F, 1.0F, 8.0F, new Dilation(0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("dome_2", ModelPartBuilder.create().uv(0, 9).cuboid(-3.0F, -11.75F, -3.0F, 6.0F, 1.0F, 6.0F, new Dilation(0.3F, 0.0F, 0.3F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("dome_3", ModelPartBuilder.create().uv(32, 9).cuboid(-2.0F, -12.75F, -2.0F, 4.0F, 1.0F, 4.0F, new Dilation(0.2F, 0.0F, 0.2F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("nasal", ModelPartBuilder.create().uv(4, 27).cuboid(-0.5F, -5.3F, -5.3F, 1.0F, 3.0F, 1.0F, new Dilation(0.1F, 0.0F, 0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("crest", ModelPartBuilder.create().uv(32, 27).cuboid(0.0F, -22.0F, -6.0F, 0.0F, 16.0F, 16.0F, new Dilation(0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("crest_fan", ModelPartBuilder.create().uv(0, 40).cuboid(-7.0F, -20.0F, 1.5F, 14.0F, 9.0F, 0.0F, new Dilation(0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData body = root.addChild(EntityModelPartNames.BODY, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightarm = root.addChild(EntityModelPartNames.RIGHT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftarm = root.addChild(EntityModelPartNames.LEFT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightleg = root.addChild(EntityModelPartNames.RIGHT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftleg = root.addChild(EntityModelPartNames.LEFT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));

        return TexturedModelData.of(modelData, 64, 64);
    }
}
