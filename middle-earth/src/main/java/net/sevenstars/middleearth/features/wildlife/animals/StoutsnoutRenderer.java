package net.sevenstars.middleearth.features.wildlife.animals;

import net.minecraft.client.model.*;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.animation.Animation;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.AnimationState;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.RenderUtil;

import java.util.EnumMap;
import java.util.Map;

/**
 * Client side of the Stoutsnout: the assets repo model and skins, a fitted saddle drawn over the same bones, and the
 * trim overlay. The mane crest along the spine is hidden while a saddle sits on it.
 */
public class StoutsnoutRenderer extends MobEntityRenderer<StoutsnoutEntity, StoutsnoutRenderer.State, StoutsnoutRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("stoutsnout_boar"), "main");
    private static final String PATH = "textures/entities/stoutsnout_boar/";
    private static final Identifier[] SKINS = {
        MiddleEarth.id(PATH + "brown_stoutsnout_boar.png"),
        MiddleEarth.id(PATH + "tan_stoutsnout_boar.png"),
        MiddleEarth.id(PATH + "white_stoutsnout_boar.png")};
    private static final Identifier SADDLE = MiddleEarth.id(PATH + "stoutsnout_boar_saddle.png");
    private static final Map<StoutsnoutTrim, Identifier> TRIMS = new EnumMap<>(StoutsnoutTrim.class);

    static {
        for (StoutsnoutTrim trim : StoutsnoutTrim.values())
            if (trim != StoutsnoutTrim.NONE) TRIMS.put(trim, MiddleEarth.id(PATH + "customization/stoutsnout_boar_" + trim.id() + ".png"));
    }

    public StoutsnoutRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(LAYER)), 0.8F);
        addFeature(new TrimFeature(this));
        addFeature(new SaddleFeature(this));
    }

    @Override
    public void render(State state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        if (state.baby) matrices.scale(0.5F, 0.5F, 0.5F);
        super.render(state, matrices, queue, camera);
    }

    @Override
    public Identifier getTexture(State state) {
        return SKINS[Math.floorMod(state.skin, SKINS.length)];
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(StoutsnoutEntity boar, State state, float tickProgress) {
        super.updateRenderState(boar, state, tickProgress);
        state.skin = boar.getSkin();
        state.trim = boar.getTrim();
        state.saddled = !boar.getEquippedStack(EquipmentSlot.SADDLE).isEmpty();
        state.saddleGlint = boar.getEquippedStack(EquipmentSlot.SADDLE).hasGlint();
        state.running = boar.isSprinting() || boar.getControllingPassenger() != null && boar.getControllingPassenger().isSprinting();
        state.sleep.copyFrom(boar.startSittingAnimationState);
        state.wake.copyFrom(boar.stopSittingAnimationState);
        state.sniff.copyFrom(boar.sniffAnimationState);
        state.dig.copyFrom(boar.digAnimationState);
    }

    public static class State extends LivingEntityRenderState {
        public int skin;
        public StoutsnoutTrim trim = StoutsnoutTrim.NONE;
        public boolean saddled, saddleGlint, running;
        public final AnimationState sleep = new AnimationState(), wake = new AnimationState(),
            sniff = new AnimationState(), dig = new AnimationState();
    }

    private static class TrimFeature extends FeatureRenderer<State, Model> {
        TrimFeature(FeatureRendererContext<State, Model> context) {
            super(context);
        }

        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, State state, float limbAngle, float limbDistance) {
            Identifier texture = TRIMS.get(state.trim);
            if (texture != null && !state.invisible && !state.baby)
                RenderUtil.renderTranslucentTexture(getContextModel(), state, matrices, queue, texture, light, LivingEntityRenderer.getOverlay(state, 0.0F));
        }
    }

    private static class SaddleFeature extends FeatureRenderer<State, Model> {
        private final Model saddle = new Model(Model.getSaddleModelData().createModel());

        SaddleFeature(FeatureRendererContext<State, Model> context) {
            super(context);
        }

        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, State state, float limbAngle, float limbDistance) {
            if (state.saddled && !state.baby) RenderUtil.renderArmorTexture(saddle, state, matrices, queue, SADDLE, state.saddleGlint, light);
        }
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart head, mane;
        private final Animation walk, run, sleep, wake, sniff, dig;

        public Model(ModelPart root) {
            super(root);
            ModelPart bodyHair = root.getChild("root").getChild("body_hair");
            head = bodyHair.getChild("head");
            mane = bodyHair.getChild("mane");
            walk = StoutsnoutAnimations.WALK.createAnimation(root);
            run = StoutsnoutAnimations.RUN.createAnimation(root);
            sleep = StoutsnoutAnimations.SLEEPING.createAnimation(root);
            wake = StoutsnoutAnimations.WAKE_UP.createAnimation(root);
            sniff = StoutsnoutAnimations.SNIFF.createAnimation(root);
            dig = StoutsnoutAnimations.DIG.createAnimation(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            mane.visible = !state.saddled;
            head.yaw += state.relativeHeadYaw * 0.017453292F;
            head.pitch += state.pitch * 0.017453292F;
            if (state.running) run.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 1.0F, 2.0F);
            else walk.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 2.0F, 2.5F);
            sleep.apply(state.sleep, state.age);
            wake.apply(state.wake, state.age);
            sniff.apply(state.sniff, state.age);
            dig.apply(state.dig, state.age);
        }

        /** The boar's bones with no cubes of their own, and the saddle on the body: a seat over the back of the shoulder hump, girth and belly strap behind it. */
        public static TexturedModelData getSaddleModelData() {
            ModelData[] held = new ModelData[1];
            getTexturedModelData().transform(data -> held[0] = data);
            ModelData data = held[0];
            data.getRoot().resetChildrenParts();
            ModelPartData body = data.getRoot().getChild("root").getChild("body_hair").getChild("body");
            body.addChild("saddle", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-5.0F, -9.5F, -4.0F, 10.0F, 2.0F, 7.0F, new Dilation(0.0F))
                .uv(0, 10).cuboid(-4.0F, -11.5F, 1.0F, 8.0F, 2.0F, 2.0F, new Dilation(0.0F))
                .uv(20, 10).cuboid(-2.0F, -11.5F, -4.0F, 4.0F, 2.0F, 1.0F, new Dilation(0.0F))
                .uv(36, 0).cuboid(7.0F, -7.5F, 1.0F, 1.0F, 14.0F, 2.0F, new Dilation(0.0F))
                .uv(36, 0).mirrored().cuboid(-8.0F, -7.5F, 1.0F, 1.0F, 14.0F, 2.0F, new Dilation(0.0F)).mirrored(false)
                .uv(0, 20).cuboid(-7.0F, 6.5F, 1.0F, 14.0F, 1.0F, 2.0F, new Dilation(0.0F)), ModelTransform.NONE);
            return TexturedModelData.of(data, 64, 32);
        }

        public static TexturedModelData getTexturedModelData() {
            ModelData data = new ModelData();
            ModelPartData parts = data.getRoot();
            ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(-6.0F, 19.0F, -6.0F));
            root.addChild("root_r1", ModelPartBuilder.create().uv(0, 0).mirrored().cuboid(-1.0F, -2.0F, -1.0F, 2.0F, 2.0F, 2.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(6.0F, -6.0F, -2.0F, 0.1308997F, 0.0F, 0.0F));
            ModelPartData body_hair = root.addChild("body_hair", ModelPartBuilder.create(), ModelTransform.origin(6.0F, -6.5F, 3.5F));
            ModelPartData fur = body_hair.addChild("fur", ModelPartBuilder.create().uv(27, 17).cuboid(-8.0F, -7.5F, -5.5F, 16.0F, 15.0F, 11.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));
            ModelPartData body = body_hair.addChild("body", ModelPartBuilder.create().uv(32, 64).cuboid(-7.0F, -6.5F, -9.0F, 14.0F, 13.0F, 18.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 4.5F));
            ModelPartData mane = body_hair.addChild("mane", ModelPartBuilder.create().uv(0, 30).cuboid(1.0F, -5.0F, -6.0F, 0.0F, 9.0F, 18.0F, new Dilation(0.0F)), ModelTransform.origin(-1.0F, -6.5F, -2.5F));
            ModelPartData tail = body_hair.addChild("tail", ModelPartBuilder.create(), ModelTransform.origin(1.0F, -0.5F, 13.5F));
            tail.addChild("tail_r1", ModelPartBuilder.create().uv(0, 50).cuboid(-1.0F, -2.0F, 0.0F, 0.0F, 8.0F, 8.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 0.0F, 0.0F, -0.08726646F, 0.0F, 0.0F));
            ModelPartData head = body_hair.addChild("head", ModelPartBuilder.create().uv(32, 0).cuboid(-4.42308F, -5.98972F, -6.13759F, 8.0F, 9.0F, 7.0F, new Dilation(0.0F)).uv(9, 1).cuboid(3.57692F, -1.98972F, -6.13759F, 3.0F, 5.0F, 5.0F, new Dilation(0.0F)).uv(9, 1).mirrored().cuboid(-7.42308F, -1.98972F, -6.13759F, 3.0F, 5.0F, 5.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(0.42308F, 1.59382F, -6.22585F, 0.1308997F, 0.0F, 0.0F));
            ModelPartData nose = head.addChild("nose", ModelPartBuilder.create().uv(0, 20).cuboid(-3.0F, -2.5F, -3.0F, 6.0F, 5.0F, 6.0F, new Dilation(0.0F)), ModelTransform.origin(-0.42308F, -0.48972F, -9.13759F));
            ModelPartData left_tusk = head.addChild("left_tusk", ModelPartBuilder.create().uv(25, 0).cuboid(1.0F, -6.0F, -3.0F, 3.0F, 2.0F, 2.0F, new Dilation(0.0F)).uv(0, 11).cuboid(-1.0F, -6.0F, -3.0F, 2.0F, 4.0F, 2.0F, new Dilation(0.0F)).uv(12, 13).cuboid(-1.0F, -2.0F, -3.0F, 2.0F, 2.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(3.57692F, 3.01028F, -7.13759F));
            ModelPartData right_tusk = head.addChild("right_tusk", ModelPartBuilder.create().uv(25, 0).mirrored().cuboid(-4.0F, -6.0F, -3.0F, 3.0F, 2.0F, 2.0F, new Dilation(0.0F)).mirrored(false).uv(0, 11).mirrored().cuboid(-1.0F, -6.0F, -3.0F, 2.0F, 4.0F, 2.0F, new Dilation(0.0F)).mirrored(false).uv(12, 13).mirrored().cuboid(-1.0F, -2.0F, -3.0F, 2.0F, 2.0F, 4.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(-4.42308F, 3.01028F, -7.13759F));
            ModelPartData septum = head.addChild("septum", ModelPartBuilder.create(), ModelTransform.origin(-0.42308F, -1.98972F, -12.13759F));
            septum.addChild("septum_r1", ModelPartBuilder.create().uv(57, 2).cuboid(-2.0F, 0.0F, 0.0F, 4.0F, 4.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 0.0F, 0.0F, -0.21816616F, 0.0F, 0.0F));
            ModelPartData right_ear = head.addChild("right_ear", ModelPartBuilder.create(), ModelTransform.origin(-2.42308F, -4.98972F, -3.13759F));
            right_ear.addChild("right_ear_r1", ModelPartBuilder.create().uv(0, 0).mirrored().cuboid(-2.0F, -4.0F, 0.0F, 3.0F, 4.0F, 1.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -0.5235988F));
            ModelPartData left_ear = head.addChild("left_ear", ModelPartBuilder.create(), ModelTransform.origin(1.57692F, -4.98972F, -3.13759F));
            left_ear.addChild("left_ear_r1", ModelPartBuilder.create().uv(0, 0).cuboid(-1.0F, -4.0F, 0.0F, 3.0F, 4.0F, 1.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.5235988F));
            ModelPartData beard = head.addChild("beard", ModelPartBuilder.create().uv(71, 5).cuboid(1.0F, -1.0F, -6.0F, 0.0F, 5.0F, 12.0F, new Dilation(0.0F)), ModelTransform.origin(-1.42308F, 3.01028F, -4.13759F));
            ModelPartData front_left_leg = body_hair.addChild("front_left_leg", ModelPartBuilder.create().uv(78, 1).cuboid(-3.0F, 0.0F, -2.0F, 4.0F, 5.0F, 5.0F, new Dilation(0.0F)), ModelTransform.origin(6.0F, 6.5F, -2.5F));
            ModelPartData front_right_leg = body_hair.addChild("front_right_leg", ModelPartBuilder.create().uv(78, 1).mirrored().cuboid(-1.0F, 0.0F, -2.0F, 4.0F, 5.0F, 5.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(-6.0F, 6.5F, -2.5F));
            ModelPartData back_left_leg = root.addChild("back_left_leg", ModelPartBuilder.create().uv(78, 1).cuboid(-3.0F, 0.0F, -1.0F, 4.0F, 5.0F, 5.0F, new Dilation(0.0F)), ModelTransform.origin(12.0F, 0.0F, 14.0F));
            ModelPartData back_right_leg = root.addChild("back_right_leg", ModelPartBuilder.create().uv(78, 1).mirrored().cuboid(-1.0F, 0.0F, -1.0F, 4.0F, 5.0F, 5.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, 14.0F));
            return TexturedModelData.of(data, 96, 96);
        }
    }
}
