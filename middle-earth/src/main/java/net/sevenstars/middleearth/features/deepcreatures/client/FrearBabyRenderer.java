package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.item.ItemModelManager;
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
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.deepcreatures.FrearBabyEntity;

// Always on the wing; a stolen torch hangs under its body. The torch is only drawn, it gives no light.
public class FrearBabyRenderer extends MobEntityRenderer<FrearBabyEntity, FrearBabyRenderer.State, FrearBabyRenderer.Model> {
    public static final EntityModelLayer LAYER = new EntityModelLayer(MiddleEarth.id("nameless_thing_2"), "main");
    private static final Identifier TEXTURE = MiddleEarth.id("textures/entities/nameless/frear_baby.png");
    private final ItemModelManager items;

    public FrearBabyRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(LAYER)), 0.3F);
        items = context.getItemModelManager();
        addFeature(new Carried(this));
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
    public void updateRenderState(FrearBabyEntity baby, State state, float tickProgress) {
        super.updateRenderState(baby, state, tickProgress);
        items.updateForLivingEntity(state.carried, baby.getMainHandStack(), ItemDisplayContext.GROUND, baby);
    }

    public static class State extends LivingEntityRenderState {
        public final ItemRenderState carried = new ItemRenderState();
    }

    private static class Carried extends FeatureRenderer<State, Model> {
        Carried(FeatureRendererContext<State, Model> context) {
            super(context);
        }

        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, State state, float limbAngle, float limbDistance) {
            if (state.carried.isEmpty()) return;
            matrices.push();
            matrices.translate(0, 1.6F, 0);
            matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(180));
            matrices.scale(0.8F, 0.8F, 0.8F);
            state.carried.render(matrices, queue, light, OverlayTexture.DEFAULT_UV, state.outlineColor);
            matrices.pop();
        }
    }

    public static class Model extends EntityModel<State> {
        private final Animation flight;

        public Model(ModelPart root) {
            super(root);
            flight = FrearBabyAnimations.FLIGHT.createAnimation(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            flight.apply((long) (state.age * 50), 1.0F);
        }

        public static TexturedModelData getTexturedModelData() {
            ModelData data = new ModelData();
            ModelPartData parts = data.getRoot();
            ModelPartData root = parts.addChild("root", ModelPartBuilder.create(), ModelTransform.origin(0.0F, 24.0F, 0.0F));
            ModelPartData core = root.addChild("core", ModelPartBuilder.create(), ModelTransform.origin(0.0F, -2.0F, 0.0F));
            ModelPartData armscore = core.addChild("armscore", ModelPartBuilder.create(), ModelTransform.origin(0.0F, 0.0F, 0.0F));
            ModelPartData rightarm = armscore.addChild("rightarm", ModelPartBuilder.create().uv(-1, 0).cuboid(-4.0F, 0.0F, -2.0F, 5.0F, 0.0F, 15.0F, new Dilation(0.0F)), ModelTransform.origin(-3.0F, 0.0F, -2.0F));
            ModelPartData rightarm2 = rightarm.addChild("rightarm2", ModelPartBuilder.create().uv(6, 16).cuboid(-8.0F, 0.0F, -3.0F, 10.0F, 0.0F, 5.0F, new Dilation(0.0F)), ModelTransform.origin(-4.0F, 0.0F, 1.0F));
            ModelPartData leftarm = armscore.addChild("leftarm", ModelPartBuilder.create().uv(-1, 0).mirrored().cuboid(-1.0F, 0.0F, -2.0F, 5.0F, 0.0F, 15.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(3.0F, 0.0F, -2.0F));
            ModelPartData leftarm2 = leftarm.addChild("leftarm2", ModelPartBuilder.create().uv(6, 16).mirrored().cuboid(-2.0F, 0.0F, -3.0F, 10.0F, 0.0F, 5.0F, new Dilation(0.0F)).mirrored(false), ModelTransform.origin(4.0F, 0.0F, 1.0F));
            ModelPartData body = core.addChild("body", ModelPartBuilder.create().uv(0, 22).cuboid(-3.5F, -1.0F, -4.0F, 7.0F, 3.0F, 8.0F, new Dilation(0.0F)), ModelTransform.origin(0.0F, 0.0F, 0.0F));
            return TexturedModelData.of(data, 64, 64);
        }
    }
}
