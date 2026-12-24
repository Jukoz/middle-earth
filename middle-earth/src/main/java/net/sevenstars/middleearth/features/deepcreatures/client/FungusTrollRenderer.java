package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.EntityModelLayersME;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntityModel;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntityRenderState;
import net.sevenstars.middleearth.features.deepcreatures.FungusDeadEntity;

// The cave troll body with a rotted, mushroom-grown skin, on the same broken gait as the other dead (see Lurch).
// Mushrooms crowd its head and shoulders and bracket shelves stand out of its back (FungusGrowth).
public class FungusTrollRenderer extends MobEntityRenderer<FungusDeadEntity, CaveTrollEntityRenderState, FungusTrollRenderer.Model> {
    private static final Identifier TEXTURE = MiddleEarth.id("textures/entities/fungus_stricken/troll.png");

    public FungusTrollRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(EntityModelLayersME.CAVE_TROLL)), 1.1F);
        addFeature(new Growth(this));
    }

    // anchors: 0 head, 1 right arm, 2 left arm, 3 body
    private static final FungusGrowth.Spot[] SPOTS = {
        FungusGrowth.Spot.always(0, 3, -8.5F, 1, 0, 0, 8, FungusGrowth.Template.FIRECAP, 1.0F),
        FungusGrowth.Spot.of(0, -4, -8.5F, -3, 0, 0, -12, FungusGrowth.Template.FIRECAP_SMALL, 1.0F),
        FungusGrowth.Spot.of(0, -1, -8.5F, 4, -10, 0, 0, FungusGrowth.Template.GHOST, 1.2F),
        FungusGrowth.Spot.always(0, -8.5F, -3, 1, 0, 0, -70, FungusGrowth.Template.AMANITA, 0.9F),
        FungusGrowth.Spot.of(0, 6, -8.5F, -5, 0, 0, 15, FungusGrowth.Template.BOLETE, 0.8F),
        FungusGrowth.Spot.always(1, -5, -3.5F, -1, 0, 0, -10, FungusGrowth.Template.AMANITA, 1.1F),
        FungusGrowth.Spot.of(1, -2, -3.5F, 2.5F, 8, 0, 0, FungusGrowth.Template.FIRECAP_SMALL, 1.0F),
        FungusGrowth.Spot.of(1, -8, -3.5F, 3, 0, 0, -20, FungusGrowth.Template.GHOST, 1.0F),
        FungusGrowth.Spot.of(1, -10, 8, 0, 0, -90, 0, FungusGrowth.Template.BRACKET, 1.0F),
        FungusGrowth.Spot.always(2, 5, -3.5F, -1, 0, 0, 10, FungusGrowth.Template.BOLETE, 1.1F),
        FungusGrowth.Spot.of(2, 2, -3.5F, 2.5F, 0, 0, 6, FungusGrowth.Template.FIRECAP, 0.8F),
        FungusGrowth.Spot.of(2, 8, -3.5F, -3, 0, 0, 20, FungusGrowth.Template.GHOST, 1.0F),
        FungusGrowth.Spot.always(3, -6, -30, 8, 0, 0, 0, FungusGrowth.Template.BRACKET, 1.3F),
        FungusGrowth.Spot.of(3, 5, -22, 8, 0, 0, 0, FungusGrowth.Template.BRACKET, 1.0F),
        FungusGrowth.Spot.of(3, -2, -14, 8, 0, 0, 0, FungusGrowth.Template.BRACKET, 1.1F),
        FungusGrowth.Spot.of(3, -11, -40, 3, 0, 0, -10, FungusGrowth.Template.FIRECAP, 1.0F),
        FungusGrowth.Spot.of(3, 12, -40, -2, 0, 0, 10, FungusGrowth.Template.AMANITA, 0.9F),
        FungusGrowth.Spot.of(3, 8, -40, 4, 0, 0, 0, FungusGrowth.Template.GHOST, 1.0F),
    };

    private static class Growth extends FeatureRenderer<CaveTrollEntityRenderState, Model> {
        private final FungusGrowth growth = new FungusGrowth();

        Growth(FeatureRendererContext<CaveTrollEntityRenderState, Model> context) {
            super(context);
        }

        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, CaveTrollEntityRenderState state, float limbAngle, float limbDistance) {
            if (state.invisible) return;
            growth.render(matrices, queue, light, LivingEntityRenderer.getOverlay(state, 0.0F), getContextModel().anchors, SPOTS, ((State) state).seed);
        }
    }

    @Override
    public Identifier getTexture(CaveTrollEntityRenderState state) {
        return TEXTURE;
    }

    @Override
    public CaveTrollEntityRenderState createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(FungusDeadEntity troll, CaveTrollEntityRenderState state, float tickProgress) {
        super.updateRenderState(troll, state, tickProgress);
        state.handSwingProgress = troll.getHandSwingProgress(tickProgress);
        ((State) state).seed = troll.getUuid().hashCode();
    }

    @Override
    protected void scale(CaveTrollEntityRenderState state, MatrixStack matrices) {
        Lurch.tilt(((State) state).seed, state.limbSwingAnimationProgress, state.limbSwingAmplitude, matrices);
        super.scale(state, matrices);
    }

    public static class State extends CaveTrollEntityRenderState {
        public int seed;
    }

    public static class Model extends CaveTrollEntityModel {
        private final ModelPart legRight, legLeft, armRight, armLeft, head;
        final ModelPart[][] anchors;

        public Model(ModelPart root) {
            super(root);
            ModelPart body = root.getChild("root");
            legRight = body.getChild("LegRight");
            legLeft = body.getChild("LegLeft");
            ModelPart upper = body.getChild("body_no_legs");
            armRight = upper.getChild("ArmRight");
            armLeft = upper.getChild("ArmLeft");
            ModelPart noLimbs = upper.getChild("body_no_limbs");
            head = noLimbs.getChild("Head");
            anchors = new ModelPart[][]{{root, body, upper, noLimbs, head}, {root, body, upper, armRight}, {root, body, upper, armLeft},
                {root, body, upper, noLimbs, noLimbs.getChild("body")}};
        }

        @Override
        public void setAngles(CaveTrollEntityRenderState state) {
            super.setAngles(state);
            int seed = ((State) state).seed;
            Lurch.drag(Lurch.badLeg(seed) == 0 ? legRight : legLeft, seed, state.limbSwingAmplitude);
            // the hanging arms rise a little and sink again, out of step
            if (state.handSwingProgress <= 0) {
                armRight.pitch -= (0.7F - Lurch.droop(seed, state.age, 0)) * 0.6F;
                armLeft.pitch -= (0.7F - Lurch.droop(seed, state.age, 1)) * 0.6F;
            }
            head.roll += Lurch.loll(seed, state.age);
        }
    }
}
