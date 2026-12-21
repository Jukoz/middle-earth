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

// Client side of the brown bear: the assets repo's Beorning model at brown-bear size, walking, running when angry,
// roaring while it rears up to warn.
public class BrownBearRenderer extends MobEntityRenderer<BrownBearEntity, BrownBearRenderer.State, BrownBearRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("brown_bear"), "main");
    private static final Identifier TEXTURE = MiddleEarth.id("textures/entities/brown_bear/brown_bear.png");
    private static final float SCALE = 0.62F;

    public BrownBearRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(LAYER)), 0.9F);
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
    public void updateRenderState(BrownBearEntity bear, State state, float tickProgress) {
        super.updateRenderState(bear, state, tickProgress);
        state.roar.copyFrom(bear.roarState);
        state.running = bear.hasAngerTime() || bear.isAttacking();
    }

    @Override
    protected void scale(State state, MatrixStack matrices) {
        matrices.scale(SCALE, SCALE, SCALE);
    }

    public static class State extends LivingEntityRenderState {
        public final AnimationState roar = new AnimationState();
        public boolean running;
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart head;
        private final Animation walk, run, roar;

        public Model(ModelPart root) {
            super(root);
            head = root.getChild("root").getChild("body").getChild("head");
            walk = BrownBearAnimations.WALK.createAnimation(root);
            run = BrownBearAnimations.RUN.createAnimation(root);
            roar = BrownBearAnimations.ROAR.createAnimation(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            head.yaw += state.relativeHeadYaw * 0.017453292F;
            head.pitch += state.pitch * 0.017453292F;
            if (state.running) run.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 1.0F, 2.5F);
            else walk.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 1.5F, 2.5F);
            roar.apply(state.roar, state.age);
        }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData parts = data.getRoot();
        ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(1.2778F, 15.0F, -0.6389F));
        ModelPartData leg = root.addChild("leg", ModelPartBuilder.create(), ModelTransform.origin(3.7222F, 9.0F, -17.3611F));
        ModelPartData back_right_leg = leg.addChild("back_right_leg", ModelPartBuilder.create().uv(114, 40).cuboid(-3.0F, 13.5F, -7.75F, 6.0F, 2.0F, 3.0F, new Dilation(0.0F)).uv(0, 93).cuboid(-4.0F, -4.5F, -4.75F, 8.0F, 20.0F, 10.0F, new Dilation(0.0F)), ModelTransform.origin(2.5F, -15.5F, 33.75F));
        ModelPartData back_right_leg2 = leg.addChild("back_right_leg2", ModelPartBuilder.create().uv(4, 123).cuboid(-3.0F, 13.5F, -7.75F, 6.0F, 2.0F, 3.0F, new Dilation(0.0F)).uv(96, 0).cuboid(-4.0F, -4.5F, -4.75F, 8.0F, 20.0F, 10.0F, new Dilation(0.0F)), ModelTransform.origin(-12.5F, -15.5F, 33.75F));
        ModelPartData body = root.addChild("body", ModelPartBuilder.create(), ModelTransform.origin(-3.7222F, -9.0F, 17.3611F));
        ModelPartData front_body = body.addChild("front_body", ModelPartBuilder.create(), ModelTransform.origin(-1.2222F, 3.6667F, -22.3889F));
        ModelPartData front_body2 = front_body.addChild("front_body2", ModelPartBuilder.create().uv(164, 0).cuboid(-10.0F, 3.5F, -10.5F, 20.0F, 6.0F, 26.0F, new Dilation(0.0F)).uv(116, 168).cuboid(-11.0F, -16.5F, -10.5F, 22.0F, 20.0F, 16.0F, new Dilation(0.0F)), ModelTransform.origin(3.6667F, -1.1667F, -3.8333F));
        ModelPartData back_body = front_body.addChild("back_body", ModelPartBuilder.create().uv(11, 158).cuboid(-1.0F, -21.0F, -1.0F, 24.0F, 21.0F, 26.0F, new Dilation(0.0F)).uv(0, 206).cuboid(0.0F, 0.0F, -1.0F, 22.0F, 3.0F, 26.0F, new Dilation(0.0F)), ModelTransform.origin(-7.3333F, 2.3333F, 2.6667F));
        ModelPartData upper_fur = body.addChild("upper_fur", ModelPartBuilder.create().uv(116, 107).cuboid(0.0F, -4.0F, -8.0F, 0.0F, 4.0F, 16.0F, new Dilation(0.0F)), ModelTransform.origin(2.4444F, -14.0F, -28.7222F));
        ModelPartData tail = body.addChild("tail", ModelPartBuilder.create().uv(71, 92).cuboid(-3.5F, -1.5F, -2.0F, 7.0F, 7.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(2.4444F, -4.5F, 6.2778F));
        ModelPartData front_right_leg = body.addChild("front_right_leg", ModelPartBuilder.create().uv(36, 93).cuboid(-4.0F, -5.5F, -4.75F, 8.0F, 20.0F, 10.0F, new Dilation(0.0F)), ModelTransform.origin(-4.4556F, 3.5F, -28.9722F));
        ModelPartData front_right_claw = front_right_leg.addChild("front_right_claw", ModelPartBuilder.create().uv(96, 40).cuboid(-3.0F, -1.0F, -2.5F, 6.0F, 2.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 13.5F, -5.25F));
        ModelPartData front_left_leg = body.addChild("front_left_leg", ModelPartBuilder.create().uv(92, 77).cuboid(-4.0F, -5.5F, -4.75F, 8.0F, 20.0F, 10.0F, new Dilation(0.0F)), ModelTransform.origin(9.3444F, 3.5F, -28.9722F));
        ModelPartData front_left_claw = front_left_leg.addChild("front_left_claw", ModelPartBuilder.create().uv(72, 102).cuboid(-3.0F, -1.0F, -2.5F, 6.0F, 2.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 13.5F, -5.25F));
        ModelPartData head = body.addChild("head", ModelPartBuilder.create().uv(71, 107).cuboid(-6.0F, -9.0F, -10.0F, 12.0F, 12.0F, 11.0F, new Dilation(0.0F)).uv(0, 145).cuboid(6.0F, -8.0F, -7.0F, 5.0F, 10.0F, 0.0F, new Dilation(0.0F)).uv(0, 145).mirrored().cuboid(-11.0F, -8.0F, -7.0F, 5.0F, 10.0F, 0.0F, new Dilation(0.0F)).mirrored(false).uv(22, 123).cuboid(4.0F, -11.0F, -4.0F, 4.0F, 4.0F, 1.0F, new Dilation(0.0F)).uv(32, 123).cuboid(-8.0F, -11.0F, -4.0F, 4.0F, 4.0F, 1.0F, new Dilation(0.0F)).uv(96, 30).cuboid(-2.5F, -4.0F, -16.0F, 5.0F, 4.0F, 6.0F, new Dilation(0.0F)), ModelTransform.origin(2.4444F, 0.0F, -36.7222F));
        ModelPartData jaw = head.addChild("jaw", ModelPartBuilder.create().uv(118, 30).cuboid(-3.0F, -1.0F, -6.0F, 5.0F, 3.0F, 6.0F, new Dilation(0.0F)), ModelTransform.origin(0.5F, 1.0F, -10.0F));
        return TexturedModelData.of(data, 256, 256);
    }
    }
}
