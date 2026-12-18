package net.sevenstars.middleearth.features.regions;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Colors;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.function.IntConsumer;

final class RegionTitleRenderer {
    // A column of frames: opening, fully open at OPEN_FRAME, then closing. Update the counts with the art
    private static final Identifier DIVIDER = MiddleEarth.id("hud/region_divider");
    private static final int FRAME_WIDTH = 141;
    private static final int FRAME_HEIGHT = 7;
    private static final int OPEN_FRAME = 23;
    private static final int FRAME_COUNT = 66;

    // Below the region name
    private static final int DIVIDER_Y = 23;
    private static final int SUBTITLE_Y = 31;

    private static final int NAME_COLOR = 0xFFF2D9A0;
    private static final int SUBTITLE_COLOR = 0xFFEFE6D2;
    private static final int TEXT_OUTLINE = 0xD821180E;
    // Multiplied with the gold sprite, comes out close to the text outline
    private static final int DIVIDER_OUTLINE = 0xB0262122;
    private static final float NAME_SCALE = 2;
    private static final int TEXT_TRAVEL = 2;

    static final int DURATION_TICKS = 100;
    private static final int FADE_OUT_TICKS = 20;
    private static final int DIVIDER_OPEN_TICKS = 8;
    private static final int DIVIDER_CLOSE_TICKS = 14;
    private static final int NAME_FADE_TICKS = 13;
    private static final int SUBTITLE_DELAY_TICKS = 4;
    private static final int SUBTITLE_FADE_TICKS = 12;

    private RegionTitleRenderer() {}

    static void render(DrawContext context, Region region, float age) {
        int x = context.getScaledWindowWidth() / 2;
        int top = context.getScaledWindowHeight() / 4;
        int scaleFactor = MinecraftClient.getInstance().getWindow().getScaleFactor();
        float stroke = (float) Math.max(1, scaleFactor / 2) / scaleFactor;
        float fadeAge = age - (DURATION_TICKS - FADE_OUT_TICKS);
        float visibility = 1 - progress(fadeAge, FADE_OUT_TICKS);
        float name = progress(age, NAME_FADE_TICKS);
        float subtitle = progress(age - SUBTITLE_DELAY_TICKS, SUBTITLE_FADE_TICKS);

        drawDivider(context, x, top + DIVIDER_Y, dividerFrame(age, fadeAge), visibility, stroke);
        drawText(context, Text.translatable(region.nameKey()), x, top + textOffset(name, scaleFactor), NAME_SCALE,
                NAME_COLOR, name * visibility, stroke);
        drawText(context, Text.translatable(region.subtitleKey()), x, top + SUBTITLE_Y - textOffset(subtitle, scaleFactor), 1,
                SUBTITLE_COLOR, subtitle * visibility, stroke);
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

    private static void drawDivider(DrawContext context, int x, int y, int frame, float opacity, float stroke) {
        drawOutlined(context, stroke, DIVIDER_OUTLINE, Colors.WHITE, opacity, color ->
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, DIVIDER, FRAME_WIDTH, FRAME_HEIGHT * FRAME_COUNT,
                        0, frame * FRAME_HEIGHT, x - FRAME_WIDTH / 2, y - FRAME_HEIGHT / 2,
                        FRAME_WIDTH, FRAME_HEIGHT, color));
    }

    private static void drawText(DrawContext context, Text text, int x, float y, float scale, int textColor, float opacity, float stroke) {
        var font = MinecraftClient.getInstance().textRenderer;
        int left = -font.getWidth(text) / 2;
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, y);
        matrices.scale(scale);
        drawOutlined(context, stroke / scale, TEXT_OUTLINE, textColor, opacity, color ->
                context.drawText(font, text, left, 0, color, false));
        matrices.popMatrix();
    }

    private static void drawOutlined(DrawContext context, float stroke, int outlineColor, int color, float opacity, IntConsumer draw) {
        // Fades in late, since it shows through see-through text and turns it grey
        int outline = ColorHelper.scaleAlpha(outlineColor, (float) Math.pow(opacity, 6));
        drawOffset(context, -stroke, 0, outline, draw);
        drawOffset(context, 0, -stroke, outline, draw);
        drawOffset(context, stroke, 0, outline, draw);
        drawOffset(context, 0, stroke, outline, draw);
        draw.accept(ColorHelper.scaleAlpha(color, opacity));
    }

    private static void drawOffset(DrawContext context, float x, float y, int color, IntConsumer draw) {
        context.getMatrices().pushMatrix();
        context.getMatrices().translate(x, y);
        draw.accept(color);
        context.getMatrices().popMatrix();
    }

    private static float progress(float elapsed, int duration) {
        return MathHelper.clamp(elapsed / duration, 0, 1);
    }
}
