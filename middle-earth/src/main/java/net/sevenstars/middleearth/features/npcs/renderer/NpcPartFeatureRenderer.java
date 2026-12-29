package net.sevenstars.middleearth.features.npcs.renderer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.client.RenderUtil;
import net.sevenstars.middleearth.client.TexturedRenderLayersME;
import net.sevenstars.middleearth.features.npcs.NpcRenderedPart;

import java.util.List;
import java.util.function.Predicate;

// Draws the atlas sprites of its parts on a biped model, in the order given
@Environment(EnvType.CLIENT)
public class NpcPartFeatureRenderer extends FeatureRenderer<NpcEntityRenderState, BipedEntityModel<NpcEntityRenderState>> {
    private final SpriteAtlasTexture atlas;
    private final BipedEntityModel<NpcEntityRenderState> model;
    private final Predicate<NpcEntityRenderState> visible;
    private final List<NpcRenderedPart> parts;

    public NpcPartFeatureRenderer(FeatureRendererContext<NpcEntityRenderState, BipedEntityModel<NpcEntityRenderState>> context, SpriteAtlasTexture atlas,
                                  BipedEntityModel<NpcEntityRenderState> model, Predicate<NpcEntityRenderState> visible, NpcRenderedPart... parts) {
        super(context);
        this.atlas = atlas;
        this.model = model;
        this.visible = visible;
        this.parts = List.of(parts);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, NpcEntityRenderState state, float limbAngle, float limbDistance) {
        if(state.invisible || !visible.test(state))
            return;
        int overlay = LivingEntityRenderer.getOverlay(state, 0f);
        for(NpcRenderedPart part : parts) {
            Identifier id = state.id(part);
            if(id != null)
                RenderUtil.renderAtlasTexture(atlas, model, state, matrices, queue, part.emissive() ? TexturedRenderLayersME.getCharacterTexturesEmissiveRenderLayer() : TexturedRenderLayersME.getCharacterTexturesRenderLayer(), id, light, overlay);
        }
    }
}
