package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.animation.Animation;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.entity.AnimationState;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.deepcreatures.FrearEntity;

// The frear. Its lids cover the eyes at rest (scale 1); in the dark they draw back,
// with a short blink now and then. The open-mouthed skin shows while it hisses.
public class FrearRenderer extends MobEntityRenderer<FrearEntity, FrearRenderer.State, FrearRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("nameless_thing_1"), "main");
    private static final Identifier TEXTURE = MiddleEarth.id("textures/entities/nameless/frear.png");
    private static final Identifier MOUTH = MiddleEarth.id("textures/entities/nameless/frear_mouth.png");

    public FrearRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(LAYER)), 1.6F);
    }

    @Override
    public Identifier getTexture(State state) {
        return state.hissing ? MOUTH : TEXTURE;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(FrearEntity frear, State state, float tickProgress) {
        super.updateRenderState(frear, state, tickProgress);
        state.idle.copyFrom(frear.idleState);
        state.bite.copyFrom(frear.biteState);
        state.claw.copyFrom(frear.clawState);
        state.eyesShut = frear.eyesShut();
        state.hissing = frear.hissing();
        state.burrow = frear.burrowTicks() > 0 ? frear.burrowTicks() + tickProgress : 0;
        state.blinking = (frear.age + frear.getId() * 37) % 90 < 4;
    }

    @Override
    protected void scale(State state, net.minecraft.client.util.math.MatrixStack matrices) {
        // sinks into the floor as it burrows
        if (state.burrow > 0) matrices.translate(0, -state.burrow / 40.0F * 2.2F, 0);
    }

    public static class State extends LivingEntityRenderState {
        public final AnimationState idle = new AnimationState(), bite = new AnimationState(), claw = new AnimationState();
        public boolean eyesShut, hissing, blinking;
        public float burrow;
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart torso, leftLid, rightLid;
        private final Animation idle, walk, bite, claw;

        public Model(ModelPart root) {
            super(root);
            torso = root.getChild("root").getChild("torso");
            ModelPart eyes = torso.getChild("eyescore");
            leftLid = eyes.getChild("lefteye").getChild("lefteyelid");
            rightLid = eyes.getChild("righteye").getChild("righteyelid");
            idle = FrearAnimations.IDLE.createAnimation(root);
            walk = FrearAnimations.WALK.createAnimation(root);
            bite = FrearAnimations.BITE.createAnimation(root);
            claw = FrearAnimations.CLAW.createAnimation(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            idle.apply(state.idle, state.age);
            walk.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 2.0F, 2.5F);
            bite.apply(state.bite, state.age);
            claw.apply(state.claw, state.age);
            torso.yaw += state.relativeHeadYaw * 0.3F * 0.017453292F;
            float lid = state.eyesShut || state.blinking || state.burrow > 0 ? 1.0F : 0.1F;
            leftLid.yScale = lid;
            rightLid.yScale = lid;
        }

        public static TexturedModelData getTexturedModelData() {
            ModelData data = new ModelData();
            ModelPartData parts = data.getRoot();
            ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(0.0F, 24.0F, 0.0F));
            ModelPartData armscore = root.addChild("armscore", ModelPartBuilder.create(), ModelTransform.origin(0.0F, -33.0F, -3.0F));
            ModelPartData leftarm = armscore.addChild("leftarm", ModelPartBuilder.create().uv(72, 78).cuboid(-7.0F, -6.0F, -6.0F, 9.0F, 39.0F, 14.0F, new Dilation(0.0F)), ModelTransform.origin(16.0F, 0.0F, 0.0F));
            ModelPartData leftfinger = leftarm.addChild("leftfinger", ModelPartBuilder.create().uv(64, 131).cuboid(-2.0F, -4.0F, 0.0F, 12.0F, 9.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 31.0F, -6.0F, 0.0F, 1.0472F, 0.0F));
            ModelPartData leftfinger2 = leftarm.addChild("leftfinger2", ModelPartBuilder.create().uv(64, 131).cuboid(-2.0F, -4.0F, 0.0F, 12.0F, 9.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(2.0F, 31.0F, -4.0F, 0.0F, -0.1745F, 0.0F));
            ModelPartData leftfinger3 = leftarm.addChild("leftfinger3", ModelPartBuilder.create().uv(64, 131).cuboid(-2.0F, -4.0F, 0.0F, 12.0F, 9.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 31.0F, -2.0F, 0.0F, -0.8727F, 0.0F));
            ModelPartData leftfinger4 = leftarm.addChild("leftfinger4", ModelPartBuilder.create().uv(118, 128).cuboid(-2.0F, -7.0F, 0.0F, 15.0F, 14.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 31.0F, 6.0F, 0.0F, -1.2217F, 0.0F));
            ModelPartData rightarm = armscore.addChild("rightarm", ModelPartBuilder.create().uv(72, 78).mirrored().cuboid(-2.0F, -6.0F, -6.0F, 9.0F, 39.0F, 14.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(-16.0F, 0.0F, 0.0F));
            ModelPartData rightfinger = rightarm.addChild("rightfinger", ModelPartBuilder.create().uv(64, 131).mirrored().cuboid(-10.0F, -4.0F, 1.0F, 12.0F, 9.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(0.0F, 31.0F, -6.0F, 0.0F, -1.0472F, 0.0F));
            ModelPartData rightfinger2 = rightarm.addChild("rightfinger2", ModelPartBuilder.create().uv(64, 131).mirrored().cuboid(-10.0F, -4.0F, 0.0F, 12.0F, 9.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(-2.0F, 31.0F, -4.0F, 0.0F, 0.1745F, 0.0F));
            ModelPartData rightfinger3 = rightarm.addChild("rightfinger3", ModelPartBuilder.create().uv(64, 131).mirrored().cuboid(-10.0F, -4.0F, 0.0F, 12.0F, 9.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(0.0F, 31.0F, -2.0F, 0.0F, 0.8727F, 0.0F));
            ModelPartData rightfinger4 = rightarm.addChild("rightfinger4", ModelPartBuilder.create().uv(118, 128).mirrored().cuboid(-13.0F, -7.0F, 0.0F, 15.0F, 14.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(0.0F, 31.0F, 6.0F, 0.0F, 1.2217F, 0.0F));
            ModelPartData legscore = root.addChild("legscore", ModelPartBuilder.create(), ModelTransform.origin(0.0F, -23.0F, 19.0F));
            ModelPartData leftleg = legscore.addChild("leftleg", ModelPartBuilder.create().uv(118, 95).cuboid(-5.0F, 0.0F, -5.0F, 9.0F, 23.0F, 10.0F, new Dilation(0.01F)).uv(118, 78).cuboid(-6.0F, 23.0F, -11.0F, 18.0F, 0.0F, 17.0F, new Dilation(0.0F)), ModelTransform.origin(12.0F, 0.0F, 0.0F));
            ModelPartData rightleg = legscore.addChild("rightleg", ModelPartBuilder.create().uv(118, 95).mirrored().cuboid(-4.0F, 0.0F, -5.0F, 9.0F, 23.0F, 10.0F, new Dilation(0.01F)).mirrored(false).uv(118, 78).mirrored().cuboid(-12.0F, 23.0F, -11.0F, 18.0F, 0.0F, 17.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(-12.0F, 0.0F, 0.0F));
            ModelPartData torso = root.addChild("torso", ModelPartBuilder.create().uv(0, 0).cuboid(-16.0F, -20.0F, -49.0F, 32.0F, 24.0F, 54.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -23.0F, 19.0F));
            ModelPartData eyescore = torso.addChild("eyescore", ModelPartBuilder.create(), ModelTransform.origin(0.0F, -14.0F, -43.0F));
            ModelPartData lefteye = eyescore.addChild("lefteye", ModelPartBuilder.create().uv(0, 114).cuboid(-8.0F, -8.0F, -8.0F, 16.0F, 16.0F, 16.0F, new Dilation(0.0F)), ModelTransform.origin(9.0F, 0.0F, 0.0F));
            ModelPartData lefteyelid = lefteye.addChild("lefteyelid", ModelPartBuilder.create().uv(0, 78).cuboid(-9.0F, -18.0F, -9.0F, 18.0F, 18.0F, 18.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 9.0F, 0.0F));
            ModelPartData righteye = eyescore.addChild("righteye", ModelPartBuilder.create().uv(0, 114).mirrored().cuboid(-8.0F, -8.0F, -8.0F, 16.0F, 16.0F, 16.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(-9.0F, 0.0F, 0.0F));
            ModelPartData righteyelid = righteye.addChild("righteyelid", ModelPartBuilder.create().uv(0, 78).mirrored().cuboid(-9.0F, -18.0F, -9.0F, 18.0F, 18.0F, 18.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 9.0F, 0.0F));
            return TexturedModelData.of(data, 256, 256);
        }
    }
}
