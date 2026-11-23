package net.sevenstars.middleearth.gui.refinery;

import java.util.List;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;
import net.sevenstars.middleearth.block.special.refinery.RefineryCrucible;

/**
 * The pot's load: four metal slots, two catalyst slots, what the melt will make (a ring, or which ingots), and Begin,
 * live once the server says the load is valid.
 */
public class RefineryCrucibleScreen extends HandledScreen<RefineryCrucibleScreenHandler> {
    private static final Identifier TEXTURE = MiddleEarth.id("textures/gui/refinery/crucible.png");
    private static final int COLUMN_X = 108, COLUMN_W = 60;

    private ButtonWidget begin;

    public RefineryCrucibleScreen(RefineryCrucibleScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = RefineryCrucibleScreenHandler.WIDTH;
        backgroundHeight = RefineryCrucibleScreenHandler.HEIGHT;
        playerInventoryTitleY = backgroundHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        titleX = (backgroundWidth - textRenderer.getWidth(title)) / 2;
        begin = addDrawableChild(ButtonWidget.builder(Text.translatable("gui.middle-earth.refinery.begin"), button -> {
            if (client != null && client.interactionManager != null) {
                client.interactionManager.clickButton(handler.syncId, 0);
            }
        })
            .dimensions(x + COLUMN_X, y + 44, COLUMN_W, 20).build());
        begin.active = false;
    }

    @Override
    protected void handledScreenTick() {
        super.handledScreenTick();
        begin.active = handler.melt() != null;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, 0, backgroundWidth, backgroundHeight, 256, 256);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        super.drawForeground(context, mouseX, mouseY);
        RefineryCrucible.Melt melt = handler.melt();
        Text outcome;
        if (melt == null) {
            outcome = Text.translatable("gui.middle-earth.refinery.load").formatted(Formatting.DARK_GRAY);
        } else if (melt.mode() == RefineryCrucible.Mode.RING) {
            outcome = Text.translatable("gui.middle-earth.refinery.ring");
        } else {
            outcome = Text.translatable("gui.middle-earth.refinery.ingots", melt.metal().getIngot().getName());
        }
        // long names wrap onto a second line under the first
        List<OrderedText> lines = textRenderer.wrapLines(outcome, COLUMN_W + 4);
        for (int i = 0; i < Math.min(2, lines.size()); i++) {
            OrderedText line = lines.get(i);
            context.drawText(textRenderer, line, COLUMN_X + (COLUMN_W - textRenderer.getWidth(line)) / 2, 22 + i * 10, 0xFF404040, false);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
