package net.sevenstars.middleearth.mixin.smithing;

import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Vanilla's first person arm, drawn under heating tongs (TongsFirstPersonMixin). */
@Mixin(HeldItemRenderer.class)
public interface HeldItemRendererInvoker {
    @Invoker("renderArmHoldingItem")
    void middleearth$renderArmHoldingItem(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, float equipProgress,
                                          float swingProgress, Arm arm);
}
