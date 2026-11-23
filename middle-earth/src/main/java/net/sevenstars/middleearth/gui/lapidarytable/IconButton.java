package net.sevenstars.middleearth.gui.lapidarytable;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;

/** {@code Text} is spelled out in the button classes: ButtonWidget declares a nested Text that hides the import. */
@Environment(EnvType.CLIENT)
final class IconButton extends ButtonWidget {
    private ItemStack icon;

    IconButton(int x, int y, int size, ItemStack icon, net.minecraft.text.Text name, Runnable onPress) {
        super(x, y, size, size, name, button -> onPress.run(), DEFAULT_NARRATION_SUPPLIER);
        this.icon = icon;
        setTooltip(Tooltip.of(name));
    }

    void setIcon(ItemStack icon) {
        this.icon = icon;
    }

    @Override
    protected void drawIcon(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        drawButton(context);
        int inset = (getWidth() - 16) / 2;
        context.drawItem(icon, getX() + inset, getY() + inset);
    }
}
