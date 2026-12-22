package net.sevenstars.middleearth.features.titles;

import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import net.minecraft.client.render.VertexConsumerProvider;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.jetbrains.annotations.Nullable;

// The drawing's origin is the top middle, PADDING down
record TitleElementState(Drawing drawing, Style style,
                         int x1, int y1, int x2, int y2, float scale, Matrix3x2f pose,
                         @Nullable ScreenRect bounds) implements SpecialGuiElementRenderState {
    static final int PADDING = 2;

    interface Drawing {
        void draw(Matrix4f matrix, VertexConsumerProvider vertices, int color, boolean border);
    }

    // stroke is in GUI pixels, whatever the scale
    record Style(int color, int borderColor, float stroke, float opacity) {}

    static TitleElementState of(Drawing drawing, Style style, int x, float y, int width, int height, float scale) {
        int halfWidth = (width + 1) / 2 + PADDING;
        int x1 = x - halfWidth, x2 = x + halfWidth;
        int y1 = -PADDING, y2 = height + PADDING;
        Matrix3x2f pose = new Matrix3x2f().translation(0, y);
        ScreenRect bounds = new ScreenRect(x1, y1, x2 - x1, y2 - y1).transformEachVertex(pose);
        return new TitleElementState(drawing, style, x1, y1, x2, y2, scale, pose, bounds);
    }

    @Nullable
    @Override
    public ScreenRect scissorArea() {
        return null;
    }
}
