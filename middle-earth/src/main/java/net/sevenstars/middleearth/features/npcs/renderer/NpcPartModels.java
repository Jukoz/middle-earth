package net.sevenstars.middleearth.features.npcs.renderer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.sevenstars.middleearth.entity.EntityModelLayersME;

// Each is vanilla's biped skeleton emptied, with cuboids on one part, so the biped model poses it like the body
@Environment(EnvType.CLIENT)
public final class NpcPartModels {
    public static final EntityModelLayer NPC_HAIR = EntityModelLayersME.registerEntityModelLayer("npc_hair", hair());
    public static final EntityModelLayer NPC_EAR = EntityModelLayersME.registerEntityModelLayer("npc_ear", ear());
    public static final EntityModelLayer NPC_NOSE = EntityModelLayersME.registerEntityModelLayer("npc_nose", nose());
    public static final EntityModelLayer NPC_FEET = EntityModelLayersME.registerEntityModelLayer("npc_feet", feet());

    private NpcPartModels() {
    }

    public static TexturedModelData hair() {
        ModelPartBuilder head = ModelPartBuilder.create()
                .uv(0, 0).cuboid(-4.0f, 0.0f, -4.0f, 8, 11, 8, Dilation.NONE)
                .uv(32, 0).cuboid(-4.0f, 1.0f, -4.0f, 8, 11, 8, Dilation.NONE.add(0.5f))
                .uv(37, 37).cuboid(-6.5f, -3.5f, -4.1f, 14.0f, 25.0f, -0.5f, Dilation.NONE.add(0.25f));
        ModelData data = skeleton();
        data.getRoot().addChild("head", head, ModelTransform.NONE);
        return TexturedModelData.of(data, 64, 64);
    }

    public static TexturedModelData ear() {
        ModelData data = skeleton();
        ModelPartData head = data.getRoot().getChild("head");
        head.addChild("ear_right", ModelPartBuilder.create().uv(0, 6).cuboid(3.5f, -8.0f, 2.0f, 7.0f, 6.0f, 0.0f),
                ModelTransform.rotation(0.0f, (float) Math.toRadians(-160), 0.0f));
        head.addChild("ear_left", ModelPartBuilder.create().uv(0, 6).cuboid(3.5f, -8.0f, -2.0f, 7.0f, 6.0f, 0.0f),
                ModelTransform.rotation(0.0f, (float) Math.toRadians(-20), 0.0f));
        return TexturedModelData.of(data, 16, 16);
    }

    // The four shapes overlap on one head; the texture only has pixels on the one the race uses
    public static TexturedModelData nose() {
        ModelPartBuilder head = ModelPartBuilder.create()
                .uv(0, 2).cuboid(-1.0f, -4.0f, -4.5f, 2, 2, 1)
                .uv(0, 6).cuboid(-1.0f, -4.0f, -6.0f, 2, 4, 2)
                .uv(11, 0).cuboid(-2.0f, -6.0f, -5.0f, 4, 3, 1)
                .uv(11, 5).cuboid(-2.0f, -5.0f, -5.0f, 4, 3, 1);
        ModelData data = skeleton();
        data.getRoot().addChild("head", head, ModelTransform.NONE);
        return TexturedModelData.of(data, 32, 32);
    }

    public static TexturedModelData feet() {
        ModelPartBuilder rightLeg = ModelPartBuilder.create().uv(0, 4).mirrored().cuboid(-2.0f, 10.0f, -4.0f, 4, 2, 2);
        ModelPartBuilder leftLeg = ModelPartBuilder.create().uv(0, 4).cuboid(-2.0f, 10.0f, -4.0f, 4, 2, 2);
        ModelData data = skeleton();
        ModelPartData root = data.getRoot();
        root.addChild("right_leg", rightLeg, ModelTransform.origin(-1.9f, 12.0f, 0.0f));
        root.addChild("left_leg", leftLeg, ModelTransform.origin(1.9f, 12.0f, 0.0f));
        return TexturedModelData.of(data, 16, 16);
    }

    private static ModelData skeleton() {
        ModelData data = BipedEntityModel.getModelData(Dilation.NONE, 0.0f);
        data.getRoot().resetChildrenParts();
        return data;
    }
}
