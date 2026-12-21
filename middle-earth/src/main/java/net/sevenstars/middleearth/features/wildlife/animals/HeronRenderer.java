package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;

// Client side of the grey heron: our own model (no heron in the assets repo). On the ground it stalks with slow legs,
// sways its neck and now and then strikes down. In the air the wings spread into long slow beats, the neck folds back
// into an S and the legs trail behind.
public class HeronRenderer extends MobEntityRenderer<HeronEntity, HeronRenderer.State, HeronRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("heron"), "main");
    private static final Identifier TEXTURE = MiddleEarth.id("textures/entities/heron/heron.png");
    private static final float SCALE = 0.9F;

    public HeronRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(LAYER)), 0.35F);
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
    public void updateRenderState(HeronEntity heron, State state, float tickProgress) {
        super.updateRenderState(heron, state, tickProgress);
        state.open = MathHelper.lerp(tickProgress, heron.lastWingOpen, heron.wingOpen);
        state.seed = heron.getId() * 37;
    }

    @Override
    protected void scale(State state, MatrixStack matrices) {
        matrices.scale(SCALE, SCALE, SCALE);
    }

    public static class State extends LivingEntityRenderState {
        public float open;
        public int seed;
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart leftLeg, rightLeg, body, leftWing, leftTip, rightWing, rightTip, neck, upperNeck, head;

        public Model(ModelPart root) {
            super(root);
            ModelPart r = root.getChild("root");
            leftLeg = r.getChild("left_leg");
            rightLeg = r.getChild("right_leg");
            body = r.getChild("body");
            leftWing = body.getChild("left_wing");
            leftTip = leftWing.getChild("left_tip");
            rightWing = body.getChild("right_wing");
            rightTip = rightWing.getChild("right_tip");
            neck = body.getChild("neck");
            upperNeck = neck.getChild("upper_neck");
            head = upperNeck.getChild("head");
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            float age = state.age, open = state.open, ground = 1.0F - open;
            float swing = state.limbSwingAnimationProgress, amount = Math.min(state.limbSwingAmplitude, 1.0F);
            head.yaw += state.relativeHeadYaw * 0.017453292F;
            head.pitch += state.pitch * 0.017453292F * 0.5F;

            leftLeg.pitch += MathHelper.cos(swing * 0.5F) * 0.5F * amount * ground;
            rightLeg.pitch += MathHelper.cos(swing * 0.5F + MathHelper.PI) * 0.5F * amount * ground;
            neck.pitch += MathHelper.sin(age * 0.05F) * 0.05F * ground;
            // a strike at the water: every ~20 s per bird, lasting about 1 s
            float t = (age + state.seed) % 400.0F;
            if (t < 20.0F && ground > 0.9F) {
                float s = MathHelper.sin(t / 20.0F * MathHelper.PI);
                neck.pitch += s * 0.9F;
                upperNeck.pitch += s * 0.4F;
            }

            if (open <= 0.0F) {
                leftTip.visible = rightTip.visible = false;
                return;
            }
            float beat = MathHelper.sin(age * 0.35F);
            BirdPose.wings(leftWing, leftTip, rightWing, rightTip, open, 0.15F + beat * 0.55F, MathHelper.sin(age * 0.35F - 0.8F) * 0.35F);
            BirdPose.blend(body, open, 0.0F, 0.0F, 0.0F);
            BirdPose.blend(leftLeg, open, 1.309F, 0.0F, 0.0F);
            BirdPose.blend(rightLeg, open, 1.309F, 0.0F, 0.0F);
            BirdPose.blend(neck, open, -1.0472F, 0.0F, 0.0F);
            BirdPose.blend(upperNeck, open, 1.7453F, 0.0F, 0.0F);
            BirdPose.blend(head, open, -0.6981F, head.yaw, 0.0F);
            body.originY += beat * 0.4F * open;   // the body lifts a little on each downbeat
        }

        public static TexturedModelData getTexturedModelData() {
            ModelData data = new ModelData();
            ModelPartData parts = data.getRoot();
            ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(0.0F, 24.0F, 0.0F));
            ModelPartData left_leg = root.addChild("left_leg", ModelPartBuilder.create().uv(34, 0).cuboid(-0.5F, 0.0F, -0.5F, 1.0F, 15.0F, 1.0F, new Dilation(0.0F)).uv(50, 51).cuboid(-1.0F, 15.0F, -2.5F, 2.0F, 0.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(-1.5F, -15.0F, 1.0F));
            ModelPartData right_leg = root.addChild("right_leg", ModelPartBuilder.create().uv(38, 0).cuboid(-0.5F, 0.0F, -0.5F, 1.0F, 15.0F, 1.0F, new Dilation(0.0F)).uv(0, 58).cuboid(-1.0F, 15.0F, -2.5F, 2.0F, 0.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(1.5F, -15.0F, 1.0F));
            ModelPartData body = root.addChild("body", ModelPartBuilder.create().uv(0, 0).cuboid(-3.0F, -3.0F, -5.0F, 6.0F, 6.0F, 11.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, -17.0F, 1.0F, 0.2094F, 0.0F, 0.0F));
            ModelPartData tail = body.addChild("tail", ModelPartBuilder.create().uv(28, 51).cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 2.0F, 3.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 6.0F));
            ModelPartData left_wing = body.addChild("left_wing", ModelPartBuilder.create().uv(0, 17).cuboid(-10.0F, 0.0F, 0.0F, 10.0F, 0.0F, 9.0F, new Dilation(0.0F)), ModelTransform.of(-3.6F, -2.5F, -3.0F, 0.0F, 1.5708F, 1.5708F));
            ModelPartData left_tip = left_wing.addChild("left_tip", ModelPartBuilder.create().uv(0, 35).cuboid(-11.0F, 0.0F, 0.0F, 11.0F, 0.0F, 8.0F, new Dilation(0.0F)), ModelTransform.origin(-10.0F, 0.0F, 0.0F));
            ModelPartData right_wing = body.addChild("right_wing", ModelPartBuilder.create().uv(0, 26).cuboid(0.0F, 0.0F, 0.0F, 10.0F, 0.0F, 9.0F, new Dilation(0.0F)), ModelTransform.of(3.6F, -2.5F, -3.0F, 0.0F, -1.5708F, -1.5708F));
            ModelPartData right_tip = right_wing.addChild("right_tip", ModelPartBuilder.create().uv(0, 43).cuboid(0.0F, 0.0F, 0.0F, 11.0F, 0.0F, 8.0F, new Dilation(0.0F)), ModelTransform.origin(10.0F, 0.0F, 0.0F));
            ModelPartData neck = body.addChild("neck", ModelPartBuilder.create().uv(38, 43).cuboid(-1.0F, -6.0F, -1.0F, 2.0F, 6.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, -2.0F, -4.0F, -0.3491F, 0.0F, 0.0F));
            ModelPartData upper_neck = neck.addChild("upper_neck", ModelPartBuilder.create().uv(46, 43).cuboid(-1.0F, -5.0F, -1.0F, 2.0F, 5.0F, 2.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, -6.0F, 0.0F, 0.5236F, 0.0F, 0.0F));
            ModelPartData head = upper_neck.addChild("head", ModelPartBuilder.create().uv(0, 51).cuboid(-1.5F, -2.5F, -3.0F, 3.0F, 3.0F, 4.0F, new Dilation(0.0F)).uv(42, 51).cuboid(0.0F, -2.0F, 1.0F, 0.0F, 1.0F, 4.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, -5.0F, 0.0F, -0.1745F, 0.0F, 0.0F));
            ModelPartData bill = head.addChild("bill", ModelPartBuilder.create().uv(14, 51).cuboid(-0.5F, -0.5F, -6.0F, 1.0F, 1.0F, 6.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -0.5F, -3.0F));
            return TexturedModelData.of(data, 64, 64);
        }
    }
}
