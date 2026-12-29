package net.sevenstars.middleearth.features.titles;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.render.state.TexturedQuadGuiElementRenderState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.ColorHelper;

// Draws at full strength to a texture and fades that, or the border shows through the fading text and greys it
class TitleElementRenderer extends SpecialGuiElementRenderer<TitleElementState> {
    TitleElementRenderer(VertexConsumerProvider.Immediate vertexConsumers) {
        super(vertexConsumers);
    }

    @Override
    public Class<TitleElementState> getElementClass() {
        return TitleElementState.class;
    }

    @Override
    protected void render(TitleElementState state, MatrixStack matrices) {
        float stroke = state.style().stroke() / state.scale();
        drawOffset(state, matrices, -stroke, 0);
        drawOffset(state, matrices, 0, -stroke);
        drawOffset(state, matrices, stroke, 0);
        drawOffset(state, matrices, 0, stroke);
        state.drawing().draw(matrices.peek().getPositionMatrix(), vertexConsumers, state.style().color(), false);
    }

    private void drawOffset(TitleElementState state, MatrixStack matrices, float x, float y) {
        matrices.push();
        matrices.translate(x, y, 0);
        state.drawing().draw(matrices.peek().getPositionMatrix(), vertexConsumers, state.style().borderColor(), true);
        matrices.pop();
    }

    // Vanilla's, with an opacity
    @Override
    protected void renderElement(TitleElementState state, GuiRenderState guiState) {
        int alpha = ColorHelper.channelFromFloat(state.style().opacity());
        guiState.addSimpleElementToCurrentLayer(new TexturedQuadGuiElementRenderState(
                RenderPipelines.GUI_TEXTURED_PREMULTIPLIED_ALPHA,
                TextureSetup.of(textureView, RenderSystem.getSamplerCache().getRepeated(FilterMode.NEAREST)),
                state.pose(), state.x1(), state.y1(), state.x2(), state.y2(), 0, 1, 1, 0,
                ColorHelper.getArgb(alpha, alpha, alpha, alpha), state.scissorArea(), null));
    }

    @Override
    protected float getYOffset(int height, int windowScaleFactor) {
        return TitleElementState.PADDING * windowScaleFactor;
    }

    @Override
    protected String getName() {
        return "title message";
    }
}
