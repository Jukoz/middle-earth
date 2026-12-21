package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.animation.Animation;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.AnimationState;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

// Client side of the wild boar: the assets repo boar (its armour plates left out), trotting, faster on the charge.
public class WildBoarRenderer extends MobEntityRenderer<WildBoarEntity, WildBoarRenderer.State, WildBoarRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("wild_boar"), "main");
    private static final Identifier TEXTURE = MiddleEarth.id("textures/entities/wild_boar/wild_boar.png");

    public WildBoarRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(LAYER)), 0.6F);
    }

    @Override
    public Identifier getTexture(State state) {
        return TEXTURE;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(WildBoarEntity boar, State state, float tickProgress) {
        super.updateRenderState(boar, state, tickProgress);
        state.charging = boar.isAttacking();
    }

    public static class State extends LivingEntityRenderState {
        public boolean charging;
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart head;
        private final Animation run;

        public Model(ModelPart root) {
            super(root);
            head = root.getChild("boar_root").getChild("body").getChild("head");
            run = WildBoarAnimations.RUN.createAnimation(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            head.yaw += state.relativeHeadYaw * 0.017453292F;
            head.pitch += state.pitch * 0.017453292F;
            run.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, state.charging ? 1.0F : 0.6F, 2.0F);
        }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData parts = data.getRoot();
        ModelPartData boar_root = parts.addChild("boar_root", ModelPartBuilder.create(), ModelTransform.origin(-3.5F, 24.0F, 5.5F));
        ModelPartData body = boar_root.addChild("body", ModelPartBuilder.create().uv(0, 22).cuboid(-9.0F, -9.0F, 0.0F, 8.0F, 9.0F, 9.0F, new Dilation(0.0F)).uv(8, 9).cuboid(-9.0F, -8.0F, 9.0F, 8.0F, 8.0F, 5.0F, new Dilation(0.0F)), ModelTransform.origin(8.5F, -6.0F, -12.5F));
        ModelPartData fur = body.addChild("fur", ModelPartBuilder.create().uv(0, 25).cuboid(-5.0F, -12.0F, -1.0F, 0.0F, 12.0F, 15.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -1.0F, 0.0F));
        ModelPartData tail = body.addChild("tail", ModelPartBuilder.create().uv(60, 0).cuboid(-1.0F, 0.0F, 0.0F, 2.0F, 6.0F, 0.0F, new Dilation(0.0F)).uv(59, 8).cuboid(-2.0F, 6.0F, 0.0F, 4.0F, 3.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(-5.0F, -8.0F, 14.0F, 0.6109F, 0.0F, 0.0F));
        ModelPartData head = body.addChild("head", ModelPartBuilder.create().uv(26, 52).cuboid(-3.5F, 0.8571F, -6.0714F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)).uv(22, 56).cuboid(-2.5F, 2.8571F, -6.0714F, 1.0F, 1.0F, 1.0F, new Dilation(0.0F)).uv(56, 20).cuboid(1.5F, 2.8571F, -6.0714F, 1.0F, 1.0F, 1.0F, new Dilation(0.0F)).uv(22, 52).cuboid(2.5F, 0.8571F, -6.0714F, 1.0F, 3.0F, 1.0F, new Dilation(0.0F)).uv(30, 38).cuboid(-3.0F, -2.6429F, -5.0714F, 6.0F, 7.0F, 5.0F, new Dilation(0.0F)).uv(64, 0).cuboid(-6.0F, 4.3571F, -5.0714F, 12.0F, 0.0F, 5.0F, new Dilation(0.0F)).uv(12, 52).cuboid(0.0F, 4.3571F, -6.0714F, 0.0F, 4.0F, 5.0F, new Dilation(0.0F)), ModelTransform.origin(-5.0F, -4.3571F, 0.0714F));
        ModelPartData snout = head.addChild("snout", ModelPartBuilder.create().uv(0, 52).cuboid(-10.5F, -4.0F, 4.0F, 3.0F, 4.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(9.0F, 4.3571F, -12.0714F));
        ModelPartData snout_snout = snout.addChild("snout_snout", ModelPartBuilder.create().uv(2, 47).cuboid(-1.5F, -2.0F, -0.5F, 3.0F, 4.0F, 1.0F, new Dilation(0.0F)), ModelTransform.origin(-9.0F, -2.0F, 4.5F));
        ModelPartData left_ear = head.addChild("left_ear", ModelPartBuilder.create(), ModelTransform.of(2.5F, -0.0429F, -0.6714F, 0.5236F, 0.0F, 0.2618F));
        left_ear.addChild("left_ear_r1", ModelPartBuilder.create().uv(54, 52).cuboid(-1.134F, 1.25F, -1.567F, 4.0F, 1.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(-1.5088F, -0.919F, 0.608F, 0.0F, -0.5236F, -1.5708F));
        ModelPartData right_ear = head.addChild("right_ear", ModelPartBuilder.create(), ModelTransform.of(-2.5F, -0.0429F, -0.6714F, 0.5236F, 0.0F, -0.2618F));
        right_ear.addChild("right_ear_r1", ModelPartBuilder.create().uv(54, 55).cuboid(-2.866F, 1.25F, -1.567F, 4.0F, 1.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(1.5088F, -0.919F, 0.608F, 0.0F, 0.5236F, 1.5708F));
        ModelPartData legs = boar_root.addChild("legs", ModelPartBuilder.create(), ModelTransform.origin(1.0F, -6.0F, -10.0F));
        ModelPartData left_front_leg = legs.addChild("left_front_leg", ModelPartBuilder.create().uv(30, 50).cuboid(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(5.0F, 0.0F, 0.0F));
        ModelPartData left_back_leg = legs.addChild("left_back_leg", ModelPartBuilder.create().uv(52, 38).cuboid(-1.5F, 2.0F, -1.25F, 3.0F, 4.0F, 3.0F, new Dilation(0.0F)).uv(44, 0).cuboid(-1.5F, -2.0F, -2.25F, 3.0F, 4.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(4.9F, 0.0F, 10.25F));
        ModelPartData right_back_leg = legs.addChild("right_back_leg", ModelPartBuilder.create().uv(54, 45).cuboid(-1.5F, 2.0F, -1.25F, 3.0F, 4.0F, 3.0F, new Dilation(0.0F)).uv(44, 8).cuboid(-1.5F, -2.0F, -2.25F, 3.0F, 4.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(0.1F, 0.0F, 10.25F));
        ModelPartData right_front_leg = legs.addChild("right_front_leg", ModelPartBuilder.create().uv(42, 50).cuboid(-1.5F, 0.0F, -1.5F, 3.0F, 6.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));
        return TexturedModelData.of(data, 128, 128);
    }
    }
}
