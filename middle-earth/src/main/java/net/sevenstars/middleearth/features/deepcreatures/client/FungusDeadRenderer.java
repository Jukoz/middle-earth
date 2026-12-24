package net.sevenstars.middleearth.features.deepcreatures.client;

import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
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
import net.sevenstars.middleearth.entity.EntityModelLayersME;
import net.sevenstars.middleearth.features.deepcreatures.FungusDeadEntity;
import net.sevenstars.middleearth.utils.ItemTagsME;
import org.jetbrains.annotations.Nullable;

// Dwarf, orc and goblin dead on the player body with baked rotted skins, sized to their race. They lurch on one bad
// leg (dipping and rolling toward it), their reaching arms drift up and droop out of step, and the head lolls and twitches.
// Each skin has the ME character parts that go with it (3D ears, nose, a dwarf's beard) in the same rot, and a few
// mushrooms grow from the head and shoulders (FungusGrowth).
public class FungusDeadRenderer extends BipedEntityRenderer<FungusDeadEntity, FungusDeadRenderer.State, FungusDeadRenderer.Model> {
    private final float height, width;
    private final Identifier[] skins;

    public FungusDeadRenderer(EntityRendererFactory.Context context, String race, float height, float width) {
        super(context, new Model(context.getPart(EntityModelLayers.PLAYER)), 0.5F * width);
        this.height = height;
        this.width = width;
        skins = new Identifier[]{skin(race, 0), skin(race, 1)};
        addFeature(new Face(this, context, race));
        addFeature(new Growth(this));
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

    // anchors: 0 head, 1 right arm, 2 left arm, 3 body
    private static final FungusGrowth.Spot[] SPOTS = {
        FungusGrowth.Spot.always(0, 1.5F, -8, 0.5F, -10, 0, 15, FungusGrowth.Template.FIRECAP_SMALL, 0.6F),
        FungusGrowth.Spot.of(0, -2, -8, -1.5F, 0, 0, -10, FungusGrowth.Template.GHOST, 0.6F),
        FungusGrowth.Spot.of(0, -4, -5, 1, 0, 0, -75, FungusGrowth.Template.BOLETE, 0.45F),
        FungusGrowth.Spot.of(1, -1, -2, 0, 0, 0, -10, FungusGrowth.Template.AMANITA, 0.45F),
        FungusGrowth.Spot.of(2, 1, -2, 0, 0, 0, 10, FungusGrowth.Template.FIRECAP_SMALL, 0.5F),
        FungusGrowth.Spot.of(3, 1, 4, 2, 0, 0, 0, FungusGrowth.Template.BRACKET, 0.5F),
    };

    // nose shape per skin, as NoseModel names them; dwarves have their own (dwarfNoses)
    private static final String[][] NOSES = {{"villagerCube", "squareCube"}, {"largeCenterCube", "largeHighCube"}};

    // Dwarf noses clear of the eyes: a short square nose, and a broad bulb under a narrow bridge.
    private static ModelPart[] dwarfNoses() {
        ModelData data = new ModelData();
        data.getRoot().addChild("square", ModelPartBuilder.create().uv(0, 0).cuboid(-1, -4, -6, 2, 2, 2, Dilation.NONE), ModelTransform.NONE);
        data.getRoot().addChild("bulb", ModelPartBuilder.create()
                .uv(0, 0).cuboid(-1, -4, -5, 2, 1, 1, Dilation.NONE)
                .uv(0, 4).cuboid(-2, -3, -6, 4, 2, 2, Dilation.NONE), ModelTransform.NONE);
        ModelPart root = TexturedModelData.of(data, 16, 16).createModel();
        return new ModelPart[]{root.getChild("square"), root.getChild("bulb")};
    }

    private static class Face extends FeatureRenderer<State, Model> {
        private static final float EAR_YAW = (float) Math.toRadians(-20), EAR_YAW_RIGHT = (float) Math.toRadians(-160);
        private final ModelPart ears, beard;
        private final ModelPart[] noses = new ModelPart[2];
        private final Identifier[] earTex = new Identifier[2], noseTex = new Identifier[2];
        private final @Nullable Identifier[] beardTex = new Identifier[2];

        Face(FeatureRendererContext<State, Model> context, EntityRendererFactory.Context factory, String race) {
            super(context);
            ears = factory.getPart(EntityModelLayersME.NPC_ENTITY_EAR).getChild("ears");
            ears.getChild("ear_left").yaw = EAR_YAW;
            ears.getChild("ear_right").yaw = EAR_YAW_RIGHT;
            beard = factory.getPart(EntityModelLayersME.NPC_ENTITY_HAIR).getChild("hair");
            ModelPart nose = factory.getPart(EntityModelLayersME.NPC_ENTITY_NOSE).getChild("noseRoot");
            boolean dwarf = race.equals("dwarf");
            ModelPart[] own = dwarf ? dwarfNoses() : null;
            for (int n = 0; n < 2; n++) {
                noses[n] = dwarf ? own[n] : nose.getChild(NOSES[race.equals("orc") ? 0 : 1][n]);
                earTex[n] = part(race, n, "ear");
                noseTex[n] = part(race, n, "nose");
                beardTex[n] = dwarf ? part(race, n, "beard") : null;
            }
        }

        private static Identifier part(String race, int n, String kind) {
            return MiddleEarth.id("textures/entities/fungus_stricken/parts/" + race + "_" + n + "_" + kind + ".png");
        }

        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, State state, float limbAngle, float limbDistance) {
            if (state.invisible) return;
            int overlay = LivingEntityRenderer.getOverlay(state, 0.0F);
            var helmet = state.equippedHeadStack;
            boolean bare = helmet.isEmpty();
            int n = state.skin;
            matrices.push();
            getContextModel().getRootPart().applyTransform(matrices);
            getContextModel().head.applyTransform(matrices);
            // a helmet that covers the beard covers the face, so the nose too
            if (bare || !helmet.isIn(ItemTagsME.CHARACTER_HELMET_HIDE_BEARD)) {
                queue.submitModelPart(noses[n], matrices, RenderLayers.entityCutoutNoCull(noseTex[n]), light, overlay, null);
            }
            if (bare || helmet.isIn(ItemTagsME.CHARACTER_HELMET_SHOW_EARS)) {
                queue.submitModelPart(ears, matrices, RenderLayers.entityCutoutNoCull(earTex[n]), light, overlay, null);
            }
            if (beardTex[n] != null && (bare || !helmet.isIn(ItemTagsME.CHARACTER_HELMET_HIDE_BEARD))) {
                queue.submitModelPart(beard, matrices, RenderLayers.entityCutoutNoCull(beardTex[n]), light, overlay, null);
            }
            matrices.pop();
        }
    }

    private static class Growth extends FeatureRenderer<State, Model> {
        private final FungusGrowth growth = new FungusGrowth();
        private final ModelPart[][] anchors;

        Growth(FeatureRendererContext<State, Model> context) {
            super(context);
            Model m = context.getModel();
            ModelPart root = m.getRootPart();
            anchors = new ModelPart[][]{{root, m.head}, {root, m.rightArm}, {root, m.leftArm}, {root, m.body}};
        }

        @Override
        public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, State state, float limbAngle, float limbDistance) {
            if (state.invisible) return;
            growth.render(matrices, queue, light, LivingEntityRenderer.getOverlay(state, 0.0F), anchors, SPOTS, state.seed);
        }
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
