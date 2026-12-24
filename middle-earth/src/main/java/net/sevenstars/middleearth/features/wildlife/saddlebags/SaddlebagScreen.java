package net.sevenstars.middleearth.features.wildlife.saddlebags;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** The vanilla mount screen, showing the mount beside its three rows of five bag slots. */
public class SaddlebagScreen extends HandledScreen<SaddlebagScreenHandler> {
    private static final Identifier TEXTURE = Identifier.ofVanilla("textures/gui/container/horse.png");
    private static final Identifier SLOTS = Identifier.ofVanilla("container/horse/chest_slots");
    private float mouseX, mouseY;

    public SaddlebagScreen(SaddlebagScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    protected void drawBackground(DrawContext context, float deltaTicks, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2, y = (height - backgroundHeight) / 2;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x, y, 0, 0, backgroundWidth, backgroundHeight, 256, 256);
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, SLOTS, 90, 54, 0, 0, x + 79, y + 17, 90, 54);
        if (handler.getMount() != null) {
            InventoryScreen.drawEntity(context, x + 26, y + 18, x + 78, y + 70, 17, 0.25F, this.mouseX, this.mouseY, handler.getMount());
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        this.mouseX = mouseX;
        this.mouseY = mouseY;
        super.render(context, mouseX, mouseY, deltaTicks);
        drawMouseoverTooltip(context, mouseX, mouseY);
    }
}
