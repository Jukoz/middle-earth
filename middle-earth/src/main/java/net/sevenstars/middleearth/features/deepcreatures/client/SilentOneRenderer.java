package net.sevenstars.middleearth.features.deepcreatures.client;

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
import net.minecraft.util.math.RotationAxis;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.deepcreatures.SilentOneEntity;

// Hanging upside down in its stalactite pose, gliding with the flight animation, walking otherwise.
public class SilentOneRenderer extends MobEntityRenderer<SilentOneEntity, SilentOneRenderer.State, SilentOneRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("nameless_thing_4"), "main");
    private static final Identifier[] CAMO = {
        MiddleEarth.id("textures/entities/nameless/silent_one.png"),
        MiddleEarth.id("textures/entities/nameless/silent_one_medgon.png"),
        MiddleEarth.id("textures/entities/nameless/silent_one_basalt.png"),
        MiddleEarth.id("textures/entities/nameless/silent_one_deepslate.png")};

    public SilentOneRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(LAYER)), 0.8F);
    }

    @Override
    public Identifier getTexture(State state) {
        return CAMO[Math.floorMod(state.camo, CAMO.length)];
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(SilentOneEntity silent, State state, float tickProgress) {
        super.updateRenderState(silent, state, tickProgress);
        state.bite.copyFrom(silent.biteState);
        state.camo = silent.camo();
        state.mode = silent.mode();
    }

    @Override
    protected float getShadowRadius(State state) {
        return state.mode == SilentOneEntity.HANGING ? 0 : super.getShadowRadius(state);
    }

    @Override
    protected void setupTransforms(State state, MatrixStack matrices, float bodyYaw, float baseHeight) {
        super.setupTransforms(state, matrices, bodyYaw, baseHeight);
        if (state.mode == SilentOneEntity.HANGING) {
            matrices.translate(0, state.height, 0);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180));
        }
    }

    public static class State extends LivingEntityRenderState {
        public final AnimationState bite = new AnimationState();
        public int camo, mode;
    }

    public static class Model extends EntityModel<State> {
        private final Animation pose, walk, flight, bite;

        public Model(ModelPart root) {
            super(root);
            pose = SilentOneAnimations.POSE.createAnimation(root);
            walk = SilentOneAnimations.WALK.createAnimation(root);
            flight = SilentOneAnimations.FLIGHT.createAnimation(root);
            bite = SilentOneAnimations.BITE.createAnimation(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            switch (state.mode) {
                case SilentOneEntity.HANGING -> pose.applyStatic();
                case SilentOneEntity.SWOOPING, SilentOneEntity.RETURNING -> flight.apply((long) (state.age * 50), 1.0F);
                default -> walk.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 2.0F, 2.5F);
            }
            bite.apply(state.bite, state.age);
        }

        public static TexturedModelData getTexturedModelData() {
            ModelData data = new ModelData();
            ModelPartData parts = data.getRoot();
            ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(0.0F, 24.0F, 0.0F));
            ModelPartData torso = root.addChild("torso", ModelPartBuilder.create().uv(94, 16).cuboid(-3.0F, -4.0F, -10.0F, 6.0F, 7.0F, 13.0F, new Dilation(0.0F)).uv(62, 102).cuboid(-3.0F, -4.0F, 3.0F, 6.0F, 7.0F, 8.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 2.0F, 9.0F));
            ModelPartData neck = torso.addChild("neck", ModelPartBuilder.create().uv(94, 36).cuboid(-1.0F, -3.0F, -11.0F, 2.0F, 5.0F, 14.0F, new Dilation(-0.01F)), ModelTransform.origin(0.0F, -2.0F, -9.0F));
            ModelPartData neck2 = neck.addChild("neck2", ModelPartBuilder.create().uv(94, 36).cuboid(-1.0F, -2.0F, -13.0F, 2.0F, 5.0F, 14.0F, new Dilation(-0.02F)).uv(0, 60).cuboid(0.0F, -8.0F, -22.0F, 0.0F, 11.0F, 28.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -1.0F, -12.0F));
            ModelPartData head = neck2.addChild("head", ModelPartBuilder.create().uv(0, 99).cuboid(-1.0F, -4.0F, -16.0F, 2.0F, 4.0F, 14.0F, new Dilation(0.0F)).uv(114, 99).cuboid(-1.0F, -2.0F, -16.0F, 2.0F, 4.0F, 2.0F, new Dilation(0.1F)).uv(56, 76).cuboid(-1.0F, -4.0F, -2.0F, 2.0F, 4.0F, 22.0F, new Dilation(0.0F)).uv(0, 0).cuboid(0.0F, -13.0F, -20.0F, 0.0F, 13.0F, 47.0F, new Dilation(0.0F)).uv(104, 81).cuboid(-1.5F, -2.0F, -3.0F, 3.0F, 2.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 2.0F, -14.0F));
            ModelPartData jaw = head.addChild("jaw", ModelPartBuilder.create().uv(32, 102).cuboid(-1.0F, 0.0F, -16.0F, 2.0F, 2.0F, 13.0F, new Dilation(0.0F)).uv(104, 87).cuboid(-1.5F, 0.0F, -3.0F, 3.0F, 2.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));
            ModelPartData wingscore = torso.addChild("wingscore", ModelPartBuilder.create(), ModelTransform.origin(0.0F, -2.0F, -6.0F));
            ModelPartData leftwing = wingscore.addChild("leftwing", ModelPartBuilder.create().uv(104, 76).cuboid(-2.0F, -1.0F, -2.0F, 10.0F, 2.0F, 3.0F, new Dilation(0.0F)).uv(-1, 60).cuboid(-1.0F, -0.25F, -7.0F, 9.0F, 0.0F, 16.0F, new Dilation(0.0F)), ModelTransform.origin(3.0F, 0.0F, 0.0F));
            ModelPartData leftwing2 = leftwing.addChild("leftwing2", ModelPartBuilder.create().uv(94, 55).cuboid(-1.0F, -0.5F, -1.0F, 15.0F, 1.0F, 3.0F, new Dilation(0.0F)).uv(59, 60).cuboid(0.0F, 0.0F, -6.0F, 14.0F, 0.0F, 16.0F, new Dilation(0.0F)), ModelTransform.origin(8.0F, 0.0F, -1.0F));
            ModelPartData nothermembrane = leftwing2.addChild("nothermembrane", ModelPartBuilder.create().uv(19, 62).cuboid(-14.0F, 0.0F, -8.0F, 14.0F, 0.0F, 16.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 2.0F));
            ModelPartData wingmembrane = leftwing2.addChild("wingmembrane", ModelPartBuilder.create().uv(94, 0).cuboid(0.0F, 0.0F, -6.0F, 11.0F, 0.0F, 16.0F, new Dilation(0.0F)), ModelTransform.origin(14.0F, 0.0F, 0.0F));
            ModelPartData rightwing = wingscore.addChild("rightwing", ModelPartBuilder.create().uv(104, 76).mirrored().cuboid(-8.0F, -1.0F, -2.0F, 10.0F, 2.0F, 3.0F, new Dilation(0.0F)).mirrored(false).uv(-1, 60).mirrored().cuboid(-8.0F, -0.25F, -7.0F, 9.0F, 0.0F, 16.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(-3.0F, 0.0F, 0.0F));
            ModelPartData rightwing2 = rightwing.addChild("rightwing2", ModelPartBuilder.create().uv(94, 55).mirrored().cuboid(-14.0F, -0.5F, -1.0F, 15.0F, 1.0F, 3.0F, new Dilation(0.0F)).mirrored(false).uv(59, 60).mirrored().cuboid(-14.0F, 0.0F, -6.0F, 14.0F, 0.0F, 16.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(-8.0F, 0.0F, -1.0F));
            ModelPartData nothermembrane2 = rightwing2.addChild("nothermembrane2", ModelPartBuilder.create().uv(19, 62).mirrored().cuboid(0.0F, 0.0F, -8.0F, 14.0F, 0.0F, 16.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, 2.0F));
            ModelPartData wingmembrane2 = rightwing2.addChild("wingmembrane2", ModelPartBuilder.create().uv(94, 0).mirrored().cuboid(-11.0F, 0.0F, -6.0F, 11.0F, 0.0F, 16.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(-14.0F, 0.0F, 0.0F));
            ModelPartData legscore = torso.addChild("legscore", ModelPartBuilder.create(), ModelTransform.origin(0.0F, -1.0F, 3.0F));
            ModelPartData rightleg = legscore.addChild("rightleg", ModelPartBuilder.create().uv(90, 102).cuboid(0.0F, -2.0F, -2.0F, 0.0F, 5.0F, 12.5F, new Dilation(0.0F)).uv(104, 93).cuboid(-4.0F, -2.0F, 10.5F, 6.0F, 6.0F, 0.0F, new Dilation(0.0F)), ModelTransform.origin(-2.0F, 0.0F, 0.0F));
            ModelPartData leftleg = legscore.addChild("leftleg", ModelPartBuilder.create().uv(90, 102).mirrored().cuboid(0.0F, -2.0F, -2.0F, 0.0F, 5.0F, 12.5F, new Dilation(0.0F)).mirrored(false).uv(104, 93).mirrored().cuboid(-2.0F, -2.0F, 10.5F, 6.0F, 6.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(2.0F, 0.0F, 0.0F));
            return TexturedModelData.of(data, 256, 256);
        }
    }
}
