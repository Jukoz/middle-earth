package net.sevenstars.middleearth.client.model.equipment.head.helmets.elves;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModelPartNames;
import net.sevenstars.middleearth.client.model.equipment.head.helmets.HelmetAddonModel;

/**
 * The Fëanorean helm: a rounded cone built up in stepped courses over the head, a finial at the crown, a nasal
 * guard and a horsehair plume falling down the back. Textured by the set's _addition sheet.
 */
public class FeanorianHelmetModel extends HelmetAddonModel {

    public FeanorianHelmetModel(ModelPart root) {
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
        head.addChild("dome_2", ModelPartBuilder.create().uv(0, 9).cuboid(-3.0F, -11.75F, -3.0F, 6.0F, 1.0F, 6.0F, new Dilation(0.4F, 0.0F, 0.4F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("dome_3", ModelPartBuilder.create().uv(32, 9).cuboid(-2.0F, -12.75F, -2.0F, 4.0F, 1.0F, 4.0F, new Dilation(0.5F, 0.0F, 0.5F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("dome_4", ModelPartBuilder.create().uv(0, 18).cuboid(-1.0F, -13.75F, -1.0F, 2.0F, 1.0F, 2.0F, new Dilation(0.5F, 0.0F, 0.5F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("finial", ModelPartBuilder.create().uv(0, 27).cuboid(-0.5F, -15.5F, -0.5F, 1.0F, 2.0F, 1.0F, new Dilation(0.15F, 0.0F, 0.15F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("nasal", ModelPartBuilder.create().uv(4, 27).cuboid(-0.5F, -6.4F, -5.3F, 1.0F, 4.0F, 1.0F, new Dilation(0.1F, 0.0F, 0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        head.addChild("plume", ModelPartBuilder.create().uv(12, 27).cuboid(0.0F, -16.0F, -1.0F, 0.0F, 16.0F, 10.0F, new Dilation(0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData body = root.addChild(EntityModelPartNames.BODY, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightarm = root.addChild(EntityModelPartNames.RIGHT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftarm = root.addChild(EntityModelPartNames.LEFT_ARM, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData rightleg = root.addChild(EntityModelPartNames.RIGHT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        ModelPartData leftleg = root.addChild(EntityModelPartNames.LEFT_LEG, ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));

        return TexturedModelData.of(modelData, 64, 64);
    }
}
