package net.sevenstars.middleearth.mixin.perf;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.sevenstars.middleearth.config.ClientConfigME;
import net.sevenstars.middleearth.features.npcs.renderer.NpcEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// Entity LOD replaces the 48-block cut-off that stripped NPCs to bare skins: armour, capes and hair now
// draw at every distance, thinned by on-screen size instead
@Mixin(value = NpcEntityRenderer.class)
public abstract class NpcArmorDistanceMixin {
    @ModifyExpressionValue(method = "render(Lnet/sevenstars/middleearth/features/npcs/renderer/NpcEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;Lnet/minecraft/client/render/state/CameraRenderState;)V",
            at = @At(value = "FIELD", target = "Lnet/sevenstars/middleearth/config/ClientConfigME;LOD_NPC_ARMOR_DISTANCE:I", remap = false))
    private int middleearth$armourAlways(int distance) {
        return Integer.MAX_VALUE;
    }
}
