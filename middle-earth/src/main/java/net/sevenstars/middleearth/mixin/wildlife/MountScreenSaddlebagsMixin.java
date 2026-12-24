package net.sevenstars.middleearth.mixin.wildlife;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.MountScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.screen.MountScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.sevenstars.middleearth.features.wildlife.saddlebags.SaddlebagSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the frame of the bag slot under the saddle and armour slots. */
@Mixin(MountScreen.class)
public abstract class MountScreenSaddlebagsMixin<T extends MountScreenHandler> extends HandledScreen<T> {
    @Unique private static final Identifier SLOT = Identifier.ofVanilla("container/slot");

    protected MountScreenSaddlebagsMixin(T handler, PlayerInventory inventory, Text title) {
        super(handler, inventory, title);
    }

    @Inject(method = "drawBackground", at = @At("TAIL"))
    private void middleEarth$bagSlot(DrawContext context, float deltaTicks, int mouseX, int mouseY, CallbackInfo ci) {
        if (handler.slots.getLast() instanceof SaddlebagSlot) {
            context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, SLOT, x + SaddlebagSlot.X - 1, y + SaddlebagSlot.Y - 1, 18, 18);
        }
    }
}
