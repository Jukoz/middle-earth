package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.model.*;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.animation.Animation;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.AnimationState;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.client.RenderUtil;
import net.sevenstars.middleearth.features.deepcreatures.IsopodEntity;

// Four shell colours, the mushroom overlays on top (firecap and ghostcap also drawn faintly emissive), upside down
// while it clings to a ceiling, and the ball shape while curled.
public class IsopodRenderer extends MobEntityRenderer<IsopodEntity, IsopodRenderer.State, IsopodRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("nameless_thing_3"), "main");
    private static final String PATH = "textures/entities/nameless/isopod/";
    private static final Identifier[] COLORS = {tex("brown"), tex("cave"), tex("blurple"), tex("gray")};
    private static final Identifier[] OVERLAYS = {null, tex("overlay_bolete"), tex("overlay_amanita"), tex("overlay_firecap"), tex("overlay_ghostcap")};
    private static final Identifier[] GLOWS = {null, null, null, tex("overlay_firecap_glow"), tex("overlay_ghostcap_glow")};

    private static Identifier tex(String name) {
        return MiddleEarth.id(PATH + name + ".png");
    }

    public IsopodRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(LAYER)), 0.6F);
        addFeature(new Growths(this));
    }

    @Override
    public Identifier getTexture(State state) {
        return COLORS[Math.floorMod(state.color, COLORS.length)];
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(IsopodEntity isopod, State state, float tickProgress) {
        super.updateRenderState(isopod, state, tickProgress);
        state.curl.copyFrom(isopod.curlState);
        state.curled = isopod.curled();
        state.clinging = isopod.clinging();
        state.color = isopod.color();
        state.mushroom = Math.clamp(isopod.mushroom(), 0, OVERLAYS.length - 1);
    }

    @Override
    protected void setupTransforms(State state, MatrixStack matrices, float bodyYaw, float baseHeight) {
        super.setupTransforms(state, matrices, bodyYaw, baseHeight);
        if (state.clinging) {
            matrices.translate(0, state.height, 0);
            matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(180));
        }
    }

    public static class State extends LivingEntityRenderState {
        public final AnimationState curl = new AnimationState();
        public boolean curled, clinging;
        public int color, mushroom;
    }

    private static class Growths extends FeatureRenderer<State, Model> {
        Growths(FeatureRendererContext<State, Model> context) {
            super(context);
        }

        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, State state, float limbAngle, float limbDistance) {
            if (state.mushroom == 0) return;
            RenderUtil.renderCutoutTexture(getContextModel(), state, matrices, queue, OVERLAYS[state.mushroom], light, OverlayTexture.DEFAULT_UV);
            if (GLOWS[state.mushroom] != null) {
                RenderUtil.renderEmissiveTexture(getContextModel(), state, matrices, queue, GLOWS[state.mushroom], light, OverlayTexture.DEFAULT_UV);
            }
        }
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart curled;
        private final Animation walk, ball;

        public Model(ModelPart root) {
            super(root);
            curled = root.getChild("root").getChild("curled");
            walk = IsopodAnimations.WALK.createAnimation(root);
            ball = IsopodAnimations.BALL.createAnimation(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            curled.visible = state.curled;
            if (state.curled) {
                // the ball animation curls up in its first 0.6 s; hold it there
                ball.apply(Math.min(state.curl.getTimeInMilliseconds(state.age), 600L), 1.0F);
            } else {
                walk.applyWalking(state.limbSwingAnimationProgress, state.limbSwingAmplitude, 2.0F, 2.5F);
            }
        }

        public static TexturedModelData getTexturedModelData() {
            ModelData data = new ModelData();
            ModelPartData parts = data.getRoot();
            ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(0.0F, 24.0F, 0.0F));
            ModelPartData uncurled = root.addChild("uncurled", ModelPartBuilder.create().uv(0, 37).cuboid(-4.0F, -2.0F, -14.0F, 8.0F, 3.0F, 14.0F, new Dilation(0.0F)).uv(0, 16).cuboid(-5.0F, -7.0F, -14.0F, 10.0F, 6.0F, 14.0F, new Dilation(0.0F)).uv(48, 16).cuboid(-4.0F, -6.0F, 0.0F, 8.0F, 5.0F, 3.0F, new Dilation(0.0F)).uv(0, 0).cuboid(-7.0F, -1.0F, -15.0F, 14.0F, 0.0F, 16.0F, new Dilation(0.001F)).uv(47, 38).cuboid(-7.0F, -1.0F, 1.0F, 14.0F, 0.0F, 5.0F, new Dilation(0.001F)), ModelTransform.origin(0.0F, -2.8F, 10.0F));
            ModelPartData head = uncurled.addChild("head", ModelPartBuilder.create().uv(44, 43).cuboid(-4.0F, -5.25F, -4.75F, 8.0F, 7.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -0.75F, -13.25F));
            ModelPartData antennar = head.addChild("antennar", ModelPartBuilder.create().uv(1, 72).mirrored().cuboid(-5.0F, 0.0F, -5.0F, 6.0F, 0.0F, 5.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(-1.0F, 0.75F, -4.75F));
            ModelPartData antennal = head.addChild("antennal", ModelPartBuilder.create().uv(1, 72).cuboid(-1.0F, 0.0F, -5.0F, 6.0F, 0.0F, 5.0F, new Dilation(0.0F)), ModelTransform.origin(1.0F, 0.75F, -4.75F));
            ModelPartData legs_left = uncurled.addChild("legs_left", ModelPartBuilder.create(), ModelTransform.origin(4.5F, 1.0F, -10.0F));
            ModelPartData back_thing2 = legs_left.addChild("back_thing2", ModelPartBuilder.create(), ModelTransform.origin(-0.6554F, 1.0175F, 11.0F));
            back_thing2.addChild("back_thing2_r1", ModelPartBuilder.create().uv(1, 65).cuboid(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 0.0F, 0.0F, 1.3697F, -0.748F, 0.5033F));
            ModelPartData left_leg1 = legs_left.addChild("left_leg1", ModelPartBuilder.create(), ModelTransform.origin(-0.6554F, -0.0325F, -6.0F));
            left_leg1.addChild("left_leg1_r1", ModelPartBuilder.create().uv(1, 65).cuboid(-2.0F, 0.0F, -1.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(1.1554F, 1.5325F, 2.0F, -1.5708F, 0.0F, 0.3927F));
            ModelPartData left_leg2 = legs_left.addChild("left_leg2", ModelPartBuilder.create(), ModelTransform.origin(-0.6554F, -0.0325F, -2.0F));
            left_leg2.addChild("left_leg2_r1", ModelPartBuilder.create().uv(12, 65).cuboid(-0.3844F, -1.5F, -0.1187F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(0.0F, 0.1F, -0.5F, -1.5708F, 0.0F, 0.3927F));
            ModelPartData left_leg3 = legs_left.addChild("left_leg3", ModelPartBuilder.create(), ModelTransform.origin(-0.6554F, -0.0325F, 1.5F));
            left_leg3.addChild("left_leg3_r1", ModelPartBuilder.create().uv(22, 65).cuboid(-2.0F, 0.0F, -1.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(1.1554F, 1.5325F, 1.5F, -1.5708F, 0.0F, 0.3927F));
            ModelPartData left_leg5 = legs_left.addChild("left_leg5", ModelPartBuilder.create(), ModelTransform.origin(-0.6707F, 0.0652F, 8.5F));
            left_leg5.addChild("left_leg5_r1", ModelPartBuilder.create().uv(12, 65).cuboid(-2.0F, 0.0F, -1.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(1.9207F, -0.3152F, -1.5F, 1.5708F, 0.0F, 0.3927F));
            ModelPartData left_leg4 = legs_left.addChild("left_leg4", ModelPartBuilder.create(), ModelTransform.origin(-0.6554F, -0.0325F, 5.0F));
            left_leg4.addChild("left_leg4_r1", ModelPartBuilder.create().uv(32, 65).cuboid(-2.0F, 0.0F, -1.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)), ModelTransform.of(1.1554F, 1.5325F, 1.0F, -1.5708F, 0.0F, 0.3927F));
            ModelPartData legs_right = uncurled.addChild("legs_right", ModelPartBuilder.create(), ModelTransform.origin(4.5F, 1.0F, -10.0F));
            ModelPartData back_thing = legs_right.addChild("back_thing", ModelPartBuilder.create(), ModelTransform.origin(-8.3446F, 1.0175F, 11.0F));
            back_thing.addChild("back_thing_r1", ModelPartBuilder.create().uv(1, 65).mirrored().cuboid(-2.5F, -1.5F, 0.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(0.0F, 0.0F, 0.0F, 1.3697F, 0.748F, -0.5033F));
            ModelPartData right_leg4 = legs_right.addChild("right_leg4", ModelPartBuilder.create(), ModelTransform.origin(-8.3446F, -0.0325F, 5.0F));
            right_leg4.addChild("right_leg4_r1", ModelPartBuilder.create().uv(32, 65).mirrored().cuboid(-3.0F, 0.0F, -1.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(-1.1554F, 1.5325F, 1.0F, -1.5708F, 0.0F, -0.3927F));
            ModelPartData right_leg1 = legs_right.addChild("right_leg1", ModelPartBuilder.create(), ModelTransform.origin(-8.3446F, -0.0325F, -6.0F));
            right_leg1.addChild("right_leg1_r1", ModelPartBuilder.create().uv(1, 65).mirrored().cuboid(-3.0F, 0.0F, -1.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(-1.1554F, 1.5325F, 2.0F, -1.5708F, 0.0F, -0.3927F));
            ModelPartData right_leg2 = legs_right.addChild("right_leg2", ModelPartBuilder.create(), ModelTransform.origin(-8.3446F, -0.0325F, -2.0F));
            right_leg2.addChild("right_leg2_r1", ModelPartBuilder.create().uv(12, 65).mirrored().cuboid(-3.0F, 0.0F, -1.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(-1.1554F, 1.5325F, 1.0F, -1.5708F, 0.0F, -0.3927F));
            ModelPartData right_leg5 = legs_right.addChild("right_leg5", ModelPartBuilder.create(), ModelTransform.origin(-8.3293F, 0.0652F, 8.5F));
            right_leg5.addChild("right_leg5_r1", ModelPartBuilder.create().uv(12, 65).mirrored().cuboid(-3.0F, 0.0F, -1.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(-1.9207F, -0.3152F, -1.5F, 1.5708F, 0.0F, -0.3927F));
            ModelPartData right_leg3 = legs_right.addChild("right_leg3", ModelPartBuilder.create(), ModelTransform.origin(-8.3446F, -0.0325F, 1.5F));
            right_leg3.addChild("right_leg3_r1", ModelPartBuilder.create().uv(22, 65).mirrored().cuboid(-3.0F, 0.0F, -1.0F, 5.0F, 3.0F, 0.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.of(-1.1554F, 1.5325F, 1.5F, -1.5708F, 0.0F, -0.3927F));
            ModelPartData curled = root.addChild("curled", ModelPartBuilder.create().uv(0, 77).cuboid(-5.0F, -8.0F, 2.0F, 10.0F, 10.0F, 10.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -1.8F, -6.0F));
            ModelPartData head2 = curled.addChild("head2", ModelPartBuilder.create().uv(44, 43).cuboid(-4.0F, -7.0F, 1.0F, 8.0F, 7.0F, 4.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));
            ModelPartData antennal2 = head2.addChild("antennal2", ModelPartBuilder.create().uv(1, 72).cuboid(-1.0F, 0.0F, -5.0F, 6.0F, 0.0F, 5.0F, new Dilation(0.0F)), ModelTransform.origin(1.0F, -1.0F, 1.0F));
            ModelPartData antennar2 = head2.addChild("antennar2", ModelPartBuilder.create().uv(1, 72).mirrored().cuboid(-7.0F, 0.0F, -5.0F, 6.0F, 0.0F, 5.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(1.0F, -1.0F, 1.0F));
            return TexturedModelData.of(data, 128, 128);
        }
    }
}
