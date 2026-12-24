package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.AbstractHorseEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.equipment.EquipmentModel;
import net.minecraft.client.render.entity.feature.SaddleFeatureRenderer;
import net.minecraft.client.render.entity.model.AbstractHorseEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.HorseSaddleEntityModel;
import net.minecraft.client.render.entity.state.DonkeyEntityRenderState;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

// Shire pony: the horse rig and its animations, rebuilt at pony proportions so texels stay the size of everything
// else's. The saddle is the vanilla horse saddle on parts laid out for the pony's back and head.
public class ShirePonyRenderer extends AbstractHorseEntityRenderer<ShirePonyEntity, ShirePonyRenderer.State, ShirePonyRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("shire_pony"), "main");
    public static final EntityModelLayer BABY_LAYER = new EntityModelLayer(MiddleEarth.id("shire_pony_baby"), "main");
    public static final EntityModelLayer SADDLE_LAYER = new EntityModelLayer(MiddleEarth.id("shire_pony"), "saddle");
    public static final EntityModelLayer BABY_SADDLE_LAYER = new EntityModelLayer(MiddleEarth.id("shire_pony_baby"), "saddle");
    private static final String[] COATS = {"bay", "chestnut", "grey", "black", "dun", "bay_blaze"};
    private static final Identifier[] TEXTURES = new Identifier[COATS.length];

    static {
        for (int i = 0; i < COATS.length; i++) TEXTURES[i] = MiddleEarth.id("textures/entity/shire_pony/" + COATS[i] + ".png");
    }

    public ShirePonyRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(LAYER)), new Model(context.getPart(BABY_LAYER)));
        addFeature(new SaddleFeatureRenderer<>(this, context.getEquipmentRenderer(), EquipmentModel.LayerType.HORSE_SADDLE,
            state -> state.saddleStack, new HorseSaddleEntityModel(context.getPart(SADDLE_LAYER)),
            new HorseSaddleEntityModel(context.getPart(BABY_SADDLE_LAYER))));
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(ShirePonyEntity pony, State state, float tickProgress) {
        super.updateRenderState(pony, state, tickProgress);
        state.hasChest = pony.hasChest();
        state.coat = pony.getCoat();
    }

    @Override
    public Identifier getTexture(State state) {
        return TEXTURES[state.coat];
    }

    public static class State extends DonkeyEntityRenderState {
        public int coat;
    }

    public static class Model extends AbstractHorseEntityModel<State> {
        private final ModelPart leftChest = body.getChild("left_chest");
        private final ModelPart rightChest = body.getChild("right_chest");

        public Model(ModelPart root) {
            super(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            leftChest.visible = rightChest.visible = state.hasChest;
        }

        public static TexturedModelData getTexturedModelData() {
            return TexturedModelData.of(pony(true), 128, 64);
        }

        /** The pony's part tree with no cuboids, for layers that hang their own pieces on it. */
        public static ModelData getEmptyModelData() {
            return pony(false);
        }

        public static TexturedModelData getBabyTexturedModelData() {
            return TexturedModelData.of(pony(true), 128, 64).transform(BABY_TRANSFORMER);
        }

        // the saddle layer keeps the pony's parts empty and only adds the tack, posed for the pony's back and head
        public static TexturedModelData getSaddleTexturedModelData(boolean baby) {
            ModelData data = pony(false);
            ModelPartData body = data.getRoot().getChild("body");
            ModelPartData head = data.getRoot().getChild("head_parts");
            body.addChild("saddle", ModelPartBuilder.create().uv(26, 0).cuboid(-5, -8, -9, 10, 9, 9, new Dilation(0.5F)), ModelTransform.NONE);
            head.addChild("left_saddle_mouth", ModelPartBuilder.create().uv(29, 5).cuboid(2, -9, -6, 1, 2, 2), ModelTransform.NONE);
            head.addChild("right_saddle_mouth", ModelPartBuilder.create().uv(29, 5).cuboid(-3, -9, -6, 1, 2, 2), ModelTransform.NONE);
            head.addChild("left_saddle_line", ModelPartBuilder.create().uv(32, 2).cuboid(3.1F, -6, -8, 0, 3, 16),
                ModelTransform.rotation((float) (-Math.PI / 6), 0, 0));
            head.addChild("right_saddle_line", ModelPartBuilder.create().uv(32, 2).cuboid(-3.1F, -6, -8, 0, 3, 16),
                ModelTransform.rotation((float) (-Math.PI / 6), 0, 0));
            head.addChild("head_saddle", ModelPartBuilder.create().uv(1, 1).cuboid(-3, -11, -1.9F, 6, 5, 6, new Dilation(0.22F)), ModelTransform.NONE);
            head.addChild("mouth_saddle_wrap", ModelPartBuilder.create().uv(19, 0).cuboid(-2, -11, -4, 4, 5, 2, new Dilation(0.2F)), ModelTransform.NONE);
            TexturedModelData saddle = TexturedModelData.of(data, 64, 64);
            return baby ? saddle.transform(BABY_TRANSFORMER) : saddle;
        }

        /*
         * Pony proportions on the horse rig (horse in brackets): legs 7 (11), body 10x9x18 (10x10x22), a neck 6 wide (4),
         * a shaggy 3-wide mane with a forelock, and a tail that nearly reaches the ground. The head keeps the horse's
         * shape so the vanilla bridle fits. Sheet is 128x64, every texel one model pixel.
         */
        private static ModelData pony(boolean skin) {
            ModelData data = new ModelData();
            ModelPartData root = data.getRoot();
            ModelPartData body = root.addChild("body",
                part(skin, 0, 0, false, -5, -8, -14, 10, 9, 18, new Dilation(0.05F)), ModelTransform.origin(0, 16, 4));
            ModelPartData headParts = root.addChild("head_parts",
                part(skin, 56, 0, false, -3, -6, -2, 6, 11, 7, Dilation.NONE), ModelTransform.of(0, 9, -10, (float) (Math.PI / 6), 0, 0));
            ModelPartData head = headParts.addChild("head", part(skin, 82, 0, false, -3, -11, -2, 6, 5, 7, Dilation.NONE), ModelTransform.NONE);
            headParts.addChild("mane", part(skin, 56, 18, false, -1.5F, -11, 5.01F, 3, 16, 3, Dilation.NONE), ModelTransform.NONE);
            headParts.addChild("upper_mouth", part(skin, 108, 0, false, -2, -11, -7, 4, 5, 5, Dilation.NONE), ModelTransform.NONE);
            head.addChild("forelock", part(skin, 82, 12, false, -2, -12, -2.5F, 4, 3, 2, Dilation.NONE), ModelTransform.NONE);
            head.addChild("left_ear", part(skin, 94, 12, false, 0.55F, -13, 4, 2, 3, 1, new Dilation(-0.001F)), ModelTransform.NONE);
            head.addChild("right_ear", part(skin, 94, 12, false, -2.55F, -13, 4, 2, 3, 1, new Dilation(-0.001F)), ModelTransform.NONE);
            root.addChild("left_hind_leg", part(skin, 80, 18, true, -3, -1.01F, -1, 4, 7, 4, Dilation.NONE), ModelTransform.origin(4, 18, 5));
            root.addChild("right_hind_leg", part(skin, 80, 18, false, -1, -1.01F, -1, 4, 7, 4, Dilation.NONE), ModelTransform.origin(-4, 18, 5));
            root.addChild("left_front_leg", part(skin, 80, 18, true, -3, -1.01F, -1.9F, 4, 7, 4, Dilation.NONE), ModelTransform.origin(4, 18, -8));
            root.addChild("right_front_leg", part(skin, 80, 18, false, -1, -1.01F, -1.9F, 4, 7, 4, Dilation.NONE), ModelTransform.origin(-4, 18, -8));
            body.addChild("tail", part(skin, 68, 18, false, -1.5F, 0, 0, 3, 15, 3, Dilation.NONE),
                ModelTransform.of(0, -6, 3, (float) (Math.PI / 6), 0, 0));
            ModelPartBuilder chest = part(skin, 96, 18, false, -4, 0, -2, 8, 8, 3, Dilation.NONE);
            body.addChild("left_chest", chest, ModelTransform.of(6, -8, 0, 0, (float) (-Math.PI / 2), 0));
            body.addChild("right_chest", chest, ModelTransform.of(-6, -8, 0, 0, (float) (Math.PI / 2), 0));
            return data;
        }

        private static ModelPartBuilder part(boolean skin, int u, int v, boolean mirrored, float x, float y, float z,
                                             float sx, float sy, float sz, Dilation dilation) {
            ModelPartBuilder builder = ModelPartBuilder.create();
            if (!skin) return builder;
            if (mirrored) builder.mirrored();
            return builder.uv(u, v).cuboid(x, y, z, sx, sy, sz, dilation);
        }
    }
}
