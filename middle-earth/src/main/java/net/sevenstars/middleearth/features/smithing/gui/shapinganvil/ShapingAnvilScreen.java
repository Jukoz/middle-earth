package net.sevenstars.middleearth.features.smithing.gui.shapinganvil;

import net.minecraft.client.gui.Click;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.MiddleEarth;

import java.util.List;

public class ShapingAnvilScreen extends HandledScreen<ShapingAnvilScreenHandler> {
    private static final Identifier TEXTURE = MiddleEarth.idFilePath( "textures", "gui", "shaping_anvil.png");

    private static final int MAX_OUTPUTS = 12;

    public ShapingAnvilScreen(ShapingAnvilScreenHandler handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        titleX = (backgroundWidth - textRenderer.getWidth(title)) / 2;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int i = this.x + 20;
        int j = this.y + 14;
        int k = Math.min(MAX_OUTPUTS, this.handler.getOutputs().size());

        for(int l = 0; l < k; ++l) {
            double d = mouseX - (double)(i + l % 4 * 16);
            double e = mouseY - (double)(j + l / 4 * 18);
            if (d >= 0.0 && e >= 0.0 && d < 16.0 && e < 18.0 && (this.handler).onButtonClick(this.client.player, l)) {
                MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                this.client.interactionManager.clickButton(this.handler.syncId, l);
                return true;
            }
        }

        return super.mouseClicked(click, doubled);
    }

    @Override
    protected void drawBackground(DrawContext context, float delta, int mouseX, int mouseY) {
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, this.x, this.y, 0, 0, this.backgroundWidth, this.backgroundHeight, 256, 256);
    }

    @Override
    protected void drawForeground(DrawContext context, int mouseX, int mouseY) {
        context.drawText(this.textRenderer, this.title, this.titleX, this.titleY - 1, -12566464, false);
        context.drawText(this.textRenderer, this.playerInventoryTitle, this.playerInventoryTitleX, this.playerInventoryTitleY, -12566464, false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        drawMouseoverTooltip(context, mouseX, mouseY);
        int x = (width - backgroundWidth) / 2;
        int y = (height - backgroundHeight) / 2;

        // Disabled scrollbar, every input has few enough outputs
        context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, x + 87, y + 15, 188, 20, 12, 15, 256, 256);

        int l = this.x + 19;
        int m = this.y + 14;
        this.renderRecipeBackground(context, mouseX, mouseY, l + 1, m);
        this.renderRecipeIcons(context, l, m);
    }

    private void renderRecipeBackground(DrawContext context, int mouseX, int mouseY, int x, int y) {
        List<ItemStack> outputs = this.handler.getOutputs();
        for(int i = 0; i < MAX_OUTPUTS && i < outputs.size(); ++i) {
            int k = x + i % 4 * 16;
            int l = i / 4;
            int m = y + l * 18 + 2;
            int n = 0;
            if (i == (this.handler).getSelectedRecipe()) {
                n += 16;
            } else if (mouseX >= k && mouseY >= m && mouseX < k + 16 && mouseY < m + 18) {
                n += 32;
            }

            context.drawTexture(RenderPipelines.GUI_TEXTURED, TEXTURE, k, m - 1, 176 + n, 1, 16, 18, 256,256);
        }
    }

    private void renderRecipeIcons(DrawContext context, int x, int y) {
        List<ItemStack> outputs = this.handler.getOutputs();
        for (int i = 0; i < MAX_OUTPUTS && i < outputs.size(); ++i) {
            int k = x + 1 + i % 4 * 16;
            int l = i / 4;
            int m = y + l * 18 + 2;
            context.drawItem(outputs.get(i), k, m);
        }

    }
}
