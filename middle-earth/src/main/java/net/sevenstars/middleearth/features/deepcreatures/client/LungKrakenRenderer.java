package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.model.*;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.animation.Animation;
import net.minecraft.client.render.entity.model.EntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.state.LivingEntityRenderState;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.deepcreatures.LungKrakenEntity;

// Resting pose with a slow tail sway; the open-jawed pose while it lunges.
public class LungKrakenRenderer extends MobEntityRenderer<LungKrakenEntity, LungKrakenRenderer.State, LungKrakenRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("nameless_thing_5"), "main");
    private static final Identifier TEXTURE = MiddleEarth.id("textures/entities/nameless/lung_kraken.png");

    public LungKrakenRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(LAYER)), 0);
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
    public void updateRenderState(LungKrakenEntity kraken, State state, float tickProgress) {
        super.updateRenderState(kraken, state, tickProgress);
        state.lunging = kraken.mode() == LungKrakenEntity.LUNGING;
    }

    public static class State extends LivingEntityRenderState {
        public boolean lunging;
    }

    public static class Model extends EntityModel<State> {
        private final ModelPart tail, neck;
        private final Animation idle, pose;

        public Model(ModelPart root) {
            super(root);
            ModelPart torso = root.getChild("root").getChild("torso");
            tail = torso.getChild("tail");
            neck = torso.getChild("neck");
            idle = LungKrakenAnimations.IDLE.createAnimation(root);
            pose = LungKrakenAnimations.POSE.createAnimation(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            (state.lunging ? pose : idle).applyStatic();
            tail.yaw += MathHelper.sin(state.age * 0.05F) * 0.15F;
            neck.yaw += MathHelper.sin(state.age * 0.05F + 1.5F) * 0.05F + state.relativeHeadYaw * MathHelper.RADIANS_PER_DEGREE * 0.3F;
        }

        public static TexturedModelData getTexturedModelData() {
            ModelData data = new ModelData();
            ModelPartData parts = data.getRoot();
            ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(0.0F, 24.0F, 0.0F));
            ModelPartData torso = root.addChild("torso", ModelPartBuilder.create().uv(0, 94).cuboid(-14.0F, -14.0F, -33.0F, 28.0F, 36.0F, 50.0F, new Dilation(0.0F)).uv(152, 197).cuboid(0.0F, -44.0F, -33.0F, 0.0F, 30.0F, 50.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -16.0F, 7.0F));
            ModelPartData neck = torso.addChild("neck", ModelPartBuilder.create().uv(0, 0).cuboid(-10.0F, -23.0F, -21.0F, 20.0F, 36.0F, 58.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));
            ModelPartData skull = neck.addChild("skull", ModelPartBuilder.create().uv(254, 7).cuboid(-11.0F, -3.0F, 0.0F, 22.0F, 7.0F, 30.0F, new Dilation(0.0F)).uv(-30, 0).cuboid(-11.0F, 0.0F, 0.0F, 22.0F, 0.0F, 30.0F, new Dilation(0.0F)).uv(0, 385).cuboid(-13.0F, -12.0F, -10.0F, 26.0F, 9.0F, 43.0F, new Dilation(0.0F)).uv(152, 197).cuboid(-9.0F, 2.0F, 11.0F, 18.0F, 19.0F, 17.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -2.0F, 33.0F));
            ModelPartData frontwhisker = skull.addChild("frontwhisker", ModelPartBuilder.create().uv(68, 0).cuboid(-11.0F, 0.0F, 0.0F, 22.0F, 0.0F, 30.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 4.0F, 30.0F));
            ModelPartData leftwhisker = skull.addChild("leftwhisker", ModelPartBuilder.create().uv(-10, 30).cuboid(-22.0F, 0.0F, -8.0F, 22.0F, 0.0F, 10.0F, new Dilation(0.0F)), ModelTransform.origin(-11.0F, 4.0F, 28.0F));
            ModelPartData rightwhisker = skull.addChild("rightwhisker", ModelPartBuilder.create().uv(-10, 30).mirrored().cuboid(0.0F, 0.0F, -8.0F, 22.0F, 0.0F, 10.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(11.0F, 4.0F, 28.0F));
            ModelPartData leftwhisker2 = skull.addChild("leftwhisker2", ModelPartBuilder.create().uv(78, 30).cuboid(-22.0F, 0.0F, -18.0F, 22.0F, 0.0F, 20.0F, new Dilation(0.0F)), ModelTransform.origin(-11.0F, 0.0F, 18.0F));
            ModelPartData rightwhisker2 = skull.addChild("rightwhisker2", ModelPartBuilder.create().uv(78, 30).mirrored().cuboid(0.0F, 0.0F, -18.0F, 22.0F, 0.0F, 20.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(11.0F, 0.0F, 18.0F));
            ModelPartData jaw = skull.addChild("jaw", ModelPartBuilder.create().uv(252, 265).cuboid(-11.0F, 0.0F, 6.0F, 22.0F, 9.0F, 30.0F, new Dilation(0.0F)).uv(-30, 94).cuboid(-11.0F, 4.0F, 6.0F, 22.0F, 0.0F, 30.0F, new Dilation(0.0F)).uv(76, 180).cuboid(-9.0F, -15.0F, 17.0F, 18.0F, 19.0F, 17.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -6.0F));
            ModelPartData muscle = jaw.addChild("muscle", ModelPartBuilder.create().uv(0, 180).cuboid(-10.5F, -23.0F, -18.0F, 21.0F, 23.0F, 17.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 4.0F, 24.0F));
            ModelPartData jawwhisker = jaw.addChild("jawwhisker", ModelPartBuilder.create().uv(112, 0).cuboid(-46.0F, 0.0F, -28.0F, 46.0F, 0.0F, 30.0F, new Dilation(0.0F)), ModelTransform.origin(-11.0F, 9.0F, 34.0F));
            ModelPartData jawwhisker2 = jaw.addChild("jawwhisker2", ModelPartBuilder.create().uv(112, 0).mirrored().cuboid(0.0F, 0.0F, -28.0F, 46.0F, 0.0F, 30.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(11.0F, 9.0F, 34.0F));
            ModelPartData tail = torso.addChild("tail", ModelPartBuilder.create().uv(252, 197).cuboid(-7.0F, -16.0F, -37.0F, 14.0F, 28.0F, 40.0F, new Dilation(0.0F)).uv(0, 180).cuboid(0.0F, -44.0F, -37.0F, 0.0F, 73.0F, 40.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -4.0F, -24.0F));
            ModelPartData legscore2 = tail.addChild("legscore2", ModelPartBuilder.create(), ModelTransform.origin(2.0F, 0.0F, -25.0F));
            ModelPartData leftleg7 = legscore2.addChild("leftleg7", ModelPartBuilder.create().uv(352, 119).cuboid(-6.0F, -8.0F, -16.0F, 10.0F, 16.0F, 20.0F, new Dilation(0.0F)), ModelTransform.origin(-6.0F, 0.0F, 0.0F));
            ModelPartData leftleg8 = leftleg7.addChild("leftleg8", ModelPartBuilder.create().uv(0, 293).cuboid(-6.0F, -11.0F, -25.0F, 12.0F, 22.0F, 25.0F, new Dilation(0.0F)), ModelTransform.origin(-1.0F, 0.0F, -14.0F));
            ModelPartData leftleg9 = leftleg8.addChild("leftleg9", ModelPartBuilder.create().uv(0, 293).cuboid(-6.0F, -11.0F, -25.0F, 12.0F, 22.0F, 25.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -22.0F));
            ModelPartData leftleg10 = leftleg9.addChild("leftleg10", ModelPartBuilder.create().uv(318, 304).cuboid(-5.0F, -9.0F, -21.0F, 10.0F, 18.0F, 21.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -22.0F));
            ModelPartData leftleg11 = leftleg10.addChild("leftleg11", ModelPartBuilder.create().uv(318, 304).cuboid(-5.0F, -9.0F, -21.0F, 10.0F, 18.0F, 21.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData leftleg12 = leftleg11.addChild("leftleg12", ModelPartBuilder.create().uv(360, 189).cuboid(-3.0F, -5.0F, -18.0F, 6.0F, 10.0F, 18.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData rightleg7 = legscore2.addChild("rightleg7", ModelPartBuilder.create().uv(352, 119).mirrored().cuboid(-4.0F, -8.0F, -16.0F, 10.0F, 16.0F, 20.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(2.0F, 0.0F, 0.0F));
            ModelPartData rightleg8 = rightleg7.addChild("rightleg8", ModelPartBuilder.create().uv(0, 293).mirrored().cuboid(-6.0F, -11.0F, -25.0F, 12.0F, 22.0F, 25.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(1.0F, 0.0F, -14.0F));
            ModelPartData rightleg9 = rightleg8.addChild("rightleg9", ModelPartBuilder.create().uv(0, 293).mirrored().cuboid(-6.0F, -11.0F, -25.0F, 12.0F, 22.0F, 25.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -22.0F));
            ModelPartData rightleg10 = rightleg9.addChild("rightleg10", ModelPartBuilder.create().uv(318, 304).mirrored().cuboid(-5.0F, -9.0F, -21.0F, 10.0F, 18.0F, 21.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -22.0F));
            ModelPartData rightleg11 = rightleg10.addChild("rightleg11", ModelPartBuilder.create().uv(318, 304).mirrored().cuboid(-5.0F, -9.0F, -21.0F, 10.0F, 18.0F, 21.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData rightleg12 = rightleg11.addChild("rightleg12", ModelPartBuilder.create().uv(360, 189).mirrored().cuboid(-3.0F, -5.0F, -18.0F, 6.0F, 10.0F, 18.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData tail2 = tail.addChild("tail2", ModelPartBuilder.create().uv(156, 122).cuboid(-6.0F, -12.0F, -48.0F, 12.0F, 26.0F, 49.0F, new Dilation(0.0F)).uv(156, 0).cuboid(0.0F, -41.0F, -48.0F, 0.0F, 73.0F, 49.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, -3.0F, -34.0F));
            ModelPartData tail3 = tail2.addChild("tail3", ModelPartBuilder.create().uv(254, 44).cuboid(-4.0F, -10.0F, -33.0F, 8.0F, 22.0F, 36.0F, new Dilation(0.0F)).uv(80, 180).cuboid(0.0F, -41.0F, -33.0F, 0.0F, 73.0F, 36.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -43.0F));
            ModelPartData tail4 = tail3.addChild("tail4", ModelPartBuilder.create().uv(244, 351).cuboid(-3.0F, -7.0F, -21.0F, 6.0F, 16.0F, 23.0F, new Dilation(0.0F)).uv(152, 277).cuboid(0.0F, -41.0F, -21.0F, 0.0F, 73.0F, 23.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -30.0F));
            ModelPartData tail5 = tail4.addChild("tail5", ModelPartBuilder.create().uv(198, 277).cuboid(0.0F, -41.0F, -21.0F, 0.0F, 73.0F, 23.0F, new Dilation(0.0F)).uv(360, 217).cuboid(-2.0F, -4.0F, -17.0F, 4.0F, 10.0F, 19.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -19.0F));
            ModelPartData tail6 = tail5.addChild("tail6", ModelPartBuilder.create().uv(80, 289).cuboid(0.0F, -41.0F, -23.0F, 0.0F, 73.0F, 23.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -21.0F));
            ModelPartData legscore = torso.addChild("legscore", ModelPartBuilder.create(), ModelTransform.origin(0.0F, 5.0F, -20.0F));
            ModelPartData leftleg = legscore.addChild("leftleg", ModelPartBuilder.create().uv(352, 119).cuboid(-5.0F, -8.0F, -16.0F, 10.0F, 16.0F, 20.0F, new Dilation(0.0F)), ModelTransform.origin(-14.0F, 0.0F, -4.0F));
            ModelPartData leftleg2 = leftleg.addChild("leftleg2", ModelPartBuilder.create().uv(0, 293).cuboid(-6.0F, -11.0F, -25.0F, 12.0F, 22.0F, 25.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -14.0F));
            ModelPartData leftleg3 = leftleg2.addChild("leftleg3", ModelPartBuilder.create().uv(0, 293).cuboid(-6.0F, -11.0F, -25.0F, 12.0F, 22.0F, 25.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -22.0F));
            ModelPartData leftleg4 = leftleg3.addChild("leftleg4", ModelPartBuilder.create().uv(318, 304).cuboid(-5.0F, -9.0F, -21.0F, 10.0F, 18.0F, 21.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -22.0F));
            ModelPartData leftleg5 = leftleg4.addChild("leftleg5", ModelPartBuilder.create().uv(318, 304).cuboid(-5.0F, -9.0F, -21.0F, 10.0F, 18.0F, 21.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData leftleg6 = leftleg5.addChild("leftleg6", ModelPartBuilder.create().uv(356, 265).cuboid(-4.0F, -7.0F, -20.0F, 8.0F, 14.0F, 20.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData leftleg13 = leftleg6.addChild("leftleg13", ModelPartBuilder.create().uv(356, 265).cuboid(-4.0F, -7.0F, -20.0F, 8.0F, 14.0F, 20.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData leftleg14 = leftleg13.addChild("leftleg14", ModelPartBuilder.create().uv(360, 189).cuboid(-3.0F, -5.0F, -18.0F, 6.0F, 10.0F, 18.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData rightleg = legscore.addChild("rightleg", ModelPartBuilder.create().uv(352, 119).mirrored().cuboid(-5.0F, -8.0F, -16.0F, 10.0F, 16.0F, 20.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(14.0F, 0.0F, -4.0F));
            ModelPartData rightleg2 = rightleg.addChild("rightleg2", ModelPartBuilder.create().uv(0, 293).mirrored().cuboid(-6.0F, -11.0F, -25.0F, 12.0F, 22.0F, 25.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -14.0F));
            ModelPartData rightleg3 = rightleg2.addChild("rightleg3", ModelPartBuilder.create().uv(0, 293).mirrored().cuboid(-6.0F, -11.0F, -25.0F, 12.0F, 22.0F, 25.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -22.0F));
            ModelPartData rightleg4 = rightleg3.addChild("rightleg4", ModelPartBuilder.create().uv(318, 304).mirrored().cuboid(-5.0F, -9.0F, -21.0F, 10.0F, 18.0F, 21.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -22.0F));
            ModelPartData rightleg5 = rightleg4.addChild("rightleg5", ModelPartBuilder.create().uv(318, 304).mirrored().cuboid(-5.0F, -9.0F, -21.0F, 10.0F, 18.0F, 21.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData rightleg6 = rightleg5.addChild("rightleg6", ModelPartBuilder.create().uv(356, 265).mirrored().cuboid(-4.0F, -7.0F, -20.0F, 8.0F, 14.0F, 20.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData rightleg13 = rightleg6.addChild("rightleg13", ModelPartBuilder.create().uv(356, 265).mirrored().cuboid(-4.0F, -7.0F, -20.0F, 8.0F, 14.0F, 20.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            ModelPartData rightleg14 = rightleg13.addChild("rightleg14", ModelPartBuilder.create().uv(360, 189).mirrored().cuboid(-3.0F, -5.0F, -18.0F, 6.0F, 10.0F, 18.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(0.0F, 0.0F, -18.0F));
            return TexturedModelData.of(data, 512, 512);
        }
    }
}
