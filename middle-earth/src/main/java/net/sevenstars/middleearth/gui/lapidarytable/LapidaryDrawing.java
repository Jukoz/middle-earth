package net.sevenstars.middleearth.gui.lapidarytable;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Pixel shapes for the Lapidary Table boards, built from one-pixel fills. */
@Environment(EnvType.CLIENT)
final class LapidaryDrawing {
    private LapidaryDrawing() {
    }

    static void fillCircle(DrawContext context, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.sqrt(radius * radius - dy * dy);
            context.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
    }

    static void drawCircle(DrawContext context, int cx, int cy, double radius, int color) {
        int segments = Math.max(24, (int) (radius * 2));
        for (int i = 0; i < segments; i++) {
            double a = 2 * Math.PI * i / segments;
            double b = 2 * Math.PI * (i + 1) / segments;
            drawLine(context, cx + Math.cos(a) * radius, cy - Math.sin(a) * radius,
                cx + Math.cos(b) * radius, cy - Math.sin(b) * radius, color, 1);
        }
    }

    /** Scanline fill; polygon points are in board units with y up, multiplied by {@code scale}. */
    static void fillPolygon(DrawContext context, int cx, int cy, double[][] poly, double scale, int color) {
        double top = Double.MAX_VALUE;
        double bottom = -Double.MAX_VALUE;
        for (double[] p : poly) {
            top = Math.min(top, cy - p[1] * scale);
            bottom = Math.max(bottom, cy - p[1] * scale);
        }
        for (int row = (int) Math.ceil(top); row <= (int) Math.floor(bottom); row++) {
            double left = Double.MAX_VALUE;
            double right = -Double.MAX_VALUE;
            double sy = row + 0.5;
            for (int i = 0; i < poly.length; i++) {
                double ax = cx + poly[i][0] * scale;
                double ay = cy - poly[i][1] * scale;
                double bx = cx + poly[(i + 1) % poly.length][0] * scale;
                double by = cy - poly[(i + 1) % poly.length][1] * scale;
                if ((ay <= sy && by > sy) || (by <= sy && ay > sy)) {
                    double ix = ax + (sy - ay) / (by - ay) * (bx - ax);
                    left = Math.min(left, ix);
                    right = Math.max(right, ix);
                }
            }
            if (left < right) {
                context.fill((int) Math.round(left), row, (int) Math.round(right), row + 1, color);
            }
        }
    }

    static void drawLine(DrawContext context, double x1, double y1, double x2, double y2, int color, int width) {
        int steps = (int) Math.ceil(Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)));
        int half = width / 2;
        for (int i = 0; i <= steps; i++) {
            double t = steps == 0 ? 0 : (double) i / steps;
            int px = (int) Math.floor(x1 + (x2 - x1) * t);
            int py = (int) Math.floor(y1 + (y2 - y1) * t);
            context.fill(px - half, py - half, px - half + width, py - half + width, color);
        }
    }

    static void drawSprite(DrawContext context, Identifier sprite, int sx, int sy, int size, int textureSize, int color) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, sprite, sx, sy, 0, 0, size, size,
            textureSize, textureSize, textureSize, textureSize, color);
    }

    /** A small diamond progress pip; {@code fill} 0 leaves it hollow. */
    static void drawPip(DrawContext context, int cx, int cy, int fill, int outline) {
        for (int dy = -3; dy <= 3; dy++) {
            int half = 3 - Math.abs(dy);
            context.fill(cx - half, cy + dy, cx - half + 1, cy + dy + 1, outline);
            context.fill(cx + half, cy + dy, cx + half + 1, cy + dy + 1, outline);
            if (fill != 0 && half > 0) {
                context.fill(cx - half + 1, cy + dy, cx + half, cy + dy + 1, fill);
            }
        }
    }
}
