package net.sevenstars.middleearth.features.titles;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.texture.Sprite;
import net.minecraft.text.Text;
import net.minecraft.util.Atlases;
import net.minecraft.util.Colors;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.features.titles.TitleElementState.Style;

import java.util.function.Function;

final class TitleMessageRenderer {
    // A column of frames: opening, fully open at OPEN_FRAME, then closing. Update the counts with the art
    // The art is twice this size
    private static final int FRAME_WIDTH = 141;
    private static final int FRAME_HEIGHT = 7;
    private static final int OPEN_FRAME = 23;
    private static final int FRAME_COUNT = 66;

    // Cuts away the border under it, since parts of the art are see-through
    private static final RenderPipeline CUTOUT = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.TEXT_SNIPPET)
            .withLocation(MiddleEarth.id("pipeline/title_divider"))
            .withVertexShader("core/rendertype_text_see_through")
            .withFragmentShader("core/rendertype_text_see_through")
            .withSampler("Sampler0")
            .withDepthWrite(false)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withBlend(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ZERO, SourceFactor.ONE, DestFactor.ZERO))
            .build());
    private static final Function<Identifier, RenderLayer> CUTOUT_LAYER = Util.memoize(atlas ->
            RenderLayer.of("title_divider", RenderSetup.builder(CUTOUT).texture("Sampler0", atlas).useLightmap().build()));

    // Below the title
    private static final int DIVIDER_Y = 23;
    private static final int SUBTITLE_Y = 31;

    private static final int TITLE_SCALE = 2;
    private static final int TEXT_TRAVEL = 2;

    static final int DURATION_TICKS = 100;
    private static final int FADE_OUT_TICKS = 20;
    private static final int DIVIDER_OPEN_TICKS = 8;
    private static final int DIVIDER_CLOSE_TICKS = 14;
    private static final int TITLE_FADE_TICKS = 13;
    private static final int SUBTITLE_DELAY_TICKS = 4;
    private static final int SUBTITLE_FADE_TICKS = 12;

    private TitleMessageRenderer() {}

    static void render(DrawContext context, TitleMessage message, float age) {
        TitleTheme theme = message.theme();
        int x = context.getScaledWindowWidth() / 2;
        int top = context.getScaledWindowHeight() / 4;
        int scaleFactor = MinecraftClient.getInstance().getWindow().getScaleFactor();
        float stroke = (float) Math.max(1, scaleFactor / 2) / scaleFactor;
        float fadeAge = age - (DURATION_TICKS - FADE_OUT_TICKS);
        float visibility = 1 - progress(fadeAge, FADE_OUT_TICKS);
        float titleShown = progress(age, TITLE_FADE_TICKS);
        float subtitleShown = progress(age - SUBTITLE_DELAY_TICKS, SUBTITLE_FADE_TICKS);

        drawDivider(context, message.divider().texture(theme), new Style(Colors.WHITE, theme.border, stroke, visibility),
                x, top + DIVIDER_Y, dividerFrame(age, fadeAge));
        drawText(context, message.title(), new Style(theme.titleColor, theme.border, stroke, titleShown * visibility),
                x, top + textOffset(titleShown, scaleFactor), TITLE_SCALE);
        drawText(context, message.subtitle(), new Style(theme.subtitleColor, theme.border, stroke, subtitleShown * visibility),
                x, top + SUBTITLE_Y - textOffset(subtitleShown, scaleFactor), 1);
    }

    private static int dividerFrame(float age, float fadeAge) {
        if(fadeAge <= 0)
            return Math.round(progress(age, DIVIDER_OPEN_TICKS) * OPEN_FRAME);
        int closingFrames = FRAME_COUNT - 1 - OPEN_FRAME;
        return OPEN_FRAME + Math.round(progress(fadeAge, DIVIDER_CLOSE_TICKS) * closingFrames);
    }

    // Snapped to screen pixels, or the glyphs shimmer as they move
    private static float textOffset(float progress, int scaleFactor) {
        return (float) Math.round(TEXT_TRAVEL * (1 - progress) * scaleFactor) / scaleFactor;
    }

    private static void drawDivider(DrawContext context, Identifier texture, Style style, int x, int y, int frame) {
        Sprite sprite = MinecraftClient.getInstance().getAtlasManager().getAtlasTexture(Atlases.GUI).getSprite(texture);
        float left = -FRAME_WIDTH / 2, right = left + FRAME_WIDTH;
        float u1 = sprite.getMinU(), u2 = sprite.getMaxU();
        float v1 = sprite.getFrameV((float) frame / FRAME_COUNT), v2 = sprite.getFrameV((float) (frame + 1) / FRAME_COUNT);
        draw(context, (matrix, vertices, color, border) -> {
            VertexConsumer quad = vertices.getBuffer(border ? RenderLayers.textSeeThrough(sprite.getAtlasId()) : CUTOUT_LAYER.apply(sprite.getAtlasId()));
            quad.vertex(matrix, left, 0, 0).color(color).texture(u1, v1).light(LightmapTextureManager.MAX_LIGHT_COORDINATE);
            quad.vertex(matrix, left, FRAME_HEIGHT, 0).color(color).texture(u1, v2).light(LightmapTextureManager.MAX_LIGHT_COORDINATE);
            quad.vertex(matrix, right, FRAME_HEIGHT, 0).color(color).texture(u2, v2).light(LightmapTextureManager.MAX_LIGHT_COORDINATE);
            quad.vertex(matrix, right, 0, 0).color(color).texture(u2, v1).light(LightmapTextureManager.MAX_LIGHT_COORDINATE);
        }, style, x, y - FRAME_HEIGHT / 2, FRAME_WIDTH, FRAME_HEIGHT, 1);
    }

    private static void drawText(DrawContext context, Text text, Style style, int x, float y, int scale) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int width = font.getWidth(text);
        // See-through text isn't dimmed by the world's light
        draw(context, (matrix, vertices, color, border) -> font.draw(text, -width / 2, 0, color, false, matrix, vertices,
                        TextRenderer.TextLayerType.SEE_THROUGH, 0, LightmapTextureManager.MAX_LIGHT_COORDINATE),
                style, x, y, width * scale, font.fontHeight * scale, scale);
    }

    private static void draw(DrawContext context, TitleElementState.Drawing drawing, Style style,
                             int x, float y, int width, int height, float scale) {
        if(style.opacity() > 0)
            context.state.addSpecialElement(TitleElementState.of(drawing, style, x, y, width, height, scale));
    }

    private static float progress(float elapsed, int duration) {
        return MathHelper.clamp(elapsed / duration, 0, 1);
    }
}
