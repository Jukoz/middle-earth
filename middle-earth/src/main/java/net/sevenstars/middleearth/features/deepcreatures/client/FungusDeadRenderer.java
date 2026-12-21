package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.EquipmentModelData;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.deepcreatures.FungusDeadEntity;

// Dwarf, orc and goblin dead on the player body with baked rotted skins, sized to their race. They lurch on one bad
// leg (dipping and rolling toward it), their reaching arms drift up and droop out of step, and the head lolls and twitches.
public class FungusDeadRenderer extends BipedEntityRenderer<FungusDeadEntity, FungusDeadRenderer.State, FungusDeadRenderer.Model> {
    private final float height, width;
    private final Identifier[] skins;

    public FungusDeadRenderer(EntityRendererFactory.Context context, String race, float height, float width) {
        super(context, new Model(context.getPart(EntityModelLayers.PLAYER)), 0.5F * width);
        this.height = height;
        this.width = width;
        skins = new Identifier[]{skin(race, 0), skin(race, 1)};
        EquipmentModelData<BipedEntityModel<State>> armor = EquipmentModelData.mapToEntityModel(
            EntityModelLayers.PLAYER_EQUIPMENT, context.getEntityModels(), Model::new);
        addFeature(new ArmorFeatureRenderer<>(this, armor, armor, context.getEquipmentRenderer()));
    }

    private static Identifier skin(String race, int n) {
        return MiddleEarth.id("textures/entities/fungus_stricken/" + race + "_" + n + ".png");
    }

    @Override
    public Identifier getTexture(State state) {
        return skins[state.skin];
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void updateRenderState(FungusDeadEntity dead, State state, float tickProgress) {
        super.updateRenderState(dead, state, tickProgress);
        state.skin = Math.floorMod(dead.getUuid().hashCode(), skins.length);
        state.attacking = dead.isAttacking();
        state.seed = dead.getUuid().hashCode();
    }

    @Override
    protected void scale(State state, MatrixStack matrices) {
        Lurch.tilt(state.seed, state.limbSwingAnimationProgress, state.limbSwingAmplitude, matrices);
        matrices.scale(width * 0.9375F, height * 0.9375F, width * 0.9375F);
    }

    public static class State extends BipedEntityRenderState {
        public int skin;
        public boolean attacking;
        public int seed;
    }

    public static class Model extends BipedEntityModel<State> {
        public Model(ModelPart root) {
            super(root);
        }

        @Override
        public void setAngles(State state) {
            super.setAngles(state);
            // the zombie's reaching arms, lifted higher while it attacks, drooping and rising again out of step
            float swing = MathHelper.sin(state.handSwingProgress * MathHelper.PI);
            float lift = state.attacking ? MathHelper.PI / 1.5F : MathHelper.PI / 2.25F;
            float droop = state.attacking ? 0.3F : 1.0F;
            rightArm.pitch = -lift + swing * 0.6F + Lurch.droop(state.seed, state.age, 0) * droop;
            leftArm.pitch = -lift + swing * 0.6F + Lurch.droop(state.seed, state.age, 1) * droop;
            rightArm.yaw = -0.1F;
            leftArm.yaw = 0.1F;
            ModelPart bad = Lurch.badLeg(state.seed) == 0 ? rightLeg : leftLeg;
            Lurch.drag(bad, state.seed, state.limbSwingAmplitude);
            head.roll += Lurch.loll(state.seed, state.age);
        }
    }
}
