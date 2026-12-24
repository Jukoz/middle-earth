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

// Client side of the ravens: the assets repo raven with its four feather textures, crow-hopping on the ground, idling
// with small fidgets, flapping in flight. The thrush of Erebor uses the same model, smaller and with its own feathers.
public class RavenRenderer extends MobEntityRenderer<RavenEntity, RavenRenderer.State, RavenRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("raven"), "main");
    private static final Identifier[] TEXTURES = {
        MiddleEarth.id("textures/entities/raven/raven.png"), MiddleEarth.id("textures/entities/raven/raven_black.png"),
        MiddleEarth.id("textures/entities/raven/raven_grey.png"), MiddleEarth.id("textures/entities/raven/raven_bald.png")};
    private final Identifier[] textures;
    private final float scale;

    public RavenRenderer(EntityRendererFactory.Context context) {
        this(context, TEXTURES, 0.4F);
    }

    public static RavenRenderer thrush(EntityRendererFactory.Context context) {
        return new RavenRenderer(context, new Identifier[]{MiddleEarth.id("textures/entities/thrush/thrush.png")}, 0.25F);
    }

    private RavenRenderer(EntityRendererFactory.Context context, Identifier[] textures, float scale) {
        super(context, new Model(context.getPart(LAYER)), scale / 2);
        this.textures = textures;
        this.scale = scale;
    }

    @Override
    public Identifier getTexture(State state) {
        return textures[Math.floorMod(state.variant, textures.length)];
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(RavenEntity raven, State state, float tickProgress) {
        super.updateRenderState(raven, state, tickProgress);
        state.variant = raven.getVariant();
        state.flying = raven.isInAir();
        state.idle.copyFrom(raven.idleState);
        state.fly.copyFrom(raven.flyState);
        state.hop.copyFrom(raven.hopState);
    }

    @Override
    protected void scale(State state, MatrixStack matrices) {
        matrices.scale(scale, scale, scale);
    }

    public static class State extends LivingEntityRenderState {
        public final AnimationState idle = new AnimationState();
        public final AnimationState fly = new AnimationState();
        public final AnimationState hop = new AnimationState();
        public int variant;
        public boolean flying;
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart head;
        private final Animation idle, hop, hopOnce, fly;

        public Model(ModelPart root) {
            super(root);
            head = root.getChild("root").getChild("body").getChild("head");
            idle = RavenAnimations.IDLE.createAnimation(root);
            hop = RavenAnimations.HOP.createAnimation(root);
            hopOnce = RavenAnimations.HOP_ONCE.createAnimation(root);
            fly = RavenAnimations.FLY.createAnimation(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            head.yaw += state.relativeHeadYaw * 0.017453292F;
            head.pitch += state.pitch * 0.017453292F;
            if (state.flying) fly.apply(state.fly, state.age);
            else {
                idle.apply(state.idle, state.age);
                // ravens bound in single hops; a bird pushed along the ground between them shuffles
                if (state.hop.isRunning()) hopOnce.apply(state.hop, state.age);
                else hop.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 1.0F, 2.0F);
            }
        }

    public static TexturedModelData getTexturedModelData() {
        ModelData data = new ModelData();
        ModelPartData parts = data.getRoot();
        ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(-2.0F, 24.0F, 1.0F));
        ModelPartData right_leg = root.addChild("right_leg", ModelPartBuilder.create().uv(0, 28).cuboid(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F, new Dilation(0.0F)).uv(0, 35).cuboid(-2.5F, 2.0F, -3.5F, 4.0F, 3.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(0.5F, -5.0F, 0.5F));
        ModelPartData left_leg = root.addChild("left_leg", ModelPartBuilder.create().uv(0, 28).mirrored().cuboid(-1.5F, 0.0F, -1.5F, 3.0F, 2.0F, 3.0F, new Dilation(0.0F)).mirrored(false).uv(0, 35).mirrored().cuboid(-1.5F, 2.0F, -3.5F, 4.0F, 3.0F, 4.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(3.5F, -5.0F, 0.5F));
        ModelPartData body = root.addChild("body", ModelPartBuilder.create(), ModelTransform.of(2.0F, -9.1681F, 0.2658F, -0.2618F, 0.0F, 0.0F));
        ModelPartData body_tail = body.addChild("body_tail", ModelPartBuilder.create().uv(0, 9).cuboid(-3.5F, -3.0F, -5.0F, 6.0F, 7.0F, 10.0F, new Dilation(0.1F)), ModelTransform.origin(0.5F, 0.3878F, -0.4027F));
        ModelPartData tail = body_tail.addChild("tail", ModelPartBuilder.create().uv(22, 45).cuboid(-2.5F, -2.0F, -0.5F, 5.0F, 4.0F, 13.0F, new Dilation(0.0F)), ModelTransform.origin(-0.5F, 0.0F, 5.5F));
        ModelPartData left_wing = body.addChild("left_wing", ModelPartBuilder.create().uv(0, 44).cuboid(0.044F, -0.0512F, -0.0606F, 1.0F, 5.0F, 9.0F, new Dilation(0.0F)), ModelTransform.of(3.0F, -2.9319F, -3.8658F, -0.0132F, -0.0395F, 0.0101F));
        ModelPartData left_outer_wing = left_wing.addChild("left_outer_wing", ModelPartBuilder.create().uv(16, 11).cuboid(0.0F, -8.5F, -8.0F, 0.0F, 15.0F, 18.0F, new Dilation(0.0F)), ModelTransform.origin(0.544F, 2.4488F, 8.9394F));
        ModelPartData right_wing = body.addChild("right_wing", ModelPartBuilder.create().uv(0, 44).mirrored().cuboid(-1.044F, -0.0512F, -0.0606F, 1.0F, 5.0F, 9.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(-3.0F, -2.9319F, -3.8658F, -0.0132F, 0.0395F, -0.0101F));
        ModelPartData right_outer_wing = right_wing.addChild("right_outer_wing", ModelPartBuilder.create().uv(16, 11).mirrored().cuboid(0.0F, -8.5F, -8.0F, 0.0F, 15.0F, 18.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(-0.544F, 2.4488F, 8.9394F));
        ModelPartData head = body.addChild("head", ModelPartBuilder.create().uv(46, 0).cuboid(-2.0F, -5.5F, -3.0F, 4.0F, 7.0F, 5.0F, new Dilation(0.0F)).uv(11, 2).cuboid(-1.0F, -3.5F, -8.0F, 2.0F, 1.0F, 1.0F, new Dilation(0.0F)).uv(17, 0).cuboid(-1.0F, -5.5F, -8.0F, 2.0F, 2.0F, 5.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, -0.3319F, -4.2658F, 0.2182F, 0.0F, 0.0F));
        ModelPartData beak = head.addChild("beak", ModelPartBuilder.create().uv(32, 1).cuboid(-1.0F, 0.0F, -4.0F, 2.0F, 1.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -3.5F, -3.0F));
        return TexturedModelData.of(data, 64, 64);
    }
    }
}
