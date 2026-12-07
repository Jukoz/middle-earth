package net.sevenstars.middleearth.features.smithing.gui.fuelbox;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

/** The hopper's screen with a furnace's flame beside the slots, burning down with the current fuel. */
@Environment(EnvType.CLIENT)
public class FuelboxScreen extends HandledScreen<FuelboxScreenHandler> {
    private static final Identifier HOPPER = Identifier.ofVanilla("textures/gui/container/hopper.png");
    private static final Identifier FURNACE = Identifier.ofVanilla("textures/gui/container/furnace.png");
    private static final Identifier FLAME = Identifier.ofVanilla("container/furnace/lit_progress");
    private static final int FLAME_X = 22, FLAME_Y = 21;

    public FuelboxScreen(FuelboxScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
        backgroundHeight = 133;
        playerInventoryTitleY = backgroundHeight - 94;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        super.render(context, mouseX, mouseY, deltaTicks);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }

    @Override
    protected void drawBackground(DrawContext context, float deltaTicks, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, HOPPER, x, y, 0, 0, backgroundWidth, backgroundHeight, 256, 256);
        // the furnace's unlit flame under the burning one
        context.drawTexture(RenderPipelines.GUI_TEXTURED, FURNACE, x + FLAME_X, y + FLAME_Y, 56, 36, 14, 14, 256, 256);
        float left = handler.burnLeft();
        if (left > 0) {
            int h = MathHelper.ceil(left * 13F) + 1;
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, FLAME, 14, 14, 0, 14 - h, x + FLAME_X, y + FLAME_Y + 14 - h, 14, h);
        }
    }
}
