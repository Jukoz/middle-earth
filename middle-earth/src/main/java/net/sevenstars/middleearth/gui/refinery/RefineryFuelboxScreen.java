package net.sevenstars.middleearth.gui.refinery;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

/** The fuelbox: four fuel slots and a flame that is lit while any fuel is in. */
public class RefineryFuelboxScreen extends HandledScreen<RefineryFuelboxScreenHandler> {
    private static final Identifier TEXTURE = MiddleEarth.id("textures/gui/refinery/fuelbox.png");
    private static final Identifier FLAME = Identifier.ofVanilla("container/furnace/lit_progress");
    // the furnace screen's own empty flame, so both states are the same shape
    private static final Identifier FURNACE = Identifier.ofVanilla("textures/gui/container/furnace.png");

    public RefineryFuelboxScreen(RefineryFuelboxScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundWidth = RefineryFuelboxScreenHandler.WIDTH;
        backgroundHeight = RefineryFuelboxScreenHandler.HEIGHT;
        playerInventoryTitleY = backgroundHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        titleX = (backgroundWidth - textRenderer.getWidth(title)) / 2;
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, 0, backgroundWidth, backgroundHeight, 256, 256);
        if (handler.hasFuel()) {
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, FLAME, x + 41, y + 21, 14, 14);
        } else {
            context.drawTexture(RenderPipelines.GUI_TEXTURED, FURNACE, x + 41, y + 21, 56, 36, 14, 14, 256, 256);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
