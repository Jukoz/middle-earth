package net.sevenstars.middleearth.client.model.equipment.head.helmets.elves;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.model.EntityModelPartNames;

// The asset repo's Noldorin helmet (Imladris and Lindon sets): the Lorien crest and spine plus a lower neck guard and a
// small brow crest. The addition texture decides which of the parts show.
public class NoldorinHelmetModel extends LorienHelmetModel {

    public NoldorinHelmetModel(ModelPart root) {
        super(root);
    }

    public static TexturedModelData getTexturedModelData() {
        ModelData modelData = getModelData();
        ModelPartData head = modelData.getRoot().getChild(EntityModelPartNames.HEAD);

        head.addChild("lower_extension", ModelPartBuilder.create()
                        .uv(0, 11).cuboid(-4.0F, 0.85F, -4.0F, 8.0F, 8.0F, 8.0F, new Dilation(0.55F))
                        .uv(32, 11).cuboid(-4.0F, 1.65F, -4.0F, 8.0F, 8.0F, 8.0F, new Dilation(0.95F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));

        head.addChild("crest", ModelPartBuilder.create()
                        .uv(37, 41).cuboid(0.0F, -14.9F, -8.3F, 0.0F, 7.0F, 13.0F, new Dilation(0.0F)),
                ModelTransform.origin(0.0F, 0.0F, 0.0F));

        return TexturedModelData.of(modelData, 64, 64);
    }
}
