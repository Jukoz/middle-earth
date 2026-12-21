package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.entity.EntityModelLayersME;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntityModel;
import net.sevenstars.middleearth.entity.beasts.cave_troll.CaveTrollEntityRenderState;
import net.sevenstars.middleearth.features.deepcreatures.FungusDeadEntity;

// The cave troll body with a rotted, mushroom-grown skin, on the same broken gait as the other dead (see Lurch).
public class FungusTrollRenderer extends MobEntityRenderer<FungusDeadEntity, CaveTrollEntityRenderState, FungusTrollRenderer.Model> {
    private static final Identifier TEXTURE = MiddleEarth.id("textures/entities/fungus_stricken/troll.png");

    public FungusTrollRenderer(EntityRendererFactory.Context context) {
        super(context, new Model(context.getPart(EntityModelLayersME.CAVE_TROLL)), 1.1F);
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

        public Model(ModelPart root) {
            super(root);
            ModelPart body = root.getChild("root");
            legRight = body.getChild("LegRight");
            legLeft = body.getChild("LegLeft");
            ModelPart upper = body.getChild("body_no_legs");
            armRight = upper.getChild("ArmRight");
            armLeft = upper.getChild("ArmLeft");
            head = upper.getChild("body_no_limbs").getChild("Head");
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
