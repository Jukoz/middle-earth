package net.sevenstars.middleearth.client.renderer.player;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.Dilation;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.LoadedEntityModels;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.client.TexturedRenderLayersME;
import net.sevenstars.middleearth.client.appearance.AppearanceClient;
import net.sevenstars.middleearth.entity.EntityModelLayersME;
import net.sevenstars.middleearth.entity.appearance.PlayerAppearance;
import net.sevenstars.middleearth.item.DataComponentTypesME;
import net.sevenstars.middleearth.registries.AtlasesME;
import net.sevenstars.middleearth.utils.ItemTagsME;
import org.jetbrains.annotations.Nullable;

/**
 * Draws a player's {@link PlayerAppearance} the way NPCs are drawn. An NPC-skin look puts the NPC layers (body,
 * head, eyes, brows, scar, beard, clothes, hair) on the player model in place of the skin; an own-skin look keeps the
 * skin and adds the hair and beard just outside its outer layer. Both get the 3D ears, nose and feet and the hair or
 * beard hanging below the head. The parts are placed through the matrices from the player's own head and legs, so
 * the shared model parts never hold one player's pose. Helmets hide hair, beards and ears as on NPCs.
 */
@Environment(EnvType.CLIENT)
public class AppearanceFeatureRenderer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    private static final float EAR_YAW = (float) Math.toRadians(-20), EAR_YAW_RIGHT = (float) Math.toRadians(-160);

    /** A head with the skin's two layers, just outside an own skin's outer layer (0.5) and inside helmets (1.0). */
    private final ModelPart faceHead;
    private final ModelPart hair;
    private final ModelPart ears;
    private final ModelPart nose;
    private final ModelPart leftFoot;
    private final ModelPart rightFoot;

    public AppearanceFeatureRenderer(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context, LoadedEntityModels loader) {
        super(context);
        ModelData face = new ModelData();
        face.getRoot().addChild("head", ModelPartBuilder.create()
            .uv(0, 0).cuboid(-4.0F, -8.0F, -4.0F, 8, 8, 8, new Dilation(0.55F))
            .uv(32, 0).cuboid(-4.0F, -8.0F, -4.0F, 8, 8, 8, new Dilation(0.6F)), ModelTransform.NONE);
        this.faceHead = TexturedModelData.of(face, 64, 64).createModel().getChild("head");
        this.hair = loader.getModelPart(EntityModelLayersME.NPC_ENTITY_HAIR).getChild("hair");
        this.ears = loader.getModelPart(EntityModelLayersME.NPC_ENTITY_EAR).getChild("ears");
        this.ears.getChild("ear_left").yaw = EAR_YAW;
        this.ears.getChild("ear_right").yaw = EAR_YAW_RIGHT;
        this.nose = loader.getModelPart(EntityModelLayersME.NPC_ENTITY_NOSE).getChild("noseRoot");
        ModelPart feet = loader.getModelPart(EntityModelLayersME.NPC_ENTITY_FEET);
        this.leftFoot = feet.getChild("left_leg").getChild("feet");
        this.rightFoot = feet.getChild("right_leg").getChild("feet");
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state,
                       float limbAngle, float limbDistance) {
        if (state.invisible) {
            return;
        }
        PlayerAppearance look = AppearanceClient.of(state.id);
        if (look == null) {
            return;
        }
        AppearanceClient.Sprites sprites = AppearanceClient.sprites(look);
        SpriteAtlasTexture atlas = AtlasesME.getAtlasFromPath(TexturedRenderLayersME.CHARACTER_ATLAS_TEXTURES);
        RenderLayer layer = TexturedRenderLayersME.getCharacterTexturesRenderLayer();
        int overlay = LivingEntityRenderer.getOverlay(state, 0.0F);
        PlayerEntityModel model = getContextModel();

        ItemStack helmet = state.equippedHeadStack;
        boolean bare = helmet.isEmpty();
        var attachment = bare ? null : helmet.get(DataComponentTypesME.HELMET_ATTACHMENT_DATA);
        boolean hoodDown = attachment == null || attachment.down();
        boolean showHair = bare || (!helmet.isIn(ItemTagsME.CHARACTER_HELMET_HIDE_HAIR) && hoodDown);
        boolean showBeard = bare || !helmet.isIn(ItemTagsME.CHARACTER_HELMET_HIDE_BEARD);
        boolean showEars = bare || (helmet.isIn(ItemTagsME.CHARACTER_HELMET_SHOW_EARS) && hoodDown);
        boolean showFeet = state.equippedFeetStack.isEmpty();

        if (AppearanceClient.usesNpcSkin(state.id)) {
            // The NPC textures paint every outer layer, whatever the player's own skin settings say.
            state.hatVisible = state.jacketVisible = state.leftSleeveVisible = state.rightSleeveVisible = true;
            state.leftPantsLegVisible = state.rightPantsLegVisible = true;
            whole(queue, matrices, model, state, atlas, layer, light, overlay, sprites.body());
            whole(queue, matrices, model, state, atlas, layer, light, overlay, sprites.head());
            whole(queue, matrices, model, state, atlas, layer, light, overlay, sprites.eyes());
            whole(queue, matrices, model, state, atlas, layer, light, overlay, sprites.eyebrows());
            whole(queue, matrices, model, state, atlas, layer, light, overlay, sprites.scar());
            if (showBeard) {
                whole(queue, matrices, model, state, atlas, layer, light, overlay, sprites.beard());
            }
            whole(queue, matrices, model, state, atlas, layer, light, overlay, sprites.clothesBase());
            whole(queue, matrices, model, state, atlas, layer, light, overlay, sprites.clothesOver());
            whole(queue, matrices, model, state, atlas, layer, light, overlay, sprites.clothesExtra());
            if (showHair) {
                whole(queue, matrices, model, state, atlas, layer, light, overlay, sprites.hair());
            }
        } else {
            if (showHair) {
                onHead(queue, matrices, model, faceHead, atlas, layer, light, overlay, sprites.hair());
            }
            if (showBeard) {
                onHead(queue, matrices, model, faceHead, atlas, layer, light, overlay, sprites.beard());
            }
        }

        if (showHair) {
            onHead(queue, matrices, model, hair, atlas, layer, light, overlay, sprites.hairAddon());
        }
        if (showBeard) {
            onHead(queue, matrices, model, hair, atlas, layer, light, overlay, sprites.beardAddon());
        }
        if (showEars) {
            onHead(queue, matrices, model, ears, atlas, layer, light, overlay, sprites.ears());
        }
        onHead(queue, matrices, model, nose, atlas, layer, light, overlay, sprites.nose());
        if (showFeet && sprites.feet() != null) {
            onPart(queue, matrices, model.leftLeg, leftFoot, atlas, layer, light, overlay, sprites.feet());
            onPart(queue, matrices, model.rightLeg, rightFoot, atlas, layer, light, overlay, sprites.feet());
        }
    }

    private static void whole(OrderedRenderCommandQueue queue, MatrixStack matrices, PlayerEntityModel model, PlayerEntityRenderState state, SpriteAtlasTexture atlas,
                              RenderLayer layer, int light, int overlay, @Nullable Identifier sprite) {
        if (sprite != null) {
            queue.submitModel(model, state, matrices, layer, light, overlay, -1, atlas.getSprite(sprite), state.outlineColor, null);
        }
    }

    private static void onHead(OrderedRenderCommandQueue queue, MatrixStack matrices, PlayerEntityModel model, ModelPart part,
                               SpriteAtlasTexture atlas, RenderLayer layer, int light, int overlay, @Nullable Identifier sprite) {
        onPart(queue, matrices, model.head, part, atlas, layer, light, overlay, sprite);
    }

    private static void onPart(OrderedRenderCommandQueue queue, MatrixStack matrices, ModelPart anchor, ModelPart part,
                               SpriteAtlasTexture atlas, RenderLayer layer, int light, int overlay, @Nullable Identifier sprite) {
        if (sprite == null) {
            return;
        }
        matrices.push();
        anchor.applyTransform(matrices);
        queue.submitModelPart(part, matrices, layer, light, overlay, atlas.getSprite(sprite));
        matrices.pop();
    }
}
