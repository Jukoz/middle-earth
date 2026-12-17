package net.sevenstars.middleearth.features.regions;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.ColorHelper;
import net.minecraft.util.math.MathHelper;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.function.IntConsumer;

final class RegionTitleRenderer {
    // The opening and closing strips share the fully extended frame.
    private static final Identifier DIVIDER = MiddleEarth.id("hud/region_divider");
    private static final int FRAME_WIDTH = 141;
    private static final int FRAME_HEIGHT = 7;
    private static final int OPEN_FRAME = 23;
    private static final int FRAME_COUNT = 66;

    // Offsets below the region name.
    private static final int DIVIDER_Y = 23;
    private static final int SUBTITLE_Y = 31;

    private static final int NAME_COLOR = 0xF2D9A0;
    private static final int SUBTITLE_COLOR = 0xEFE6D2;
    private static final int OUTLINE_COLOR = 0x21180E;
    // The gold sprite multiplies this tint to approximately the text outline color.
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
        drawText(context, region.name(), x, top + TEXT_TRAVEL * (1 - name), NAME_SCALE,
                ColorHelper.withAlpha(name * visibility, NAME_COLOR), stroke);
        drawText(context, region.subtitle(), x, top + SUBTITLE_Y - TEXT_TRAVEL * (1 - subtitle), 1,
                ColorHelper.withAlpha(subtitle * visibility, SUBTITLE_COLOR), stroke);
    }

    private static int dividerFrame(float age, float fadeAge) {
        if(fadeAge <= 0)
            return Math.round(progress(age, DIVIDER_OPEN_TICKS) * OPEN_FRAME);

        // Hold the hollow diamond for the last part of the shared fade.
        int closingFrames = FRAME_COUNT - 1 - OPEN_FRAME;
        return OPEN_FRAME + Math.round(progress(fadeAge, DIVIDER_CLOSE_TICKS) * closingFrames);
    }

    private static void drawDivider(DrawContext context, int x, int y, int frame, float visibility, float stroke) {
        int outline = ColorHelper.scaleAlpha(DIVIDER_OUTLINE, visibility * visibility);
        drawOutlined(context, stroke, outline, ColorHelper.getWhite(visibility), tint ->
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, DIVIDER, FRAME_WIDTH, FRAME_HEIGHT * FRAME_COUNT,
                        0, frame * FRAME_HEIGHT, x - FRAME_WIDTH / 2, y - FRAME_HEIGHT / 2,
                        FRAME_WIDTH, FRAME_HEIGHT, tint));
    }

    // Align glyphs to physical pixels even while the text moves between GUI pixels.
    private static void drawText(DrawContext context, Text text, int x, float y, float scale, int color, float stroke) {
        int alpha = ColorHelper.getAlpha(color);
        if(alpha == 0)
            return;
        var client = MinecraftClient.getInstance();
        var font = client.textRenderer;
        var glyphs = text.asOrderedText();
        int left = -font.getWidth(glyphs) / 2;
        int scaleFactor = client.getWindow().getScaleFactor();
        var matrices = context.getMatrices();
        matrices.pushMatrix();
        matrices.translate(x, (float) Math.round(y * scaleFactor) / scaleFactor);
        matrices.scale(scale);

        float opacity = alpha / 255f;
        int outlineColor = ColorHelper.withAlpha(0.85f * opacity * opacity, OUTLINE_COLOR);
        drawOutlined(context, stroke / scale, outlineColor, color, tint ->
                context.drawText(font, glyphs, left, 0, tint, false));
        matrices.popMatrix();
    }

    private static void drawOutlined(DrawContext context, float stroke, int outline, int color, IntConsumer draw) {
        var matrices = context.getMatrices();
        for(int direction = -1; direction <= 1; direction += 2) {
            matrices.pushMatrix();
            matrices.translate(direction * stroke, 0);
            draw.accept(outline);
            matrices.popMatrix();
            matrices.pushMatrix();
            matrices.translate(0, direction * stroke);
            draw.accept(outline);
            matrices.popMatrix();
        }
        draw.accept(color);
    }

    private static float progress(float elapsed, int duration) {
        return MathHelper.clamp(elapsed / duration, 0, 1);
    }
}
