package net.sevenstars.middleearth.features.npcs.renderer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.ElytraFeatureRenderer;
import net.minecraft.client.render.entity.feature.HeadFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.BipedEntityModel.ArmPose;
import net.minecraft.client.render.entity.model.EntityModelLayer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.EquipmentModelData;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.config.ClientConfigME;
import net.sevenstars.middleearth.features.npcs.NpcEntity;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;
import net.sevenstars.middleearth.features.npcs.NpcTextureData;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.item.utils.TwoHandedItems;
import net.sevenstars.middleearth.registries.AtlasesME;
import net.sevenstars.middleearth.utils.ItemTagsME;


@Environment(EnvType.CLIENT)
public class NpcEntityRenderer extends BipedEntityRenderer<NpcEntity, NpcEntityRenderState, BipedEntityModel<NpcEntityRenderState>> {
    // Emissive eyes show at or below this light level
    private static final int EMISSIVE_EYES_LIGHT = 8;
    // In ticks
    private static final int BLINK_INTERVAL = 80;
    private static final int BLINK_DURATION = 3;

    private static final RenderLayer BUBBLE = RenderLayers.entityCutoutNoCull(MiddleEarth.id("textures/entity/npc/speech_bubble.png"));
    // In blocks, 11 by 9 pixels. Its tail, three pixels in, is over the middle of the head
    private static final float BUBBLE_LEFT = -3 / 16f, BUBBLE_RIGHT = 8 / 16f, BUBBLE_HEIGHT = 9 / 16f;
    // Over the head, and over the name when that shows
    private static final float BUBBLE_GAP = 0.35f, BUBBLE_NAME_GAP = 0.55f;

    private static final ItemStack TORCH = new ItemStack(Items.TORCH);
    // On the one who carries it. The full light of a torch stands out too much, as the ground stays dark
    private static final int TORCH_LIGHT = 11;

    public NpcEntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER)), 0.5f);
        features.removeIf(feature -> feature instanceof HeadFeatureRenderer || feature instanceof ElytraFeatureRenderer);
        SpriteAtlasTexture atlas = context.getSpriteAtlasTexture(AtlasesME.CHARACTER_TEXTURES);
        // Drawn in the order given, over one another
        features.addFirst(new NpcPartFeatureRenderer(this, atlas, getModel(), state -> true,
                NpcRenderedPart.BODY, NpcRenderedPart.HEAD, NpcRenderedPart.EYE, NpcRenderedPart.EYEBROW, NpcRenderedPart.SCAR, NpcRenderedPart.BEARD,
                NpcRenderedPart.CLOTHING_BASE, NpcRenderedPart.CLOTHING_OVER, NpcRenderedPart.CLOTHING_EXTRA, NpcRenderedPart.HAIR, NpcRenderedPart.EYE_EMISSIVE));
        EquipmentModelData<BipedEntityModel<NpcEntityRenderState>> armor = EquipmentModelData.mapToEntityModel(
                EntityModelLayers.PLAYER_EQUIPMENT, context.getEntityModels(), BipedEntityModel::new);
        addFeature(new ArmorFeatureRenderer<>(this, armor, armor, context.getEquipmentRenderer()));
        addFeature(new NpcPartFeatureRenderer(this, atlas, partModel(context, NpcPartModels.NPC_HAIR), state -> state.detailed && state.canShowHair, NpcRenderedPart.HAIR_ADDON));
        addFeature(new NpcPartFeatureRenderer(this, atlas, partModel(context, NpcPartModels.NPC_HAIR), state -> state.detailed && state.canShowBeard, NpcRenderedPart.BEARD_ADDON));
        addFeature(new NpcPartFeatureRenderer(this, atlas, partModel(context, NpcPartModels.NPC_EAR), state -> state.detailed && state.canShowEars, NpcRenderedPart.EAR));
        addFeature(new NpcPartFeatureRenderer(this, atlas, partModel(context, NpcPartModels.NPC_NOSE), state -> state.detailed, NpcRenderedPart.NOSE));
        addFeature(new NpcPartFeatureRenderer(this, atlas, partModel(context, NpcPartModels.NPC_FEET), state -> state.detailed && state.canShowFeet, NpcRenderedPart.FEET));
    }

    private static BipedEntityModel<NpcEntityRenderState> partModel(EntityRendererFactory.Context context, EntityModelLayer layer) {
        return new BipedEntityModel<>(context.getPart(layer));
    }

    @Override
    public NpcEntityRenderState createRenderState() {
        return new NpcEntityRenderState();
    }

    @Override
    public void updateRenderState(NpcEntity npc, NpcEntityRenderState state, float tickDelta) {
        super.updateRenderState(npc, state, tickDelta);
        NpcTextureData textures = npc.identity().textures();
        state.parts = textures.parts();
        state.simplified = ClientConfigME.ENABLE_SIMPLIFIED_CHARACTER_RENDERING && state.parts.containsKey(NpcRenderedPart.SIMPLIFIED_SKIN);
        state.emissiveEyes = textures.emissiveEyes() && npc.getEntityWorld().getLightLevel(npc.getBlockPos()) <= EMISSIVE_EYES_LIGHT;
        state.blinking = npc.isSleeping() || npc.age % BLINK_INTERVAL >= BLINK_INTERVAL - BLINK_DURATION;
        state.speaking = npc.isSpeaking() && npc.isAlive() && !state.invisible;
        state.detailed = state.within(ClientConfigME.LOD_NPC_FEATURES_DISTANCE);

        // A sleeper has laid down what it wears and holds
        ItemStack helmet = npc.isSleeping() ? ItemStack.EMPTY : npc.getEquippedStack(EquipmentSlot.HEAD);
        var attachment = helmet.get(DataComponentTypesME.HELMET_ATTACHMENT_DATA);
        boolean hoodDown = attachment == null || attachment.down();
        state.canShowEars = helmet.isEmpty() || helmet.isIn(ItemTagsME.CHARACTER_HELMET_SHOW_EARS) && hoodDown;
        state.canShowHair = helmet.isEmpty() || !helmet.isIn(ItemTagsME.CHARACTER_HELMET_HIDE_HAIR) && hoodDown;
        state.canShowBeard = helmet.isEmpty() || !helmet.isIn(ItemTagsME.CHARACTER_HELMET_HIDE_BEARD);
        state.canShowFeet = npc.isSleeping() || npc.getEquippedStack(EquipmentSlot.FEET).isEmpty();

        // Armour and held items are skipped past this distance
        if(npc.isSleeping() || !state.within(ClientConfigME.LOD_NPC_ARMOR_DISTANCE)) {
            state.equippedHeadStack = ItemStack.EMPTY;
            state.equippedChestStack = ItemStack.EMPTY;
            state.equippedLegsStack = ItemStack.EMPTY;
            state.equippedFeetStack = ItemStack.EMPTY;
            state.leftHandItemState.clear();
            state.rightHandItemState.clear();
        } else if(carriesTorch(npc)) {
            boolean left = npc.getMainArm() == Arm.RIGHT;
            itemModelResolver.updateForLivingEntity(left ? state.leftHandItemState : state.rightHandItemState, TORCH, left ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, npc);
            if(left)
                state.leftArmPose = ArmPose.ITEM;
            else
                state.rightArmPose = ArmPose.ITEM;
            state.light = LightmapTextureManager.applyEmission(state.light, TORCH_LIGHT);
        }
    }

    @Override
    public void render(NpcEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera) {
        super.render(state, matrices, queue, camera);
        if(!state.speaking)
            return;
        matrices.push();
        matrices.translate(0, state.height + (state.displayName == null ? BUBBLE_GAP : BUBBLE_NAME_GAP), 0);
        matrices.multiply(camera.orientation);
        queue.submitCustom(matrices, BUBBLE, (entry, vertices) -> {
            bubbleCorner(vertices, entry, BUBBLE_LEFT, 0, 0, 1, state.light);
            bubbleCorner(vertices, entry, BUBBLE_RIGHT, 0, 1, 1, state.light);
            bubbleCorner(vertices, entry, BUBBLE_RIGHT, BUBBLE_HEIGHT, 1, 0, state.light);
            bubbleCorner(vertices, entry, BUBBLE_LEFT, BUBBLE_HEIGHT, 0, 0, state.light);
        });
        matrices.pop();
    }

    private static void bubbleCorner(VertexConsumer vertices, MatrixStack.Entry entry, float x, float y, float u, float v, int light) {
        vertices.vertex(entry, x, y, 0).color(-1).texture(u, v).overlay(OverlayTexture.DEFAULT_UV).light(light).normal(entry, 0, 1, 0);
    }

    // Out at night it lights its way with its free hand. Only drawn, so it has nothing to drop. Those who shun the sun see in the dark
    private boolean carriesTorch(NpcEntity npc) {
        World world = npc.getEntityWorld();
        return world.isNight() && !npc.isAttacking() && npc.getOffHandStack().isEmpty() && !npc.identity().npcClass().value().shunsSun()
                && !TwoHandedItems.isTwoHanded(npc.getMainHandStack()) && !handPose(npc, npc.getMainArm()).isTwoHanded() && world.isSkyVisible(npc.getBlockPos());
    }

    // Its name shows while it is looked at, as a named mob's does
    @Override
    protected boolean hasLabel(NpcEntity npc, double squaredDistance) {
        return super.hasLabel(npc, squaredDistance) || npc == dispatcher.targetedEntity && MinecraftClient.isHudEnabled() && !npc.isInvisibleTo(MinecraftClient.getInstance().player);
    }

    // A two-handed pose takes the other arm as well, as a player's does: the off arm only holds what it holds
    @Override
    protected ArmPose getArmPose(NpcEntity npc, Arm arm) {
        if(npc.isSleeping())
            return ArmPose.EMPTY;
        if(arm != npc.getMainArm() && handPose(npc, npc.getMainArm()).isTwoHanded())
            return npc.getStackInArm(arm).isEmpty() ? ArmPose.EMPTY : ArmPose.ITEM;
        return handPose(npc, arm);
    }

    // What the arm does with its item: the player's mapping, which is private to the player renderer. A loaded crossbow is held up
    // whether or not it is in use, since the goal keeps drawing it until the shot
    private ArmPose handPose(NpcEntity npc, Arm arm) {
        ItemStack stack = npc.getStackInArm(arm);
        if(CrossbowItem.isCharged(stack))
            return ArmPose.CROSSBOW_HOLD;
        if(npc.isUsingItem() && npc.getActiveHand() == (arm == npc.getMainArm() ? Hand.MAIN_HAND : Hand.OFF_HAND)) {
            ArmPose used = switch(stack.getUseAction()) {
                case BLOCK -> ArmPose.BLOCK;
                case BOW -> ArmPose.BOW_AND_ARROW;
                case CROSSBOW -> ArmPose.CROSSBOW_CHARGE;
                default -> null;
            };
            if(used != null)
                return used;
        }
        ArmPose pose = super.getArmPose(npc, arm);
        return pose == ArmPose.EMPTY && !stack.isEmpty() ? ArmPose.ITEM : pose;
    }

    // The body is drawn by its feature, from the atlas
    @Override
    protected RenderLayer getRenderLayer(NpcEntityRenderState state, boolean showBody, boolean translucent, boolean showOutline) {
        return null;
    }

    // Everything is drawn from the atlas, never from a single texture
    @Override
    public Identifier getTexture(NpcEntityRenderState state) {
        return null;
    }
}
