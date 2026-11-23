package net.sevenstars.middleearth.gui.lapidarytable;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;

@Environment(EnvType.CLIENT)
final class ArrowButton extends ButtonWidget {
    private static final int HEAD = 5;
    private static final int SHAFT = 8;
    private final boolean left;

    ArrowButton(int x, int y, int width, int height, boolean left, Runnable onPress) {
        super(x, y, width, height, net.minecraft.text.Text.translatable(left ? "gui.middle-earth.lapidary.turn_left"
            : "gui.middle-earth.lapidary.turn_right"), button -> onPress.run(), DEFAULT_NARRATION_SUPPLIER);
        this.left = left;
    }

    @Override
    protected void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        drawButton(context);
        int color = active ? 0xFFFFFFFF : 0xFFA0A0A0;
        int length = HEAD + SHAFT;
        int x0 = getX() + (getWidth() - length) / 2;
        int cy = getY() + getHeight() / 2;
        for (int i = 0; i < length; i++) {
            int half = i < HEAD ? i : 1;
            int column = left ? x0 + i : x0 + length - 1 - i;
            context.fill(column, cy - half, column + 1, cy + half + 1, color);
        }
    }
}
